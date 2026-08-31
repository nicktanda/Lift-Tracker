package com.tke.lifttracker.export

import android.content.Context
import com.tke.lifttracker.domain.model.LiftScreenModel
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFWorkbook

private fun CellStyle.setAllBorders(style: BorderStyle) {
    borderTop = style
    borderBottom = style
    borderLeft = style
    borderRight = style
}

/**
 * Flat .xlsx export. Values only — no formulas — so the file is "read-only" in
 * the sense that downstream consumers can't break the calculations by editing
 * a single cell. Includes three sheets:
 *   1. Site Summary — cover sheet with metadata + totals.
 *   2. Tasks — one row per included task with baseline/override/actual/remaining.
 *   3. Weekly — task × week matrix of logged hours.
 *
 * POI is heavy but it's the only battle-tested .xlsx writer on Android. The
 * alternative (hand-rolling OOXML zip) isn't worth maintaining.
 */
class ExcelExporter(private val context: Context) {

    fun exportFlat(model: LiftScreenModel): File {
        val workbook = XSSFWorkbook()
        val cream = workbook.createCellStyle().apply {
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
            setAllBorders(BorderStyle.THIN)
        }
        val headerStyle = workbook.createCellStyle().apply {
            val font = workbook.createFont().apply {
                bold = true
                color = IndexedColors.WHITE.index
            }
            setFont(font)
            fillForegroundColor = IndexedColors.GREY_80_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
            setAllBorders(BorderStyle.THIN)
        }
        val bordered = workbook.createCellStyle().apply {
            setAllBorders(BorderStyle.THIN)
        }
        val negative = workbook.createCellStyle().apply {
            setAllBorders(BorderStyle.THIN)
            val font = workbook.createFont().apply {
                color = IndexedColors.RED.index
                bold = true
            }
            setFont(font)
        }

        // --- Sheet 1: Summary ---
        val summary = workbook.createSheet("Summary")
        val startDate = LocalDate.ofEpochDay(model.job.startDateEpochDay)
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        putKv(summary, 0, "Site", model.job.jobName, cream, bordered)
        putKv(summary, 1, "Lift", model.lift.liftName, cream, bordered)
        putKv(summary, 2, "Status", model.job.status.name, cream, bordered)
        putKv(summary, 3, "Start date", startDate.format(fmt), cream, bordered)
        putKv(summary, 4, "Duration (weeks)", model.job.durationWeeks.toString(), cream, bordered)
        putKv(summary, 5, "Current week", model.currentWeek.toString(), cream, bordered)
        putKv(summary, 6, "% duration elapsed", "%.1f".format(model.percentElapsed), cream, bordered)
        putKv(summary, 7, "Included baseline (h)", model.totals.includedBaseline.toString(), cream, bordered)
        putKv(summary, 8, "Included est. final (h)", model.totals.includedEstFinal.toString(), cream, bordered)
        putKv(summary, 9, "Actual (h)", model.totals.actual.toString(), cream, bordered)
        putKv(summary, 10, "Remaining (h)", model.totals.remaining.toString(),
            cream, if (model.totals.remaining < 0.0) negative else bordered)
        summary.setColumnWidth(0, 220 * 35)
        summary.setColumnWidth(1, 260 * 35)

        // --- Sheet 2: Tasks ---
        val tasks = workbook.createSheet("Tasks")
        val taskHeader = listOf(
            "Task", "Included", "Baseline", "Override", "Est. Final",
            "Actual", "Remaining", "Completed", "Completed at Week"
        )
        val hr = tasks.createRow(0)
        taskHeader.forEachIndexed { i, h ->
            val cell = hr.createCell(i)
            cell.setCellValue(h)
            cell.cellStyle = headerStyle
        }
        model.rows.forEachIndexed { idx, r ->
            val row = tasks.createRow(idx + 1)
            row.createCell(0).apply { setCellValue(r.row.taskName); cellStyle = bordered }
            row.createCell(1).apply { setCellValue(r.row.included); cellStyle = bordered }
            row.createCell(2).apply { setCellValue(r.row.baselineHours); cellStyle = bordered }
            row.createCell(3).apply {
                r.row.overrideHours?.let(::setCellValue)
                cellStyle = bordered
            }
            row.createCell(4).apply { setCellValue(r.estFinal); cellStyle = bordered }
            row.createCell(5).apply { setCellValue(r.actualHours); cellStyle = bordered }
            row.createCell(6).apply {
                setCellValue(r.remainingHours)
                cellStyle = if (r.isOverrun) negative else bordered
            }
            row.createCell(7).apply { setCellValue(r.row.completed); cellStyle = bordered }
            row.createCell(8).apply {
                r.row.completedAtWeek?.let { setCellValue(it.toDouble()) }
                cellStyle = bordered
            }
        }
        (0..taskHeader.lastIndex).forEach { tasks.setColumnWidth(it, 150 * 35) }
        tasks.setColumnWidth(0, 320 * 35)

        // --- Sheet 3: Weekly matrix ---
        val weekly = workbook.createSheet("Weekly")
        val weeks = (1..model.job.durationWeeks).toList()
        val header = weekly.createRow(0)
        header.createCell(0).apply { setCellValue("Task"); cellStyle = headerStyle }
        weeks.forEachIndexed { i, w ->
            val cell = header.createCell(i + 1)
            cell.setCellValue("W$w")
            cell.cellStyle = headerStyle
        }
        header.createCell(weeks.size + 1).apply { setCellValue("Total"); cellStyle = headerStyle }

        model.rows.filter { it.row.included }.forEachIndexed { idx, r ->
            val row = weekly.createRow(idx + 1)
            row.createCell(0).apply { setCellValue(r.row.taskName); cellStyle = bordered }
            val byWeek = model.entriesByLiftTaskId[r.row.id].orEmpty().associateBy { it.weekNumber }
            var rowTotal = 0.0
            weeks.forEachIndexed { i, w ->
                val cell = row.createCell(i + 1)
                val h = byWeek[w]?.hours
                if (h != null) {
                    cell.setCellValue(h)
                    rowTotal += h
                }
                cell.cellStyle = bordered
            }
            row.createCell(weeks.size + 1).apply {
                setCellValue(rowTotal)
                cellStyle = bordered
            }
        }
        weekly.setColumnWidth(0, 320 * 35)
        (1..weeks.size + 1).forEach { weekly.setColumnWidth(it, 80 * 35) }

        // Freeze headers on the matrix for easier horizontal scrolling.
        weekly.createFreezePane(1, 1)
        tasks.createFreezePane(1, 1)

        val file = File(
            ExportPaths.exportsDir(context),
            "LiftTracker-${ExportPaths.safeFileName(model.job.jobName)}-${model.lift.liftName}-${ExportPaths.timestamp()}.xlsx"
        )
        FileOutputStream(file).use { workbook.write(it) }
        workbook.close()
        return file
    }

    private fun putKv(
        sheet: org.apache.poi.ss.usermodel.Sheet,
        rowIdx: Int,
        key: String,
        value: String,
        keyStyle: org.apache.poi.ss.usermodel.CellStyle,
        valueStyle: org.apache.poi.ss.usermodel.CellStyle
    ) {
        val row = sheet.createRow(rowIdx)
        row.createCell(0).apply { setCellValue(key); cellStyle = keyStyle }
        row.createCell(1).apply { setCellValue(value); cellStyle = valueStyle }
    }
}
