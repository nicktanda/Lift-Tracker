package com.tke.lifttracker.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.tke.lifttracker.domain.logic.LiftCalculations
import com.tke.lifttracker.domain.model.LiftScreenModel
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * PDF export using Android's built-in PdfDocument.
 *
 * Two document shapes:
 *  • A3 Site Sheet — the full task × week matrix, designed to be pinned on a
 *    site board. Portrait A3 (842 × 1191 pt) chosen so task names read left
 *    to right with the week columns across the top.
 *  • Summary — single page, key tiles + task totals, intended for email.
 *
 * We intentionally avoid a heavyweight PDF library: PdfDocument is offline-safe,
 * produces small files, and doesn't require any extra permissions.
 */
class PdfExporter(private val context: Context) {

    private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

    private val titlePaint = Paint().apply {
        color = STEEL
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    private val headerPaint = Paint().apply {
        color = STEEL
        textSize = 11f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    private val bodyPaint = Paint().apply {
        color = INK
        textSize = 10f
        typeface = Typeface.SANS_SERIF
        isAntiAlias = true
    }
    private val redPaint = Paint(bodyPaint).apply { color = TKE_RED }
    private val mutedPaint = Paint().apply {
        color = INK_MUTED
        textSize = 10f
        typeface = Typeface.SANS_SERIF
        isAntiAlias = true
    }
    private val linePaint = Paint().apply {
        color = DIVIDER
        strokeWidth = 0.5f
    }
    private val bandPaint = Paint().apply { color = BAND }

    /** A3 portrait — 297 × 420 mm at 72pt/inch ≈ 842 × 1191 pt. */
    fun exportA3SiteSheet(model: LiftScreenModel): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 1191, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        drawHeader(canvas, model, title = "A3 Site Sheet")
        drawTasksMatrix(canvas, model, top = 140f, pageWidth = 842, bottomLimit = 1150f)

        doc.finishPage(page)

        val file = File(
            ExportPaths.exportsDir(context),
            "LiftTracker-${ExportPaths.safeFileName(model.job.jobName)}-${model.lift.liftName}-A3-${ExportPaths.timestamp()}.pdf"
        )
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /** A4 portrait summary — 595 × 842 pt. */
    fun exportSummary(model: LiftScreenModel): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        drawHeader(canvas, model, title = "Site Summary")
        drawSummaryBlocks(canvas, model, top = 140f)
        drawCompactTaskList(canvas, model, top = 380f, bottomLimit = 820f, pageWidth = 595)

        doc.finishPage(page)

        val file = File(
            ExportPaths.exportsDir(context),
            "LiftTracker-${ExportPaths.safeFileName(model.job.jobName)}-${model.lift.liftName}-Summary-${ExportPaths.timestamp()}.pdf"
        )
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    // -- Drawing helpers --

    private fun drawHeader(canvas: Canvas, model: LiftScreenModel, title: String) {
        // Steel band across the top — doubles as the "TKE branded" strip.
        val band = Paint().apply { color = STEEL_DARK }
        canvas.drawRect(0f, 0f, canvas.width.toFloat(), 72f, band)

        val white = Paint(titlePaint).apply { color = Color.WHITE }
        canvas.drawText("TKE Lift Tracker", 32f, 32f, white)

        val whiteBody = Paint(bodyPaint).apply { color = Color.WHITE }
        canvas.drawText(title, 32f, 56f, whiteBody)

        // Job / lift block.
        val y = 96f
        canvas.drawText(model.job.jobName, 32f, y, titlePaint)
        canvas.drawText(
            "Lift: ${model.lift.liftName}   •   Start: ${LocalDate.ofEpochDay(model.job.startDateEpochDay).format(dateFmt)}   •   Duration: ${model.job.durationWeeks} wk   •   Week ${model.currentWeek}",
            32f, y + 16f, mutedPaint
        )
    }

    private fun drawSummaryBlocks(canvas: Canvas, model: LiftScreenModel, top: Float) {
        val totals = model.totals
        val tiles = listOf(
            "Included baseline" to "${fmt(totals.includedBaseline)} h",
            "Actual" to "${fmt(totals.actual)} h",
            "Remaining" to "${fmtSigned(totals.remaining)} h",
            "% duration elapsed" to "${fmt(model.percentElapsed)} %"
        )
        val tileW = 130f
        val tileH = 80f
        val gap = 12f
        var x = 32f
        tiles.forEachIndexed { i, (label, value) ->
            val rectL = x
            val rectT = top
            val rectR = x + tileW
            val rectB = top + tileH
            canvas.drawRect(rectL, rectT, rectR, rectB, bandPaint)
            canvas.drawText(label.uppercase(), rectL + 10f, rectT + 18f, mutedPaint)
            val valuePaint = if (i == 2 && totals.remaining < 0.0) redPaint else titlePaint
            canvas.drawText(value, rectL + 10f, rectT + 50f, valuePaint)
            x += tileW + gap
        }
    }

    private fun drawCompactTaskList(canvas: Canvas, model: LiftScreenModel, top: Float, bottomLimit: Float, pageWidth: Int) {
        val cols = listOf("Task", "Baseline", "Override", "Actual", "Remaining")
        val widths = floatArrayOf(260f, 60f, 60f, 60f, 70f)
        val leftX = 32f

        var y = top
        canvas.drawText("Tasks (included only)", leftX, y, titlePaint)
        y += 16f

        var x = leftX
        cols.forEachIndexed { i, c ->
            canvas.drawText(c.uppercase(), x, y, headerPaint)
            x += widths[i]
        }
        y += 6f
        canvas.drawLine(leftX, y, leftX + widths.sum(), y, linePaint)
        y += 14f

        model.rows.filter { it.row.included }.forEach { r ->
            if (y > bottomLimit) return@forEach
            x = leftX
            canvas.drawText(clip(r.row.taskName, 60), x, y, bodyPaint); x += widths[0]
            canvas.drawText(fmt(r.row.baselineHours), x, y, bodyPaint); x += widths[1]
            canvas.drawText(r.row.overrideHours?.let(::fmt) ?: "—", x, y, bodyPaint); x += widths[2]
            canvas.drawText(fmt(r.actualHours), x, y, bodyPaint); x += widths[3]
            canvas.drawText(
                fmtSigned(r.remainingHours),
                x, y,
                if (r.isOverrun) redPaint else bodyPaint
            )
            y += 14f
        }
    }

    /**
     * Task × Week matrix for the A3 sheet. Compresses each weekly cell to ~26 pt
     * wide — a 12-week job fits comfortably at this page width, longer jobs
     * scale down via font size.
     */
    private fun drawTasksMatrix(canvas: Canvas, model: LiftScreenModel, top: Float, pageWidth: Int, bottomLimit: Float) {
        val leftMargin = 32f
        val rightMargin = 32f
        val taskColW = 220f
        val estColW = 54f
        val actualColW = 54f
        val remainingColW = 60f
        val availableWeekWidth = pageWidth - leftMargin - rightMargin - taskColW - estColW - actualColW - remainingColW
        val weekCount = model.job.durationWeeks.coerceAtLeast(1)
        val weekColW = (availableWeekWidth / weekCount).coerceAtLeast(22f)

        var y = top + 12f

        // Header row
        var x = leftMargin
        canvas.drawText("TASK", x, y, headerPaint); x += taskColW
        for (w in 1..weekCount) {
            canvas.drawText("W$w", x, y, headerPaint)
            x += weekColW
        }
        canvas.drawText("EST", x, y, headerPaint); x += estColW
        canvas.drawText("ACT", x, y, headerPaint); x += actualColW
        canvas.drawText("REM", x, y, headerPaint)

        y += 4f
        canvas.drawLine(leftMargin, y, pageWidth - rightMargin, y, linePaint)
        y += 12f

        // Rows
        model.rows.filter { it.row.included }.forEachIndexed { idx, r ->
            if (y > bottomLimit - 24f) return@forEachIndexed
            if (idx % 2 == 0) {
                canvas.drawRect(leftMargin, y - 10f, pageWidth - rightMargin, y + 4f, bandPaint)
            }
            x = leftMargin
            canvas.drawText(clip(r.row.taskName, 48), x, y, bodyPaint); x += taskColW

            val byWeek = model.entriesByLiftTaskId[r.row.id].orEmpty().associateBy { it.weekNumber }
            for (w in 1..weekCount) {
                val hours = byWeek[w]?.hours
                if (hours != null) {
                    canvas.drawText(fmt(hours), x, y, bodyPaint)
                }
                x += weekColW
            }
            canvas.drawText(fmt(r.estFinal), x, y, bodyPaint); x += estColW
            canvas.drawText(fmt(r.actualHours), x, y, bodyPaint); x += actualColW
            val paint = if (r.isOverrun) redPaint else bodyPaint
            canvas.drawText(fmtSigned(r.remainingHours), x, y, paint)

            y += 18f
        }

        // Totals footer
        y += 6f
        canvas.drawLine(leftMargin, y, pageWidth - rightMargin, y, linePaint)
        y += 16f
        val totals = model.totals
        canvas.drawText("TOTAL (included)", leftMargin, y, headerPaint)
        val totalsX = pageWidth - rightMargin - estColW - actualColW - remainingColW
        canvas.drawText(fmt(totals.includedEstFinal), totalsX, y, headerPaint)
        canvas.drawText(fmt(totals.actual), totalsX + estColW, y, headerPaint)
        val remainingPaint = if (totals.remaining < 0.0) redPaint else headerPaint
        canvas.drawText(fmtSigned(totals.remaining), totalsX + estColW + actualColW, y, remainingPaint)
    }

    private fun fmt(v: Double): String {
        val r = Math.round(v * 10.0) / 10.0
        return if (r == r.toLong().toDouble()) r.toLong().toString() else "%.1f".format(r)
    }

    private fun fmtSigned(v: Double): String {
        val r = Math.round(v * 10.0) / 10.0
        val abs = if (r < 0) -r else r
        val body = if (abs == abs.toLong().toDouble()) abs.toLong().toString() else "%.1f".format(abs)
        return if (r < 0) "-$body" else body
    }

    private fun clip(s: String, max: Int): String =
        if (s.length <= max) s else s.substring(0, max - 1) + "…"

    companion object {
        private const val STEEL = 0xFF1C2733.toInt()
        private const val STEEL_DARK = 0xFF0E141B.toInt()
        private const val INK = 0xFF111418.toInt()
        private const val INK_MUTED = 0xFF4A5260.toInt()
        private const val TKE_RED = 0xFFE4002B.toInt()
        private const val DIVIDER = 0xFFD6DAE0.toInt()
        private const val BAND = 0xFFF6F7F9.toInt()
    }
}
