package com.tke.lifttracker.backup

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * .ltbak file format (proprietary, versioned).
 *
 * Header layout (all big-endian):
 *   magic[4]       = "LTBK"        — identifies the file
 *   format[1]      = 0x01          — format version; bump if header changes
 *   pbkdfIters[4]  = 310000        — iteration count for PBKDF2
 *   salt[16]       — random per file
 *   iv[12]         — random per file, AES-GCM standard length
 *   ciphertextLen[4] — u32 byte length of the ciphertext that follows
 *   ciphertext[N]  — AES-256-GCM encrypted JSON payload
 *                    GCM auth tag is appended to ciphertext (16 bytes).
 *
 * Notes:
 *  • PBKDF2-HmacSHA256 with 310k iterations — OWASP 2023 guidance for SHA-256.
 *  • A short or empty passphrase is allowed (the user might choose to skip
 *    security on a trusted device); the passphrase is NEVER stored, even in
 *    memory longer than necessary — callers should clear CharArrays they own.
 *  • The plaintext is a kotlinx.serialization JSON string encoded as UTF-8.
 *  • On any tampering, GCM decryption throws — we surface a typed exception
 *    so the UI can tell "wrong passphrase" apart from "I/O problem".
 */
object BackupCodec {

    private val MAGIC = byteArrayOf('L'.code.toByte(), 'T'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val FORMAT_VERSION: Byte = 0x01
    private const val PBKDF2_ITERATIONS = 310_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_LEN_BITS = 256
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGO = "AES/GCM/NoPadding"

    class BadMagicException(msg: String) : Exception(msg)
    class BadPassphraseException(cause: Throwable) : Exception("Incorrect passphrase or corrupt file", cause)

    /** Write a .ltbak file to [out]. Closes neither stream. */
    fun encrypt(plaintext: ByteArray, passphrase: CharArray, out: OutputStream) {
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(rng::nextBytes)
        val iv = ByteArray(IV_LEN).also(rng::nextBytes)
        val key = deriveKey(passphrase, salt)
        try {
            val cipher = Cipher.getInstance(CIPHER_ALGO)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val ct = cipher.doFinal(plaintext)

            val dos = DataOutputStream(out)
            dos.write(MAGIC)
            dos.writeByte(FORMAT_VERSION.toInt())
            dos.writeInt(PBKDF2_ITERATIONS)
            dos.write(salt)
            dos.write(iv)
            dos.writeInt(ct.size)
            dos.write(ct)
            dos.flush()
        } finally {
            // Scrub the derived key from memory as best we can.
            (key.encoded as? ByteArray)?.fill(0)
        }
    }

    /** Read a .ltbak file from [input]. Returns the decrypted JSON bytes. */
    fun decrypt(input: InputStream, passphrase: CharArray): ByteArray {
        val dis = DataInputStream(input)
        val magic = ByteArray(4).also { dis.readFully(it) }
        if (!magic.contentEquals(MAGIC)) throw BadMagicException("Not a .ltbak file")
        val format = dis.readByte()
        if (format != FORMAT_VERSION) throw BadMagicException("Unsupported backup format v$format")
        val iterations = dis.readInt()
        val salt = ByteArray(SALT_LEN).also { dis.readFully(it) }
        val iv = ByteArray(IV_LEN).also { dis.readFully(it) }
        val ctLen = dis.readInt()
        val ct = ByteArray(ctLen).also { dis.readFully(it) }

        val key = deriveKey(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGO)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ct)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw BadPassphraseException(e)
        } catch (e: javax.crypto.BadPaddingException) {
            throw BadPassphraseException(e)
        } finally {
            (key.encoded as? ByteArray)?.fill(0)
        }
    }

    private fun deriveKey(
        passphrase: CharArray,
        salt: ByteArray,
        iterations: Int = PBKDF2_ITERATIONS
    ): SecretKey {
        // If the user entered nothing, treat as empty passphrase rather than
        // failing — we still encrypt so the file format is consistent.
        val pw = if (passphrase.isEmpty()) charArrayOf(' ') else passphrase
        val spec = PBEKeySpec(pw, salt, iterations, KEY_LEN_BITS)
        try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
            val raw = factory.generateSecret(spec).encoded
            return SecretKeySpec(raw, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
