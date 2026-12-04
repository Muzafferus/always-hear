@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.muzafferus.alwayshear.ui

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muzafferus.alwayshear.AppData
import io.github.muzafferus.alwayshear.AppGroup
import io.github.muzafferus.alwayshear.Person
import io.github.muzafferus.alwayshear.R
import io.github.muzafferus.alwayshear.RecentLog
import io.github.muzafferus.alwayshear.RecentLog.Reason
import io.github.muzafferus.alwayshear.Store
import io.github.muzafferus.alwayshear.Toaster

@Composable
fun ActivityScreen(data: AppData, padding: PaddingValues, toaster: Toaster, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    var adding by remember { mutableStateOf<RecentLog.Entry?>(null) }

    LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                stringResource(R.string.activity_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        if (data.recent.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.activity_empty_title),
                    body = stringResource(R.string.activity_empty_body),
                )
            }
        } else {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    data.recent.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        EntryRow(e, data.people, onAdd = { adding = e })
                    }
                }
            }
        }
    }

    adding?.let { e ->
        AddToCardSheet(
            entry = e,
            people = data.people,
            onDismiss = { adding = null },
            onPick = { target ->
                adding = null
                val id = addEntry(ctx, e, target)
                val label = Store.person(ctx, id)?.name?.ifBlank { null } ?: ctx.getString(R.string.unnamed)
                toaster.show(ctx.getString(R.string.added_to, label), ctx.getString(R.string.open)) { onOpen(id) }
            },
        )
    }
}

@Composable
private fun EntryRow(e: RecentLog.Entry, people: List<Person>, onAdd: () -> Unit) {
    val rang = e.reason != Reason.NONE
    val known = remember(e, people) { isKnown(e, people) }
    val personName = people.firstOrNull { it.id == e.detail }?.label()
    val reason = when (e.reason) {
        Reason.PERSON -> stringResource(R.string.reason_person, personName ?: e.title)
        Reason.REMINDER -> stringResource(R.string.reason_reminder, personName ?: e.title)
        Reason.REPEAT -> stringResource(R.string.reason_repeat)
        Reason.KEYWORD -> stringResource(R.string.reason_keyword, e.detail)
        Reason.NONE -> null
    }
    val app = e.app?.let { stringResource(it.label) } ?: ""
    val time = if (e.time > 0) {
        DateUtils.formatDateTime(
            LocalContext.current, e.time,
            if (DateUtils.isToday(e.time)) DateUtils.FORMAT_SHOW_TIME
            else DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
        )
    } else e.legacyTime

    val cs = MaterialTheme.colorScheme
    ListItem(
        overlineContent = reason?.let { { Text(it, color = cs.primary) } },
        headlineContent = { Text(e.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(listOf(app, time).filter { it.isNotBlank() }.joinToString(" · ")) },
        leadingContent = {
            Surface(
                shape = CircleShape,
                color = if (rang) cs.primaryContainer else cs.surfaceContainerHighest,
                contentColor = if (rang) cs.onPrimaryContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        when {
                            rang -> Icons.Rounded.NotificationsActive
                            e.app == AppGroup.PHONE -> Icons.Rounded.Phone
                            else -> Icons.AutoMirrored.Rounded.Chat
                        },
                        null,
                        Modifier.size(20.dp),
                    )
                }
            }
        },
        trailingContent = {
            if (known) {
                Icon(Icons.Rounded.CheckCircle, stringResource(R.string.known_entry), tint = cs.primary)
            } else {
                IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, stringResource(R.string.add)) }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun AddToCardSheet(
    entry: RecentLog.Entry,
    people: List<Person>,
    onDismiss: () -> Unit,
    onPick: (Person?) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Text(
            stringResource(R.string.add_to_card_title, entry.title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        people.forEach { p ->
            ListItem(
                headlineContent = { Text(p.label()) },
                leadingContent = { Avatar(p, 40.dp) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp)).clickable { onPick(p) },
            )
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.move_new_card)) },
            leadingContent = { Avatar(null, 40.dp) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp)).clickable { onPick(null) },
        )
        Spacer(Modifier.height(24.dp))
    }
}

private fun isKnown(e: RecentLog.Entry, people: List<Person>): Boolean {
    val d = Store.digits(e.title)
    return people.any { p ->
        p.matchKeys().any { e.title.contains(it, ignoreCase = true) } ||
            (d.length >= 7 && p.numbers.any { Store.digits(it) == d })
    }
}

/** Adds the entry's name (or number) to [target], or to a new card. Returns the card id. */
private fun addEntry(ctx: android.content.Context, e: RecentLog.Entry, target: Person?): String {
    if (target == null) {
        val p = if (e.isNumber) Person(numbers = listOf(e.title)) else Person(name = e.title, aliases = listOf(e.title))
        Store.upsert(ctx, p)
        return p.id
    }
    val fresh = Store.person(ctx, target.id) ?: target
    Store.upsert(
        ctx,
        if (e.isNumber) fresh.copy(numbers = (fresh.numbers + e.title).distinct())
        else fresh.copy(aliases = (fresh.aliases + e.title).distinct()),
    )
    return fresh.id
}
