package com.tke.lifttracker.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tke.lifttracker.R
import com.tke.lifttracker.di.ViewModelFactory
import com.tke.lifttracker.ui.components.BrandHeader
import com.tke.lifttracker.ui.theme.Palette
import androidx.core.content.FileProvider
import androidx.compose.ui.platform.LocalContext

@Composable
fun BackupScreen(
    onClose: () -> Unit,
    vm: BackupViewModel = viewModel(factory = ViewModelFactory())
) {
    val context = LocalContext.current
    val status by vm.status.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }

    // SAF save — user picks where the .ltbak lands.
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            vm.exportBackup(passphrase.toCharArray(), uri)
        } else {
            // User cancelled the picker but still wanted a local export.
            vm.exportBackup(passphrase.toCharArray(), null)
        }
        passphrase = ""
        confirm = ""
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            restoreUri = uri
            confirmRestore = uri
        }
    }

    Scaffold(
        topBar = {
            BrandHeader(
                title = stringResource(R.string.backup_title),
                onBack = onClose
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(scroll)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(R.string.backup_warning_update),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                stringResource(R.string.backup_export),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text(stringResource(R.string.backup_passphrase)) },
                visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = if (reveal) KeyboardType.Text else KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text(stringResource(R.string.backup_passphrase_confirm)) },
                visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = if (reveal) KeyboardType.Text else KeyboardType.Password),
                singleLine = true,
                isError = confirm.isNotEmpty() && confirm != passphrase,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { reveal = !reveal }) {
                Text(if (reveal) "Hide passphrase" else "Show passphrase")
            }
            Button(
                onClick = {
                    saveLauncher.launch("LiftTracker-${System.currentTimeMillis()}.ltbak")
                },
                enabled = passphrase == confirm,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pick location & save backup")
            }

            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.backup_import),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                onClick = { openLauncher.launch(arrayOf("*/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Steel700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Choose .ltbak file…")
            }

            Spacer(Modifier.height(16.dp))
            when (val s = status) {
                BackupViewModel.Status.Idle -> { /* nothing */ }
                BackupViewModel.Status.InProgress -> Text("Working…", style = MaterialTheme.typography.bodyLarge)
                is BackupViewModel.Status.Success -> Text(s.message, color = Palette.OkGreen, style = MaterialTheme.typography.bodyLarge)
                is BackupViewModel.Status.Failure -> Text(s.message, color = Palette.TkeRed, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    val confirmUri = confirmRestore
    if (confirmUri != null) {
        var restorePass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmRestore = null; restoreUri = null },
            title = { Text("Restore backup?") },
            text = {
                Column {
                    Text(stringResource(R.string.backup_restore_warning))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = restorePass,
                        onValueChange = { restorePass = it },
                        label = { Text(stringResource(R.string.backup_passphrase)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.restoreBackup(confirmUri, restorePass.toCharArray())
                    confirmRestore = null
                    restoreUri = null
                }) { Text(stringResource(R.string.confirm), color = Palette.TkeRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = null; restoreUri = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
