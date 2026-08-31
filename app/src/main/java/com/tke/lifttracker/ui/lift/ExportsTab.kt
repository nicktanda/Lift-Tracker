package com.tke.lifttracker.ui.lift

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.tke.lifttracker.R
import java.io.File
import kotlinx.coroutines.launch

/**
 * Each export button produces a file and fires the OS share sheet. All files land
 * under the FileProvider's `exports/` directory so they're reachable via the share
 * sheet without needing storage permissions.
 */
@Composable
fun ExportsTab(vm: LiftViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    fun share(file: File, mime: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.export_share_via))
        context.startActivity(chooser)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ExportCard(
                title = stringResource(R.string.export_a3),
                subtitle = "Full A3 site summary — one lift per page",
                icon = Icons.Default.Description,
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val f = vm.exportA3()
                            share(f, "application/pdf")
                        } finally { busy = false }
                    }
                }
            )
        }
        item {
            ExportCard(
                title = stringResource(R.string.export_summary),
                subtitle = "Single-page summary PDF",
                icon = Icons.Default.Description,
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val f = vm.exportSummary()
                            share(f, "application/pdf")
                        } finally { busy = false }
                    }
                }
            )
        }
        item {
            ExportCard(
                title = stringResource(R.string.export_xlsx),
                subtitle = "Flat read-only Excel — values only, no formulas",
                icon = Icons.Default.TableChart,
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val f = vm.exportXlsx()
                            share(f, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        } finally { busy = false }
                    }
                }
            )
        }
    }
}

@Composable
private fun ExportCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onClick, enabled = enabled) {
                if (!enabled) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.export_share_via))
            }
        }
    }
}
