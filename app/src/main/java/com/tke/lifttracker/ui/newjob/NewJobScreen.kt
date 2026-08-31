package com.tke.lifttracker.ui.newjob

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tke.lifttracker.R
import com.tke.lifttracker.di.ViewModelFactory
import com.tke.lifttracker.ui.components.BrandHeader
import com.tke.lifttracker.ui.theme.Palette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/**
 * Three-step wizard. Kept linear rather than a tab bar — on-site users should
 * progress through the flow once; power-user corrections happen later via the
 * Tasks tab on each lift.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewJobScreen(
    onCancel: () -> Unit,
    onCreated: () -> Unit,
    vm: NewJobViewModel = viewModel(factory = ViewModelFactory())
) {
    var step by remember { mutableStateOf(1) }
    val scope = rememberCoroutineScope()
    val step1 by vm.step1.collectAsStateWithLifecycle()
    val step2 by vm.step2.collectAsStateWithLifecycle()
    val choices by vm.taskChoices.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            BrandHeader(
                title = stringResource(R.string.new_site_title),
                onBack = onCancel
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            LinearProgressIndicator(
                progress = { step / 3f },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = Palette.TkeRed
            )
            StepLabels(step)
            when (step) {
                1 -> Step1View(step1, vm::updateStep1)
                2 -> Step2View(step2, vm::updateStep2)
                3 -> Step3View(choices, vm)
            }
            Spacer(Modifier.weight(1f))
            NavRow(
                step = step,
                onBack = {
                    if (step == 1) onCancel() else step--
                },
                onNext = {
                    if (step < 3) step++ else scope.launch {
                        vm.submit()
                        onCreated()
                    }
                },
                canAdvance = when (step) {
                    1 -> step1.isValid()
                    2 -> step2.isValid()
                    3 -> choices.isNotEmpty()
                    else -> false
                }
            )
        }
    }
}

@Composable
private fun StepLabels(step: Int) {
    Row(
        Modifier.fillMaxWidth().padding(20.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        listOf(
            stringResource(R.string.new_site_step1),
            stringResource(R.string.new_site_step2),
            stringResource(R.string.new_site_step3)
        ).forEachIndexed { i, label ->
            val current = step == i + 1
            Text(
                "${i + 1}. $label",
                style = MaterialTheme.typography.titleMedium,
                color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Step1View(state: NewJobViewModel.Step1, update: ((NewJobViewModel.Step1) -> NewJobViewModel.Step1) -> Unit) {
    var datePickerOpen by remember { mutableStateOf(false) }
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy")

    Column(
        Modifier
            .padding(horizontal = 32.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        OutlinedTextField(
            value = state.name,
            onValueChange = { n -> update { it.copy(name = n) } },
            label = { Text(stringResource(R.string.new_site_job_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.startDate.format(formatter),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.new_site_start_date)) },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { datePickerOpen = true }) {
                Icon(Icons.Default.DateRange, contentDescription = "Pick date")
            }
        }
        OutlinedTextField(
            value = state.durationWeeks.toString(),
            onValueChange = { n ->
                val parsed = n.toIntOrNull()?.coerceIn(1, 52) ?: state.durationWeeks
                update { it.copy(durationWeeks = parsed) }
            },
            label = { Text(stringResource(R.string.new_site_duration)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (datePickerOpen) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.startDate.atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        update { it.copy(startDate = picked) }
                    }
                    datePickerOpen = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { datePickerOpen = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun Step2View(state: NewJobViewModel.Step2, update: ((NewJobViewModel.Step2) -> NewJobViewModel.Step2) -> Unit) {
    Column(
        Modifier.padding(horizontal = 32.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = state.liftCount.toString(),
            onValueChange = { v ->
                val parsed = v.toIntOrNull()?.coerceIn(1, 64) ?: state.liftCount
                update { it.copy(liftCount = parsed) }
            },
            label = { Text(stringResource(R.string.new_site_lift_count)) },
            supportingText = { Text(stringResource(R.string.new_site_lift_count_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Step3View(choices: List<NewJobViewModel.TaskChoice>, vm: NewJobViewModel) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().height(480.dp)
    ) {
        items(choices, key = { it.task.id }) { choice ->
            TaskChoiceRow(
                choice = choice,
                onToggle = { vm.toggleInclude(choice.task.id, it) },
                onOverrideChanged = { vm.setOverrideText(choice.task.id, it) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun TaskChoiceRow(
    choice: NewJobViewModel.TaskChoice,
    onToggle: (Boolean) -> Unit,
    onOverrideChanged: (String) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = choice.included, onCheckedChange = onToggle)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(choice.task.taskName, style = MaterialTheme.typography.bodyLarge)
            Text(
                "Baseline ${choice.task.baselineHours} h",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedTextField(
            value = choice.overrideText,
            onValueChange = onOverrideChanged,
            label = { Text(stringResource(R.string.col_override)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.width(140.dp),
            enabled = choice.included
        )
    }
}

@Composable
private fun NavRow(
    step: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    canAdvance: Boolean
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
        Row(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(if (step == 1) stringResource(R.string.cancel) else stringResource(R.string.back))
            }
            Button(
                onClick = onNext,
                enabled = canAdvance
            ) {
                Text(if (step == 3) stringResource(R.string.new_site_finish) else stringResource(R.string.next))
            }
        }
    }
}
