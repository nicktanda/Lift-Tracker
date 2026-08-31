package com.tke.lifttracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.JobStatus
import com.tke.lifttracker.data.repository.JobRepository
import com.tke.lifttracker.domain.logic.LiftCalculations
import com.tke.lifttracker.domain.model.JobCardModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Home screen VM.
 *
 * Pulls every job/lift/task/entry via reactive Room flows and folds them to
 * per-job cards in-memory. Cheap because this is a single-user tablet app —
 * a few hundred rows at most — and keeps all totals running through
 * [LiftCalculations] for parity with detail screens and exports.
 */
class HomeViewModel(
    private val jobRepository: JobRepository,
    private val database: AppDatabase
) : ViewModel() {

    enum class Filter { All, Active, Complete, Archived }

    private val _filter = MutableStateFlow(Filter.All)
    val filter: StateFlow<Filter> = _filter
    fun setFilter(f: Filter) { _filter.value = f }

    val cards: StateFlow<List<JobCardModel>> = run {
        val flows: Array<Flow<Any?>> = arrayOf(
            jobRepository.observeAll(),
            database.liftDao().observeAll(),
            database.liftTaskDao().observeAll(),
            database.weeklyEntryDao().observeAll(),
            database.taskDao().observeAll(),
            _filter
        )
        combine(*flows) { values ->
            @Suppress("UNCHECKED_CAST")
            buildCards(
                jobs = values[0] as List<Job>,
                lifts = values[1] as List<com.tke.lifttracker.data.entity.Lift>,
                liftTasks = values[2] as List<com.tke.lifttracker.data.entity.LiftTask>,
                entries = values[3] as List<com.tke.lifttracker.data.entity.WeeklyEntry>,
                baselineTasks = values[4] as List<com.tke.lifttracker.data.entity.TaskEntity>,
                filter = values[5] as Filter
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    private fun buildCards(
        jobs: List<Job>,
        lifts: List<com.tke.lifttracker.data.entity.Lift>,
        liftTasks: List<com.tke.lifttracker.data.entity.LiftTask>,
        entries: List<com.tke.lifttracker.data.entity.WeeklyEntry>,
        baselineTasks: List<com.tke.lifttracker.data.entity.TaskEntity>,
        filter: Filter
    ): List<JobCardModel> {
        val baselineById = baselineTasks.associateBy { it.id }
        val today = LocalDate.now()

        val filteredJobs = when (filter) {
            Filter.All -> jobs
            Filter.Active -> jobs.filter { it.status == JobStatus.Active }
            Filter.Complete -> jobs.filter { it.status == JobStatus.Complete }
            Filter.Archived -> jobs.filter { it.status == JobStatus.Archived }
        }

        val liftsByJob = lifts.groupBy { it.jobId }
        val liftTasksByLift = liftTasks.groupBy { it.liftId }
        val entriesByLiftTask = entries.groupBy { it.liftTaskId }

        return filteredJobs.map { job ->
            val jobLifts = liftsByJob[job.id].orEmpty()
            var estTotal = 0.0
            var actualTotal = 0.0
            for (lift in jobLifts) {
                val lts = liftTasksByLift[lift.id].orEmpty()
                for (lt in lts) {
                    if (!lt.included) continue
                    val baseline = baselineById[lt.taskId]?.baselineHours ?: 0.0
                    estTotal += LiftCalculations.estFinal(lt.overrideHours, baseline)
                    val es = entriesByLiftTask[lt.id].orEmpty()
                    actualTotal += LiftCalculations.actualHours(es)
                }
            }
            val remaining = estTotal - actualTotal
            val start = LocalDate.ofEpochDay(job.startDateEpochDay)
            val weeksElapsed = LiftCalculations.weeksElapsed(start, today, job.durationWeeks)

            JobCardModel(
                job = job,
                liftCount = jobLifts.size,
                weeksElapsed = weeksElapsed,
                durationWeeks = job.durationWeeks,
                remainingTotalHours = remaining,
                hasOverrun = remaining < 0.0
            )
        }
    }

    fun archive(jobId: Long) = viewModelScope.launch(Dispatchers.IO) { jobRepository.setStatus(jobId, JobStatus.Archived) }
    fun unarchive(jobId: Long) = viewModelScope.launch(Dispatchers.IO) { jobRepository.setStatus(jobId, JobStatus.Active) }
    fun markComplete(jobId: Long) = viewModelScope.launch(Dispatchers.IO) { jobRepository.setStatus(jobId, JobStatus.Complete) }
    fun delete(jobId: Long) = viewModelScope.launch(Dispatchers.IO) { jobRepository.delete(jobId) }
}
