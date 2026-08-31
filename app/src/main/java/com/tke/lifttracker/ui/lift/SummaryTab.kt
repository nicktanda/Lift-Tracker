package com.tke.lifttracker.ui.lift

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tke.lifttracker.R
import com.tke.lifttracker.domain.model.LiftScreenModel
import com.tke.lifttracker.ui.components.formatHours
import com.tke.lifttracker.ui.components.formatSignedHours
import com.tke.lifttracker.ui.theme.Palette

/**
 * Large, readable tiles. Each one shows a single number — no small secondary
 * text blocks — so a user glancing at the tablet from 1-2m away gets the
 * headline status immediately.
 */
@Composable
fun SummaryTab(model: LiftScreenModel) {
    val remaining = model.totals.remaining
    val overrun = remaining < 0.0
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { SummaryTile(stringResource(R.string.summary_baseline), "${formatHours(model.totals.includedBaseline)} h") }
        item { SummaryTile(stringResource(R.string.summary_actual), "${formatHours(model.totals.actual)} h") }
        item {
            SummaryTile(
                label = stringResource(R.string.summary_remaining),
                value = "${formatSignedHours(remaining)} h",
                valueColor = if (overrun) Palette.TkeRed else MaterialTheme.colorScheme.onSurface
            )
        }
        item {
            SummaryTile(
                label = stringResource(R.string.summary_duration),
                value = "${formatHours(model.percentElapsed)} %",
                trailing = {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (model.percentElapsed / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = Palette.Steel700
                    )
                }
            )
        }
    }
}

@Composable
private fun SummaryTile(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.displayMedium,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            )
            trailing?.invoke()
        }
    }
}
