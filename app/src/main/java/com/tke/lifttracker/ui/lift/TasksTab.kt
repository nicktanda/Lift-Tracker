package com.tke.lifttracker.ui.lift

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tke.lifttracker.R
import com.tke.lifttracker.domain.model.LiftScreenModel
import com.tke.lifttracker.domain.model.LiftTaskRow
import com.tke.lifttracker.ui.components.formatHours
import com.tke.lifttracker.ui.components.formatSignedHours
import com.tke.lifttracker.ui.theme.Palette

/**
 * The data-dense primary tab. Rows are wide so touch targets stay comfortable —
 * no zoom-to-edit. Numeric cells are right-aligned; the "Remaining" column flips
 * to TkeRed when negative (Option-B permits negative values).
 */
@Composable
fun TasksTab(model: LiftScreenModel, vm: LiftViewModel) {
    Column(Modifier.fillMaxSize()) {
        TasksHeaderRow()
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(model.rows, key = { it.row.id }) { row ->
                TaskRow(
                    row = row,
                    onIncludeChanged = { vm.setIncluded(row.row.id, it) },
                    onOverrideChanged = { vm.setOverride(row.row.id, it) },
                    onCompletedChanged = { vm.setCompleted(row.row.id, it) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun TasksHeaderRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderLabel(stringResource(R.string.col_include), width = 72.dp)
        HeaderCell(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                stringResource(R.string.col_task).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
        HeaderLabel(stringResource(R.string.col_baseline), width = 110.dp, end = true)
        HeaderLabel(stringResource(R.string.col_override), width = 130.dp, end = true)
        HeaderLabel(stringResource(R.string.col_actual), width = 110.dp, end = true)
        HeaderLabel(stringResource(R.string.col_remaining), width = 130.dp, end = true)
        HeaderLabel(stringResource(R.string.col_done), width = 80.dp, end = true)
    }
}

@Composable
private fun HeaderLabel(text: String, width: Dp, end: Boolean = false) {
    Box(
        modifier = Modifier.width(width),
        contentAlignment = if (end) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HeaderCell(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) { content() }
}

@Composable
private fun TaskRow(
    row: LiftTaskRow,
    onIncludeChanged: (Boolean) -> Unit,
    onOverrideChanged: (String) -> Unit,
    onCompletedChanged: (Boolean) -> Unit
) {
    // Local edit buffer — we commit the edit when the field loses focus so each
    // keystroke doesn't hit the DB. Re-initializes if the underlying override
    // changes from outside (e.g., restore from backup).
    var overrideText by remember(row.row.overrideHours) {
        mutableStateOf(row.row.overrideHours?.let { formatHours(it) } ?: "")
    }

    val disabled = !row.row.included

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(72.dp), contentAlignment = Alignment.CenterStart) {
            Switch(checked = row.row.included, onCheckedChange = onIncludeChanged)
        }
        Text(
            text = row.row.taskName,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Box(Modifier.width(110.dp), contentAlignment = Alignment.CenterEnd) {
            Text(formatHours(row.row.baselineHours), style = MaterialTheme.typography.bodyLarge)
        }
        Box(Modifier.width(130.dp)) {
            OutlinedTextField(
                value = overrideText,
                onValueChange = { overrideText = it },
                singleLine = true,
                enabled = !disabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("—") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .onFocusChanged { state ->
                        if (!state.isFocused) onOverrideChanged(overrideText)
                    }
            )
        }
        Box(Modifier.width(110.dp), contentAlignment = Alignment.CenterEnd) {
            Text(formatHours(row.actualHours), style = MaterialTheme.typography.bodyLarge)
        }
        Box(Modifier.width(130.dp), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = formatSignedHours(row.remainingHours),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (row.isOverrun) Palette.TkeRed else MaterialTheme.colorScheme.onSurface
            )
        }
        Box(Modifier.width(80.dp), contentAlignment = Alignment.Center) {
            Checkbox(checked = row.row.completed, onCheckedChange = onCompletedChanged)
        }
    }
}
