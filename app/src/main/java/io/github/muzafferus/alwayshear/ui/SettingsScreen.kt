@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.muzafferus.alwayshear.ui

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.muzafferus.alwayshear.AppData
import io.github.muzafferus.alwayshear.AppGroup
import io.github.muzafferus.alwayshear.LoudAlert
import io.github.muzafferus.alwayshear.Permission
import io.github.muzafferus.alwayshear.R
import io.github.muzafferus.alwayshear.StatusTile
import io.github.muzafferus.alwayshear.Store
import io.github.muzafferus.alwayshear.Toaster

private const val SOURCE_URL = "https://github.com/Muzafferus/always-hear"

@Composable
fun SettingsScreen(data: AppData, padding: PaddingValues, toaster: Toaster, onGrant: (Permission) -> Unit) {
    val ctx = LocalContext.current
    val s = data.settings
    val set = { f: (io.github.muzafferus.alwayshear.Settings) -> io.github.muzafferus.alwayshear.Settings -> Store.updateSettings(ctx, f) }

    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ------------------------------------------------------------ extra rules
        item {
            SectionCard(Icons.Rounded.Tune, stringResource(R.string.rules_title)) {
                Column {
                    SwitchRow(
                        title = stringResource(R.string.rule_repeat),
                        desc = stringResource(R.string.rule_repeat_desc),
                        checked = s.repeatCallers,
                        onChange = { on -> set { it.copy(repeatCallers = on) } },
                        icon = Icons.Rounded.Repeat,
                    )
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    SwitchRow(
                        title = stringResource(R.string.rule_keyword),
                        desc = stringResource(R.string.rule_keyword_desc),
                        checked = s.keywordsEnabled,
                        onChange = { on -> set { it.copy(keywordsEnabled = on) } },
                        icon = Icons.Rounded.PriorityHigh,
                    )
                    if (s.keywordsEnabled) {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            EntriesEditor(
                                entries = s.keywords,
                                hint = stringResource(R.string.rule_keyword_hint),
                                keyboardType = KeyboardType.Text,
                                moveTargets = emptyList(),
                                onAdd = { w -> set { it.copy(keywords = it.keywords + w) } },
                                onRemove = { w -> set { it.copy(keywords = it.keywords - w) } },
                            )
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    ReminderRow(s.reminderMinutes) { m -> set { it.copy(reminderMinutes = m) } }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    SwitchRow(
                        title = stringResource(R.string.rule_quiet),
                        desc = stringResource(R.string.rule_quiet_desc),
                        checked = s.quietEnabled,
                        onChange = { on -> set { it.copy(quietEnabled = on) } },
                        icon = Icons.Rounded.Bedtime,
                    )
                    if (s.quietEnabled) {
                        Row(
                            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TimeButton(stringResource(R.string.quiet_from), s.quietStart, Modifier.weight(1f)) { m ->
                                set { it.copy(quietStart = m) }
                            }
                            TimeButton(stringResource(R.string.quiet_to), s.quietEnd, Modifier.weight(1f)) { m ->
                                set { it.copy(quietEnd = m) }
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------ apps
        item {
            SectionCard(Icons.Rounded.Apps, stringResource(R.string.apps_title), desc = stringResource(R.string.apps_desc)) {
                Column {
                    AppGroup.entries.forEach { g ->
                        SwitchRow(
                            title = stringResource(g.label),
                            desc = null,
                            checked = g !in s.disabledApps,
                            onChange = { on ->
                                set { if (on) it.copy(disabledApps = it.disabledApps - g) else it.copy(disabledApps = it.disabledApps + g) }
                            },
                        )
                    }
                }
            }
        }

        // ------------------------------------------------------------ permissions
        item {
            SectionCard(
                Icons.Rounded.Lock,
                stringResource(R.string.perm_title),
                desc = if (data.missing == 0) stringResource(R.string.perm_all_ok) else null,
            ) {
                PermissionList(data.perms, onGrant) { ctx.startActivity(Permission.appInfo(ctx)) }
            }
        }

        // ------------------------------------------------------------ quick settings tile
        item {
            SectionCard(Icons.Rounded.ToggleOn, stringResource(R.string.tile_title), desc = stringResource(R.string.tile_desc)) {
                if (Build.VERSION.SDK_INT >= 33) {
                    FilledTonalButton(onClick = {
                        ctx.getSystemService(StatusBarManager::class.java).requestAddTileService(
                            ComponentName(ctx, StatusTile::class.java),
                            ctx.getString(R.string.app_name),
                            AndroidIcon.createWithResource(ctx, R.drawable.ic_stat_bell),
                            ctx.mainExecutor,
                        ) { }
                    }) { Text(stringResource(R.string.tile_add)) }
                } else {
                    Text(stringResource(R.string.tile_manual), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // ------------------------------------------------------------ test
        item {
            SectionCard(Icons.Rounded.PlayArrow, stringResource(R.string.test_title), desc = stringResource(R.string.test_desc)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { LoudAlert.start(ctx, "test", call = false, why = "TEST") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.test_play))
                    }
                    OutlinedButton(onClick = { LoudAlert.stop() }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.test_stop))
                    }
                }
            }
        }

        // ------------------------------------------------------------ backup
        item { BackupSection(toaster) }

        // ------------------------------------------------------------ about
        item {
            val version = remember {
                runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
            }
            SectionCard(Icons.Rounded.Info, stringResource(R.string.about_title)) {
                Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.about_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }) {
                    Icon(Icons.Rounded.Code, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_source))
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(minutes: Int, onChange: (Int) -> Unit) {
    val options = listOf(0, 5, 10, 15)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Snooze, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.rule_reminder), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.rule_reminder_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = minutes == m,
                    onClick = { onChange(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                ) {
                    Text(if (m == 0) stringResource(R.string.reminder_off) else stringResource(R.string.reminder_min, m))
                }
            }
        }
    }
}

@Composable
private fun TimeButton(label: String, minutes: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text("%02d:%02d".format(minutes / 60, minutes % 60), style = MaterialTheme.typography.titleMedium)
        }
    }
    if (open) {
        val state = rememberTimePickerState(minutes / 60, minutes % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = { open = false; onPick(state.hour * 60 + state.minute) }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun BackupSection(toaster: Toaster) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Store.exportJson(ctx).toByteArray()) }
            }.onSuccess { toaster.show(ctx.getString(R.string.export_ok)) }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pending = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
        }
    }

    SectionCard(Icons.Rounded.Save, stringResource(R.string.backup_title), desc = stringResource(R.string.backup_desc)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = { export.launch("always-hear-backup.json") }) {
                Icon(Icons.Rounded.Upload, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.backup_export))
            }
            OutlinedButton(onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.backup_import))
            }
        }
    }

    pending?.let { text ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(stringResource(R.string.import_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    val n = Store.importJson(ctx, text)
                    toaster.show(
                        if (n < 0) ctx.getString(R.string.import_bad)
                        else ctx.resources.getQuantityString(R.plurals.import_ok, n, n),
                    )
                }) { Text(stringResource(R.string.import_replace)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
