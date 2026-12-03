@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.muzafferus.alwayshear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.muzafferus.alwayshear.ui.AlwaysHearTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Prefs.enabled(this)) KeepAliveService.start(this)
        setContent { AlwaysHearTheme { HomeScreen() } }
    }
}

@Composable
private fun HomeScreen() {
    val ctx = LocalContext.current

    // Re-read permissions and the recent list every time the screen comes back.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val perms = remember(tick) { Permission.entries.map { it to it.granted(ctx) } }
    val missing = perms.count { !it.second }
    val recent = remember(tick) { RecentLog.read(ctx) }

    var enabled by remember { mutableStateOf(Prefs.enabled(ctx)) }
    var names by remember { mutableStateOf(Prefs.names(ctx)) }
    var numbers by remember { mutableStateOf(Prefs.numbers(ctx)) }

    val requester = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        tick++
        // Denied for good: the system dialog no longer shows, so open App info instead.
        if (result.values.any { !it }) ctx.startActivity(Permission.appInfo(ctx))
    }

    val setEnabled = { on: Boolean ->
        enabled = on
        Prefs.setEnabled(ctx, on)
        if (on) KeepAliveService.start(ctx) else KeepAliveService.stop(ctx)
    }
    val setNames = { v: List<String> -> names = v; Prefs.setNames(ctx, v) }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { StatusCard(enabled, missing, setEnabled) }

            item {
                EntriesSection(
                    icon = Icons.Filled.Person,
                    title = stringResource(R.string.names_title),
                    desc = stringResource(R.string.names_desc),
                    hint = stringResource(R.string.names_hint),
                    entries = names,
                    keyboardType = KeyboardType.Text,
                    onChange = setNames,
                )
            }

            item {
                EntriesSection(
                    icon = Icons.Filled.Phone,
                    title = stringResource(R.string.numbers_title),
                    desc = stringResource(R.string.numbers_desc),
                    hint = stringResource(R.string.numbers_hint),
                    entries = numbers,
                    keyboardType = KeyboardType.Phone,
                    onChange = { v -> numbers = v; Prefs.setNumbers(ctx, v) },
                )
            }

            item {
                PermissionsSection(perms) { p ->
                    val runtime = p.runtime()
                    if (runtime != null) requester.launch(runtime) else p.openSettings(ctx)
                }
            }

            item { TestSection() }

            item {
                RecentSection(
                    entries = recent,
                    names = names,
                    onAdd = { title -> if (names.none { it.equals(title, true) }) setNames(names + title) },
                    onClear = { RecentLog.clear(ctx); tick++ },
                )
            }
        }
    }
}

@Composable
private fun StatusCard(enabled: Boolean, missing: Int, onToggle: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val (container, content) = when {
        !enabled -> cs.surfaceContainerHighest to cs.onSurface
        missing > 0 -> cs.errorContainer to cs.onErrorContainer
        else -> cs.primaryContainer to cs.onPrimaryContainer
    }
    val title = when {
        !enabled -> stringResource(R.string.status_off_title)
        missing > 0 -> stringResource(R.string.status_setup_title)
        else -> stringResource(R.string.status_on_title)
    }
    val body = when {
        !enabled -> stringResource(R.string.status_off_body)
        missing > 0 -> pluralStringResource(R.plurals.status_missing, missing, missing)
        else -> stringResource(R.string.status_on_body)
    }

    Card(
        onClick = { onToggle(!enabled) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = content.copy(alpha = 0.12f), contentColor = content, modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (enabled && missing > 0) Icons.Filled.Warning else Icons.Filled.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun Section(
    icon: ImageVector,
    title: String,
    desc: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                action?.invoke()
            }
            if (desc != null) {
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun EntriesSection(
    icon: ImageVector,
    title: String,
    desc: String,
    hint: String,
    entries: List<String>,
    keyboardType: KeyboardType,
    onChange: (List<String>) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val add = {
        val v = input.trim()
        if (v.isNotEmpty() && entries.none { it.equals(v, ignoreCase = true) }) onChange(entries + v)
        input = ""
    }

    Section(icon, title, desc) {
        if (entries.isEmpty()) {
            Text(
                stringResource(R.string.empty_entries),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { e ->
                    InputChip(
                        selected = false,
                        onClick = { onChange(entries - e) },
                        label = { Text(e) },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.remove),
                                modifier = Modifier.size(InputChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text(hint) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            trailingIcon = {
                IconButton(onClick = add, enabled = input.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionsSection(perms: List<Pair<Permission, Boolean>>, onGrant: (Permission) -> Unit) {
    val ctx = LocalContext.current
    val allOk = perms.all { it.second }
    Section(
        icon = Icons.Filled.Lock,
        title = stringResource(R.string.perm_title),
        desc = if (allOk) stringResource(R.string.perm_all_ok) else null,
    ) {
        Column {
            perms.forEach { (p, ok) ->
                ListItem(
                    headlineContent = { Text(stringResource(p.title)) },
                    supportingContent = { Text(stringResource(p.desc)) },
                    leadingContent = {
                        Icon(
                            if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    },
                    trailingContent = if (ok) null else @Composable {
                        FilledTonalButton(onClick = { onGrant(p) }) { Text(stringResource(R.string.grant)) }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = if (ok) Modifier else Modifier.clickable { onGrant(p) },
                )
            }
        }

        val listenerOk = perms.firstOrNull { it.first == Permission.LISTENER }?.second ?: true
        if (!listenerOk) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.restricted_title), style = MaterialTheme.typography.titleSmall)
                    }
                    Text(stringResource(R.string.restricted_body), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { ctx.startActivity(Permission.appInfo(ctx)) }) {
                        Text(stringResource(R.string.open_app_info))
                    }
                }
            }
        }
    }
}

@Composable
private fun TestSection() {
    val ctx = LocalContext.current
    Section(Icons.Filled.PlayArrow, stringResource(R.string.test_title), stringResource(R.string.test_desc)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { LoudAlert.start(ctx, "test", call = false) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.test_play))
            }
            OutlinedButton(onClick = { LoudAlert.stop() }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.test_stop))
            }
        }
    }
}

@Composable
private fun RecentSection(
    entries: List<RecentLog.Entry>,
    names: List<String>,
    onAdd: (String) -> Unit,
    onClear: () -> Unit,
) {
    Section(
        icon = Icons.Filled.List,
        title = stringResource(R.string.recent_title),
        desc = stringResource(R.string.recent_desc),
        action = if (entries.isEmpty()) null else @Composable {
            TextButton(onClick = onClear) { Text(stringResource(R.string.clear)) }
        },
    ) {
        if (entries.isEmpty()) {
            Text(
                stringResource(R.string.recent_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        } else {
            Column {
                entries.forEach { e ->
                    val known = names.any { e.title.contains(it.removePrefix("@"), ignoreCase = true) }
                    ListItem(
                        headlineContent = { Text(e.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text("${e.app} · ${e.time}") },
                        trailingContent = {
                            if (known) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            } else {
                                IconButton(onClick = { onAdd(e.title) }) {
                                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}
