package com.tke.lifttracker.ui.lift

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tke.lifttracker.data.entity.WeeklyEntry
import com.tke.lifttracker.domain.model.LiftScreenModel
import com.tke.lifttracker.domain.model.LiftTaskRow
import com.tke.lifttracker.ui.components.formatHours
import com.tke.lifttracker.ui.theme.Palette

/**
 * Week × Task grid. Rendering every cell as a full OutlinedTextField is fine for
 * a typical 12-week job with ~25 tasks (300 cells); each cell opens a focused
 * dialog on tap to keep the on-screen keyboard from covering the grid.
 *
 * We read the hours per (liftTask, week) from the already-flattened map in the
 * screen model. Weeks run from 1..durationWeeks of the job.
 */
@Composable
fun WeeklyEntryTab(model: LiftScreenModel, vm: LiftViewModel) {
    val weeks = (1..model.job.durationWeeks).toList()
    val scroll = rememberScrollState()

    var editing by remember { mutableStateOf<Triple<Long, Int, String>?>(null) }

    Column(Modifier.fillMaxSize()) {
        WeeklyHeader(weeks, scroll)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(model.rows.filter { it.row.included }, key = { it.row.id }) { row ->
                WeeklyRow(
                    row = row,
                    entries = model.entriesByLiftTaskId[row.row.id].orEmpty(),
                    weeks = weeks,
                    scroll = scroll,
                    currentWeek = model.currentWeek,
                    onEditCell = { w, current -> editing = Triple(row.row.id, w, current) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }

    val ed = editing
    if (ed != null) {
        var text by remember(ed) { mutableStateOf(ed.third) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Week ${ed.second} hours") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text("Hours") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setWeekEntry(ed.first, ed.second, text)
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WeeklyHeader(weeks: List<Int>, scroll: androidx.compose.foundation.ScrollState) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(TASK_COL_WIDTH.dp).padding(horizontal = 16.dp)) {
            Text(
                "TASK",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            Modifier
                .horizontalScroll(scroll)
                .padding(end = 16.dp)
        ) {
            weeks.forEach { w ->
                Box(
                    Modifier.width(CELL_WIDTH.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "W$w",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                Modifier.width(TOTAL_WIDTH.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "TOTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun WeeklyRow(
    row: LiftTaskRow,
    entries: List<WeeklyEntry>,
    weeks: List<Int>,
    scroll: androidx.compose.foundation.ScrollState,
    currentWeek: Int,
    onEditCell: (week: Int, currentText: String) -> Unit
) {
    val byWeek = entries.associateBy { it.weekNumber }
    val total = entries.sumOf { it.hours }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(TASK_COL_WIDTH.dp).padding(horizontal = 16.dp)) {
            Text(row.row.taskName, style = MaterialTheme.typography.bodyLarge)
        }
        Row(Modifier.horizontalScroll(scroll)) {
            weeks.forEach { w ->
                val hours = byWeek[w]?.hours
                WeeklyCell(
                    hours = hours,
                    isCurrent = w == currentWeek,
                    onTap = { onEditCell(w, hours?.let(::formatHours) ?: "") }
                )
            }
            Box(
                Modifier.width(TOTAL_WIDTH.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatHours(total),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun WeeklyCell(hours: Double?, isCurrent: Boolean, onTap: () -> Unit) {
    val bg = when {
        isCurrent -> Palette.Steel700
        hours != null -> MaterialTheme.colorScheme.surface
        else -> Color.Transparent
    }
    val fg = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .width(CELL_WIDTH.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
            .background(bg, RoundedCornerShape(6.dp))
            .clickable(onClick = onTap)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = hours?.let(::formatHours) ?: "—",
            style = MaterialTheme.typography.bodyLarge,
            color = fg,
            textAlign = TextAlign.Center
        )
    }
}

// Dp constants — tablet sized.
private const val TASK_COL_WIDTH = 280
private const val CELL_WIDTH = 72
private const val TOTAL_WIDTH = 96
