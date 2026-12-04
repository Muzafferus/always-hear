@file:OptIn(ExperimentalLayoutApi::class)

package io.github.muzafferus.alwayshear.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muzafferus.alwayshear.AppData
import io.github.muzafferus.alwayshear.Permission
import io.github.muzafferus.alwayshear.Person
import io.github.muzafferus.alwayshear.R
import io.github.muzafferus.alwayshear.Store
import java.text.DateFormat
import java.util.Date

@Composable
fun PeopleScreen(
    data: AppData,
    padding: PaddingValues,
    onGrant: (Permission) -> Unit,
    onOpen: (String) -> Unit,
    onPickContact: () -> Unit,
    onEmptyCard: () -> Unit,
) {
    val ctx = LocalContext.current
    var hintDone by remember { mutableStateOf(uiFlag(ctx, "migrated_hint_done")) }
    val showMigrated = !hintDone && data.people.any { it.name.isBlank() && (it.aliases.size + it.numbers.size) > 1 }

    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { StatusHero(data) }

        if (data.missing > 0) {
            item {
                SectionCard(Icons.Rounded.Lock, stringResource(R.string.perm_title)) {
                    PermissionList(
                        perms = data.perms.filter { !it.second },
                        onGrant = onGrant,
                        onAppInfo = { ctx.startActivity(Permission.appInfo(ctx)) },
                    )
                }
            }
        }

        if (showMigrated) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.migrated_title), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(stringResource(R.string.migrated_body), style = MaterialTheme.typography.bodyMedium)
                        TextButton(
                            onClick = { setUiFlag(ctx, "migrated_hint_done"); hintDone = true },
                            modifier = Modifier.align(Alignment.End),
                        ) { Text(stringResource(R.string.got_it)) }
                    }
                }
            }
        }

        if (data.people.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.PeopleOutline,
                    title = stringResource(R.string.people_empty_title),
                    body = stringResource(R.string.people_empty_body),
                ) {
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onPickContact) {
                        Icon(Icons.Rounded.Contacts, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_from_contacts))
                    }
                    OutlinedButton(onClick = onEmptyCard) {
                        Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_empty_card))
                    }
                }
            }
        } else {
            item {
                Text(
                    stringResource(R.string.people_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp, top = 12.dp),
                )
            }
            items(data.people, key = { it.id }) { p ->
                PersonRow(p, onClick = { onOpen(p.id) }, onToggle = { Store.upsert(ctx, p.copy(enabled = it)) })
            }
            item { Spacer(Modifier.height(72.dp)) } // room for the FAB
        }
    }
}

@Composable
private fun StatusHero(data: AppData) {
    val ctx = LocalContext.current
    val s = data.settings
    val now = System.currentTimeMillis()
    val paused = s.enabled && s.pausedUntil > now
    val cs = MaterialTheme.colorScheme

    val state = when {
        !s.enabled -> 0
        data.missing > 0 -> 1
        paused -> 2
        else -> 3
    }
    val container by animateColorAsState(
        when (state) {
            0 -> cs.surfaceContainerHighest
            1 -> cs.errorContainer
            2 -> cs.secondaryContainer
            else -> cs.primaryContainer
        },
        label = "hero",
    )
    val content = when (state) {
        0 -> cs.onSurface
        1 -> cs.onErrorContainer
        2 -> cs.onSecondaryContainer
        else -> cs.onPrimaryContainer
    }
    val until = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.pausedUntil))
    val title = when (state) {
        0 -> stringResource(R.string.status_off_title)
        1 -> stringResource(R.string.status_setup_title)
        2 -> stringResource(R.string.status_paused_title, until)
        else -> stringResource(R.string.status_on_title)
    }
    val body = when (state) {
        0 -> stringResource(R.string.status_off_body)
        1 -> pluralStringResource(R.plurals.status_missing, data.missing, data.missing)
        2 -> stringResource(R.string.status_paused_body)
        else -> stringResource(R.string.status_on_body)
    }
    val icon = when (state) {
        0 -> Icons.Rounded.NotificationsOff
        1 -> Icons.Rounded.Warning
        2 -> Icons.Rounded.NotificationsPaused
        else -> Icons.Rounded.NotificationsActive
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = content.copy(alpha = 0.12f), contentColor = content, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(28.dp)) }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(body, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = s.enabled, onCheckedChange = { Store.setEnabled(ctx, it) })
            }
            if (state == 3) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        stringResource(R.string.pause_for),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp),
                    )
                    val chipColors = AssistChipDefaults.assistChipColors(labelColor = content, leadingIconContentColor = content)
                    AssistChip(
                        onClick = { Store.pauseUntil(ctx, System.currentTimeMillis() + 60 * 60_000L) },
                        label = { Text(stringResource(R.string.pause_1h)) },
                        colors = chipColors,
                    )
                    AssistChip(
                        onClick = { Store.pauseUntil(ctx, System.currentTimeMillis() + 3 * 60 * 60_000L) },
                        label = { Text(stringResource(R.string.pause_3h)) },
                        colors = chipColors,
                    )
                    AssistChip(
                        onClick = { Store.pauseUntil(ctx, Store.nextMorning()) },
                        label = { Text(stringResource(R.string.pause_morning)) },
                        colors = chipColors,
                    )
                }
            }
            if (state == 2) {
                FilledTonalButton(onClick = { Store.resume(ctx) }) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.resume))
                }
            }
        }
    }
}

@Composable
private fun PersonRow(p: Person, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p, 52.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    p.label(),
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = if (p.name.isBlank()) FontStyle.Italic else FontStyle.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary(p),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = p.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun summary(p: Person): String {
    if (!p.enabled) return stringResource(R.string.person_off)
    val parts = buildList {
        if (p.aliases.isNotEmpty()) add(pluralStringResource(R.plurals.count_names, p.aliases.size, p.aliases.size))
        if (p.numbers.isNotEmpty()) add(pluralStringResource(R.plurals.count_numbers, p.numbers.size, p.numbers.size))
    }
    return if (parts.isEmpty()) stringResource(R.string.person_nothing) else parts.joinToString(" · ")
}

internal fun uiFlag(c: Context, key: String) = c.getSharedPreferences("ui", Context.MODE_PRIVATE).getBoolean(key, false)
internal fun setUiFlag(c: Context, key: String) =
    c.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putBoolean(key, true).apply()
