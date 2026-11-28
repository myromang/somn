package dev.vic41148.somn.feature.settings.ui

import androidx.compose.ui.res.stringResource
import dev.vic41148.somn.feature.settings.R
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.vic41148.somn.feature.settings.SettingsViewModel

/**
 * Sub-screen behind Settings -> "Data Export & Backup". The export/backup/import group hit 10+
 * rows, so it moved out of the Settings list (which is now sections under light label headers)
 * and onto its own pushed screen with a back arrow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataExportBackupScreen(
    onBack: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val exportStatus by viewModel.exportStatus.collectAsState()
    val importStatus by viewModel.importStatus.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(exportStatus) {
        exportStatus?.let { snackbarHostState.showSnackbar(it) }
    }
    // Recovery key and passphrase fields live here: no screenshots or switcher thumbnail.
    dev.vic41148.somn.core.ui.components.SecureScreen()
    LaunchedEffect(importStatus) {
        importStatus?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_data_export_backup)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            SettingSection(title = stringResource(R.string.settings_backup_section)) {
                val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) {
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        // A document provider may refuse to persist the grant (some cloud providers
                        // only offer transient access). Failing here must not crash the screen or
                        // silently swallow the choice - surface an error so the user knows the
                        // picked directory will not survive a restart.
                        try {
                            context.contentResolver.takePersistableUriPermission(uri, flags)
                        } catch (e: SecurityException) {
                            viewModel.updateBackupUriError(
                                "The chosen directory grants only temporary access. Pick a directory from a provider that supports persistent access"
                            )
                            return@rememberLauncherForActivityResult
                        }
                        viewModel.updateBackupUri(uri.toString())
                    }
                }

                Text(
                    text = stringResource(R.string.settings_backup_directory),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { launcher.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (settings.backupUri != null) stringResource(R.string.settings_change_directory) else stringResource(R.string.settings_select_backup_directory))
                }
                settings.backupDirectoryError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (settings.backupUri != null) {
                    Text(
                        text = stringResource(R.string.settings_auto_backup_runs_on_alarm_dismiss),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = { viewModel.performManualBackup() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_backup_now))
                    }
                }
            }

            SettingSection(title = stringResource(R.string.settings_recovery_key_section)) {
                Text(
                    text = if (settings.backupPassphraseSet) {
                        stringResource(R.string.settings_encrypted_backup)
                    } else {
                        stringResource(R.string.settings_local_backup_only)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.backupPassphraseSet) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                var confirmReplaceKey by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        // Replacing a key orphans every backup written under the old one, so make the
                        // destructive case an explicit second step.
                        if (settings.backupPassphraseSet) confirmReplaceKey = true
                        else viewModel.generateRecoveryKey()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Text(if (settings.backupPassphraseSet) stringResource(R.string.settings_replace_recovery_key_action) else stringResource(R.string.settings_generate_recovery_key))
                }

                if (confirmReplaceKey) {
                    AlertDialog(
                        onDismissRequest = { confirmReplaceKey = false },
                        title = { Text(stringResource(R.string.settings_replace_recovery_key)) },
                        text = {
                            Text(
                                stringResource(R.string.settings_replace_key_warning)
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmReplaceKey = false
                                viewModel.generateRecoveryKey()
                            }) { Text(stringResource(R.string.settings_replace)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmReplaceKey = false }) { Text(stringResource(R.string.settings_cancel)) }
                        }
                    )
                }

                val newRecoveryKey by viewModel.newRecoveryKey.collectAsState()
                newRecoveryKey?.let { key ->
                    AlertDialog(
                        onDismissRequest = { viewModel.dismissRecoveryKey() },
                        title = { Text(stringResource(R.string.settings_save_your_recovery_key)) },
                        text = {
                            Column {
                                Text(
                                    stringResource(R.string.settings_save_key_warning)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                SelectionContainer {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { viewModel.dismissRecoveryKey() }) {
                                Text(stringResource(R.string.settings_i_saved_it))
                            }
                        }
                    )
                }
            }

            SettingSection(title = stringResource(R.string.settings_restore_section)) {
                var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
                val restoreLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri -> if (uri != null) pendingRestoreUri = uri }

                Text(
                    text = stringResource(R.string.settings_restore_overwrites_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Button(
                    onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Text(stringResource(R.string.settings_restore_from_backup_file))
                }

                pendingRestoreUri?.let { uri ->
                    var passphrase by remember(uri) { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { pendingRestoreUri = null },
                        title = { Text(stringResource(R.string.settings_restore_database)) },
                        text = {
                            Column {
                                Text(
                                    stringResource(R.string.settings_restore_key_prompt)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = passphrase,
                                    onValueChange = { passphrase = it },
                                    label = { Text(stringResource(R.string.settings_recovery_key)) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.restoreDatabase(uri, passphrase.ifBlank { null })
                                pendingRestoreUri = null
                            }) { Text(stringResource(R.string.settings_restore)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingRestoreUri = null }) { Text(stringResource(R.string.settings_cancel)) }
                        }
                    )
                }

                val restartRequired by viewModel.restartRequired.collectAsState()
                if (restartRequired) {
                    Text(
                        text = stringResource(R.string.settings_restore_is_complete_close_somn_fully_reopen_somn_to_load_the_restored_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            SettingSection(title = stringResource(R.string.settings_export_import_section)) {
                val csvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv")
                ) { uri ->
                    if (uri != null) {
                        viewModel.exportCsvTo(context, uri)
                    }
                }
                Button(
                    onClick = { csvLauncher.launch("sleep_data_export.csv") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_export_all_data_csv))
                }

                Spacer(modifier = Modifier.height(8.dp))

                val zipLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/zip")
                ) { uri ->
                    if (uri != null) {
                        viewModel.exportAllDataZipTo(context, uri)
                    }
                }
                Button(
                    onClick = { zipLauncher.launch("somn_export.zip") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_export_all_data_json_csv_zip))
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.settings_import_from_sleep_as_android),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.settings_import_limitations),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                val importLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importSleepAsAndroidFile(context, uri)
                    }
                }
                Button(
                    onClick = { importLauncher.launch("text/*") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Text(stringResource(R.string.settings_select_sleep_export_csv))
                }
            }
        }
    }
}