package com.tke.lifttracker.ui.newjob

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.TaskEntity
import com.tke.lifttracker.data.repository.JobRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * VM for the 3-step site creation wizard.
 *  • Step 1 — site name / start date / duration
 *  • Step 2 — number of lifts (names are auto-generated Lift 1..N, renameable later)
 *  • Step 3 — baseline task inclusion + optional hour override
 *
 * State is held entirely in memory; nothing is persisted until [submit] succeeds.
 */
class NewJobViewModel(
    private val jobRepository: JobRepository,
    database: AppDatabase
) : ViewModel() {

    data class Step1(
        val name: String = "",
        val startDate: LocalDate = LocalDate.now(),
        val durationWeeks: Int = 12
    ) {
        fun isValid() = name.isNotBlank() && durationWeeks in 1..52
    }

    data class Step2(val liftCount: Int = 1) {
        fun isValid() = liftCount in 1..64
    }

    data class TaskChoice(
        val task: TaskEntity,
        val included: Boolean,
        val overrideText: String // raw text — parsed at submit
    )

    private val _step1 = MutableStateFlow(Step1())
    val step1: StateFlow<Step1> = _step1.asStateFlow()

    private val _step2 = MutableStateFlow(Step2())
    val step2: StateFlow<Step2> = _step2.asStateFlow()

    private val _taskChoices = MutableStateFlow<List<TaskChoice>>(emptyList())
    val taskChoices: StateFlow<List<TaskChoice>> = _taskChoices.asStateFlow()

    val baselineTasks: StateFlow<List<TaskEntity>> = database.taskDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // Seed choices once baseline tasks load.
        viewModelScope.launch {
            baselineTasks.collect { list ->
                if (_taskChoices.value.isEmpty() && list.isNotEmpty()) {
                    _taskChoices.value = list.map { TaskChoice(it, it.defaultIncluded, "") }
                }
            }
        }
    }

    fun updateStep1(update: (Step1) -> Step1) = _step1.update(update)
    fun updateStep2(update: (Step2) -> Step2) = _step2.update(update)

    fun toggleInclude(taskId: Long, included: Boolean) {
        _taskChoices.update { choices ->
            choices.map { if (it.task.id == taskId) it.copy(included = included) else it }
        }
    }

    fun setOverrideText(taskId: Long, text: String) {
        _taskChoices.update { choices ->
            choices.map { if (it.task.id == taskId) it.copy(overrideText = text) else it }
        }
    }

    suspend fun submit(): Long = withContext(Dispatchers.IO) {
        val s1 = _step1.value
        val s2 = _step2.value
        val choices = _taskChoices.value
        require(s1.isValid()) { "Site details are incomplete." }
        require(s2.isValid()) { "Lift count must be 1..64." }

        val inclusion = choices.associate { it.task.id to it.included }
        val overrides = choices.associate { choice ->
            val parsed = choice.overrideText.trim().replace(",", ".").toDoubleOrNull()
            choice.task.id to parsed
        }
        val liftNames = (1..s2.liftCount).map { "Lift $it" }

        jobRepository.createJob(
            jobName = s1.name,
            startDateEpochDay = s1.startDate.toEpochDay(),
            durationWeeks = s1.durationWeeks,
            liftNames = liftNames,
            taskInclusion = inclusion,
            taskOverrides = overrides
        )
    }
}
