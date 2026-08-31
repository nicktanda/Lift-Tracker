package com.tke.lifttracker.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tke.lifttracker.R
import com.tke.lifttracker.data.entity.JobStatus
import com.tke.lifttracker.di.ViewModelFactory
import com.tke.lifttracker.domain.model.JobCardModel
import com.tke.lifttracker.ui.components.BrandHeader
import com.tke.lifttracker.ui.components.formatSignedHours
import com.tke.lifttracker.ui.theme.Palette
import java.time.format.DateTimeFormatter
import java.time.LocalDate

/**
 * Home screen: grid of site cards. Tablet-first two-column layout, collapses to
 * a single column on compact screens (< ~600dp wide). The FAB is the primary
 * entry point for adding a new site; everything else is card-scoped.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onAddJob: () -> Unit,
    onOpenLift: (jobId: Long, liftId: Long) -> Unit,
    onOpenBackup: () -> Unit,
    vm: HomeViewModel = viewModel(factory = ViewModelFactory())
) {
    val cards by vm.cards.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    var menuForJobId by remember { mutableStateOf<Long?>(null) }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            BrandHeader(
                title = stringResource(R.string.home_title),
                trailing = {
                    IconButton(onClick = onOpenBackup) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Backup & Restore",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddJob,
                containerColor = Palette.TkeRed,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.home_add_site), fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            FilterRow(filter, onChange = vm::setFilter)

            if (cards.isEmpty()) {
                EmptyState()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    contentPadding = PaddingValues(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(cards, key = { it.job.id }) { card ->
                        JobCard(
                            card = card,
                            onClick = {
                                // Open the first lift by default; if none exist (should be
                                // impossible since creation seeds at least one), the card
                                // click is a no-op.
                                // The actual lift id is resolved via the "first lift" field
                                // exposed below via lift list in ViewModel — however to keep
                                // cards decoupled from live lift IDs, we navigate with liftId=0
                                // and let the LiftScreen handle the "no lift, pick one" flow.
                                onOpenLift(card.job.id, 0L)
                            },
                            onLongPress = { menuForJobId = card.job.id }
                        )
                    }
                }
            }
        }
    }

    // Long-press context menu (bottom sheet would work too; a dropdown is lighter)
    val menuFor = menuForJobId
    if (menuFor != null) {
        val card = cards.firstOrNull { it.job.id == menuFor }
        if (card != null) {
            AlertDialog(
                onDismissRequest = { menuForJobId = null },
                title = { Text(card.job.jobName) },
                text = {
                    Column {
                        Text(
                            "Status: ${card.job.status.name}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        menuForJobId = null
                        confirmDeleteId = menuFor
                    }) { Text(stringResource(R.string.delete), color = Palette.TkeRed) }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (card.job.status) {
                            JobStatus.Active -> {
                                TextButton(onClick = {
                                    vm.markComplete(menuFor); menuForJobId = null
                                }) { Text("Mark complete") }
                                TextButton(onClick = {
                                    vm.archive(menuFor); menuForJobId = null
                                }) { Text(stringResource(R.string.archive)) }
                            }
                            JobStatus.Complete -> {
                                TextButton(onClick = {
                                    vm.archive(menuFor); menuForJobId = null
                                }) { Text(stringResource(R.string.archive)) }
                            }
                            JobStatus.Archived -> {
                                TextButton(onClick = {
                                    vm.unarchive(menuFor); menuForJobId = null
                                }) { Text(stringResource(R.string.unarchive)) }
                            }
                        }
                        TextButton(onClick = { menuForJobId = null }) { Text(stringResource(R.string.close)) }
                    }
                }
            )
        }
    }

    val deleteId = confirmDeleteId
    if (deleteId != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text("Delete site?") },
            text = { Text("This removes the site and all its lifts, tasks, and weekly entries. Consider exporting a backup first.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(deleteId)
                    confirmDeleteId = null
                }) { Text(stringResource(R.string.delete), color = Palette.TkeRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text(stringResource(R.string.cancel)) }
            },
            properties = DialogProperties(dismissOnClickOutside = true)
        )
    }
}

@Composable
private fun FilterRow(
    filter: HomeViewModel.Filter,
    onChange: (HomeViewModel.Filter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filter == HomeViewModel.Filter.All,
            onClick = { onChange(HomeViewModel.Filter.All) },
            label = { Text(stringResource(R.string.home_filter_all)) }
        )
        FilterChip(
            selected = filter == HomeViewModel.Filter.Active,
            onClick = { onChange(HomeViewModel.Filter.Active) },
            label = { Text(stringResource(R.string.home_filter_active)) }
        )
        FilterChip(
            selected = filter == HomeViewModel.Filter.Complete,
            onClick = { onChange(HomeViewModel.Filter.Complete) },
            label = { Text(stringResource(R.string.home_filter_complete)) }
        )
        FilterChip(
            selected = filter == HomeViewModel.Filter.Archived,
            onClick = { onChange(HomeViewModel.Filter.Archived) },
            label = { Text(stringResource(R.string.home_filter_archived)) }
        )
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.home_empty),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JobCard(
    card: JobCardModel,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val isOverrun = card.hasOverrun
    val border = if (isOverrun) Palette.TkeRed else MaterialTheme.colorScheme.outline
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isOverrun) 2.dp else 1.dp,
                color = border,
                shape = RoundedCornerShape(14.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = card.job.jobName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(card.job.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Starts ${formatDate(card.job.startDateEpochDay)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Metric(
                    label = "Lifts",
                    value = card.liftCount.toString()
                )
                Metric(
                    label = "Weeks",
                    value = "${card.weeksElapsed} / ${card.durationWeeks}"
                )
                Metric(
                    label = "Remaining",
                    value = "${formatSignedHours(card.remainingTotalHours)} h",
                    valueColor = if (isOverrun) Palette.TkeRed else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun StatusPill(status: JobStatus) {
    val (bg, fg) = when (status) {
        JobStatus.Active -> Palette.Steel700 to Color.White
        JobStatus.Complete -> Palette.OkGreen to Color.White
        JobStatus.Archived -> Palette.SurfaceMid to Palette.Ink
    }
    Surface(color = bg, shape = RoundedCornerShape(100.dp)) {
        Text(
            status.name.uppercase(),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatDate(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return date.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
}
