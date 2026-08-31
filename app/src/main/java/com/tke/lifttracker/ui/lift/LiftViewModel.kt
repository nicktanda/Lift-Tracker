package com.tke.lifttracker.ui.lift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.Lift
import com.tke.lifttracker.data.entity.WeeklyEntry
import com.tke.lifttracker.data.repository.JobRepository
import com.tke.lifttracker.data.repository.LiftRepository
import com.tke.lifttracker.data.repository.LiftTaskRepository
import com.tke.lifttracker.domain.logic.LiftCalculations
import com.tke.lifttracker.domain.model.LiftScreenModel
import com.tke.lifttracker.domain.model.LiftTaskRow
import com.tke.lifttracker.export.ExcelExporter
import com.tke.lifttracker.export.PdfExporter
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * VM for the per-lift screen.
 *
 * Holds reactive state for Tasks/WeeklyEntry/Summary tabs. Exports are exposed
 * as suspending functions returning the generated File — the UI chooses how to
 * present (share sheet) them.
 */
class LiftViewModel(
    val jobId: Long,
    val liftId: Long,
    private val jobRepository: JobRepository,
    private val liftRepository: LiftRepository,
    private val liftTaskRepository: LiftTaskRepository,
    private val database: AppDatabase,
    private val pdfExporter: PdfExporter,
    private val excelExporter: ExcelExporter
) : ViewModel() {

    private val job: Flow<Job?> = jobRepository.observeById(jobId)
    private val lifts: Flow<List<Lift>> = liftRepository.observeByJob(jobId)
    private val baselineRows = liftTaskRepository.observeWithBaseline(liftId)
    private val weeklyEntries: Flow<List<WeeklyEntry>> = liftTaskRepository.observeEntriesForLift(liftId)

    val screen: StateFlow<LiftScreenModel?> = run {
        val flows: Array<Flow<Any?>> = arrayOf(job, lifts, baselineRows, weeklyEntries)
        combine(*flows) { values ->
            @Suppress("UNCHECKED_CAST")
            val j = values[0] as Job?
            @Suppress("UNCHECKED_CAST")
            val lifts = values[1] as List<Lift>
            @Suppress("UNCHECKED_CAST")
            val rows = values[2] as List<com.tke.lifttracker.data.dao.LiftTaskDao.LiftTaskWithBaseline>
            @Suppress("UNCHECKED_CAST")
            val entries = values[3] as List<WeeklyEntry>

            val selected = lifts.firstOrNull { it.id == liftId } ?: lifts.firstOrNull()
            if (j == null || selected == null) return@combine null

            val entriesByLt = entries.groupBy { it.liftTaskId }
            val taskRows = rows.map { r ->
                val est = LiftCalculations.estFinal(r.overrideHours, r.baselineHours)
                val actual = LiftCalculations.actualHours(entriesByLt[r.id].orEmpty())
                LiftTaskRow(
                    row = r,
                    actualHours = actual,
                    estFinal = est,
                    remainingHours = LiftCalculations.remainingHours(est, actual)
                )
            }
            val totals = LiftCalculations.liftTotals(rows, entriesByLt)
            val today = LocalDate.now()
            val start = LocalDate.ofEpochDay(j.startDateEpochDay)
            LiftScreenModel(
                job = j,
                lift = selected,
                rows = taskRows,
                entriesByLiftTaskId = entriesByLt,
                totals = totals,
                currentWeek = LiftCalculations.currentWeek(start, today),
                percentElapsed = LiftCalculations.percentElapsed(start, today, j.durationWeeks)
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    val liftList: StateFlow<List<Lift>> = lifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // -- Edits --
    fun setIncluded(liftTaskId: Long, included: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        liftTaskRepository.setIncluded(liftTaskId, included)
    }

    fun setOverride(liftTaskId: Long, hoursText: String) = viewModelScope.launch(Dispatchers.IO) {
        val parsed = hoursText.trim().replace(",", ".").toDoubleOrNull()
        liftTaskRepository.setOverride(liftTaskId, parsed)
    }

    fun setCompleted(liftTaskId: Long, completed: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        val week = screen.value?.currentWeek
        liftTaskRepository.setCompleted(liftTaskId, completed, if (completed) week else null)
    }

    fun setWeekEntry(liftTaskId: Long, week: Int, hoursText: String) = viewModelScope.launch(Dispatchers.IO) {
        val hours = hoursText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
        liftTaskRepository.upsertWeeklyEntry(liftTaskId, week, hours)
    }

    fun renameLift(name: String) = viewModelScope.launch(Dispatchers.IO) {
        liftRepository.rename(liftId, name)
    }

    // -- Exports --
    suspend fun exportA3(): File = withContext(Dispatchers.IO) {
        val model = screen.value ?: error("Screen not ready")
        pdfExporter.exportA3SiteSheet(model)
    }

    suspend fun exportSummary(): File = withContext(Dispatchers.IO) {
        val model = screen.value ?: error("Screen not ready")
        pdfExporter.exportSummary(model)
    }

    suspend fun exportXlsx(): File = withContext(Dispatchers.IO) {
        val model = screen.value ?: error("Screen not ready")
        excelExporter.exportFlat(model)
    }
}
