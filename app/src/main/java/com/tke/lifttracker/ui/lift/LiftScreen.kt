package com.tke.lifttracker.ui.lift

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tke.lifttracker.R
import com.tke.lifttracker.di.ViewModelFactory
import com.tke.lifttracker.ui.components.BrandHeader

/**
 * Container for the four lift tabs. Handles the lift dropdown (to switch between
 * lifts on the same job) in the header.
 */
@Composable
fun LiftScreen(
    jobId: Long,
    liftId: Long,
    extras: CreationExtras,
    onBack: () -> Unit,
    onNavigateToLift: (jobId: Long, liftId: Long) -> Unit
) {
    val vm: LiftViewModel = viewModel(
        factory = ViewModelFactory(),
        extras = extras
    )
    val model by vm.screen.collectAsStateWithLifecycle()
    val lifts by vm.liftList.collectAsStateWithLifecycle()

    // If caller passed liftId=0, auto-redirect to the first real lift.
    LaunchedEffect(lifts) {
        if (liftId == 0L && lifts.isNotEmpty()) {
            onNavigateToLift(jobId, lifts.first().id)
        }
    }

    var tab by remember { mutableIntStateOf(0) }
    var switcherOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BrandHeader(
                title = model?.job?.jobName ?: "",
                onBack = onBack,
                trailing = {
                    Box {
                        AssistChip(
                            onClick = { switcherOpen = true },
                            label = { Text(model?.lift?.liftName ?: "—") }
                        )
                        DropdownMenu(expanded = switcherOpen, onDismissRequest = { switcherOpen = false }) {
                            lifts.forEach { l ->
                                DropdownMenuItem(
                                    text = { Text(l.liftName) },
                                    onClick = {
                                        switcherOpen = false
                                        onNavigateToLift(jobId, l.id)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            TabRow(selectedTabIndex = tab) {
                listOf(
                    R.string.tab_tasks,
                    R.string.tab_weekly,
                    R.string.tab_summary,
                    R.string.tab_exports
                ).forEachIndexed { i, res ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        text = { Text(stringResource(res)) }
                    )
                }
            }

            if (model == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                when (tab) {
                    0 -> TasksTab(model = model!!, vm = vm)
                    1 -> WeeklyEntryTab(model = model!!, vm = vm)
                    2 -> SummaryTab(model = model!!)
                    3 -> ExportsTab(vm = vm)
                }
            }
        }
    }
}
