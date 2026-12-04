@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package io.github.muzafferus.alwayshear.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muzafferus.alwayshear.Contacts
import io.github.muzafferus.alwayshear.Permission
import io.github.muzafferus.alwayshear.Person
import io.github.muzafferus.alwayshear.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

/** Display name of a card, "Unnamed" when blank. */
@Composable
fun Person.label(): String = name.ifBlank { stringResource(R.string.unnamed) }

/** Round avatar: contact photo when there is one, otherwise the initial on a tonal colour. */
@Composable
fun Avatar(person: Person?, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val photo: ImageBitmap? by produceState<ImageBitmap?>(null, person?.photoUri) {
        value = person?.photoUri?.let { withContext(Dispatchers.IO) { Contacts.loadPhoto(ctx, it) } }
    }
    val cs = MaterialTheme.colorScheme
    val palette = listOf(
        cs.primaryContainer to cs.onPrimaryContainer,
        cs.secondaryContainer to cs.onSecondaryContainer,
        cs.tertiaryContainer to cs.onTertiaryContainer,
    )
    val (bg, fg) = palette[((person?.id?.hashCode() ?: 0).absoluteValue) % palette.size]
    Surface(shape = CircleShape, color = bg, contentColor = fg, modifier = modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            val p = photo
            when {
                p != null -> Image(p, null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(CircleShape))
                person == null -> Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(size * 0.45f))
                person.name.isBlank() -> Text("?", fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Medium)
                else -> Text(
                    person.name.trim().take(1).uppercase(),
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/** A rounded card with an icon + title header. */
@Composable
fun SectionCard(
    icon: ImageVector?,
    title: String,
    modifier: Modifier = Modifier,
    desc: String? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                action()
            }
            if (desc != null) {
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

/** Title + description + switch, the whole row toggles. */
@Composable
fun SwitchRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit, icon: ImageVector? = null) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = desc?.let { { Text(it) } },
        leadingContent = icon?.let { { Icon(it, null) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

/** Where an entry can be moved: other cards plus "new card". */
data class MoveTarget(val id: String?, val label: String)

/**
 * Chips for names or numbers with an add field. Tapping a chip opens a menu to move it
 * to another card or remove it.
 */
@Composable
fun EntriesEditor(
    entries: List<String>,
    hint: String,
    keyboardType: KeyboardType,
    moveTargets: List<MoveTarget>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (String, MoveTarget) -> Unit = { _, _ -> },
) {
    var input by rememberSaveable { mutableStateOf("") }
    val add = {
        val v = input.trim()
        if (v.isNotEmpty() && entries.none { it.equals(v, ignoreCase = true) }) onAdd(v)
        input = ""
    }

    if (entries.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { e ->
                var menu by remember { mutableStateOf(false) }
                Box {
                    InputChip(
                        selected = false,
                        onClick = { menu = true },
                        label = { Text(e, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(InputChipDefaults.IconSize))
                        },
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (moveTargets.isNotEmpty()) {
                            Text(
                                stringResource(R.string.move_to),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                            moveTargets.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.label) },
                                    leadingIcon = { Icon(if (t.id == null) Icons.Rounded.Add else Icons.Rounded.SwapHoriz, null) },
                                    onClick = { menu = false; onMove(e, t) },
                                )
                            }
                            HorizontalDivider()
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove)) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = { menu = false; onRemove(e) },
                        )
                    }
                }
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
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Permission rows plus the "restricted settings" hint. */
@Composable
fun PermissionList(perms: List<Pair<Permission, Boolean>>, onGrant: (Permission) -> Unit, onAppInfo: () -> Unit) {
    Column {
        perms.forEach { (p, ok) ->
            ListItem(
                headlineContent = { Text(stringResource(p.title)) },
                supportingContent = { Text(stringResource(p.desc)) },
                leadingContent = {
                    Icon(
                        if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                },
                trailingContent = {
                    if (!ok) FilledTonalButton(onClick = { onGrant(p) }) { Text(stringResource(R.string.grant)) }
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
                    Icon(Icons.Rounded.Info, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.restricted_title), style = MaterialTheme.typography.titleSmall)
                }
                Text(stringResource(R.string.restricted_body), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onAppInfo) { Text(stringResource(R.string.open_app_info)) }
            }
        }
    }
}

/** Big icon + title + body, for empty lists. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit = {}) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(40.dp)) }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        content()
    }
}
