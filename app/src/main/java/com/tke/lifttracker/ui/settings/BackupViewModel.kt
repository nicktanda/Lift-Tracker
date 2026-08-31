package com.tke.lifttracker.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tke.lifttracker.backup.BackupCodec
import com.tke.lifttracker.backup.BackupManager
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BackupViewModel(
    private val backupManager: BackupManager
) : ViewModel() {

    sealed interface Status {
        data object Idle : Status
        data object InProgress : Status
        data class Success(val message: String, val file: File? = null) : Status
        data class Failure(val message: String) : Status
    }

    private val _status = MutableStateFlow<Status>(Status.Idle)
    val status: StateFlow<Status> = _status.asStateFlow()

    fun reset() { _status.value = Status.Idle }

    fun exportBackup(passphrase: CharArray, targetUri: Uri?) {
        _status.value = Status.InProgress
        viewModelScope.launch {
            try {
                val result = backupManager.exportBackup(passphrase, targetUri)
                _status.value = Status.Success("Backup saved: ${result.file.name}", result.file)
            } catch (t: Throwable) {
                _status.value = Status.Failure(t.message ?: "Backup failed")
            } finally {
                // Clear passphrase bytes in memory.
                passphrase.fill('\u0000')
            }
        }
    }

    fun restoreBackup(uri: Uri, passphrase: CharArray) {
        _status.value = Status.InProgress
        viewModelScope.launch {
            try {
                backupManager.restoreFromUri(uri, passphrase)
                _status.value = Status.Success("Restore complete. Data replaced.")
            } catch (e: BackupCodec.BadPassphraseException) {
                _status.value = Status.Failure("Incorrect passphrase.")
            } catch (e: BackupCodec.BadMagicException) {
                _status.value = Status.Failure(e.message ?: "Not a valid .ltbak file.")
            } catch (t: Throwable) {
                _status.value = Status.Failure(t.message ?: "Restore failed")
            } finally {
                passphrase.fill('\u0000')
            }
        }
    }
}
