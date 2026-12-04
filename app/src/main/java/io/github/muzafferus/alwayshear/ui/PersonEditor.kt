@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.muzafferus.alwayshear.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muzafferus.alwayshear.LoudAlert
import io.github.muzafferus.alwayshear.Person
import io.github.muzafferus.alwayshear.R
import io.github.muzafferus.alwayshear.Store
import io.github.muzafferus.alwayshear.Toaster
import io.github.muzafferus.alwayshear.rememberContactPicker
import kotlin.math.roundToInt

@Composable
fun PersonEditor(
    person: Person,
    all: List<Person>,
    snackbar: SnackbarHostState,
    toaster: Toaster,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val id = person.id
    /** Always edit the freshest copy, so quick edits never overwrite each other. */
    val update = { f: (Person) -> Person -> Store.person(ctx, id)?.let { Store.upsert(ctx, f(it)) }; Unit }

    var name by rememberSaveable(id) { mutableStateOf(person.name) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val unnamed = stringResource(R.string.unnamed)
    val newCard = stringResource(R.string.move_new_card)

    val targets = all.filter { it.id != id }.map { MoveTarget(it.id, it.name.ifBlank { unnamed }) } + MoveTarget(null, newCard)
    val movedMsg = { label: String -> ctx.getString(R.string.moved_to, label) }
    val openLabel = stringResource(R.string.open)
    val move = { value: String, isNumber: Boolean, t: MoveTarget ->
        val newId = Store.moveEntry(ctx, id, value, isNumber, t.id)
        val label = if (t.id != null) t.label else if (isNumber) unnamed else value
        toaster.show(movedMsg(label), openLabel) { onOpen(newId) }
    }

    val pickContact = rememberContactPicker(toaster) { picked ->
        if (name.isBlank() && picked.name.isNotBlank()) name = picked.name
        update { p ->
            p.copy(
                name = p.name.ifBlank { picked.name },
                aliases = (p.aliases + listOfNotNull(picked.name.ifBlank { null })).distinct(),
                numbers = (p.numbers + picked.numbers).distinctBy { Store.digits(it).ifBlank { it } },
                photoUri = p.photoUri ?: picked.photoUri,
            )
        }
    }

    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(name.ifBlank { unnamed }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_person)) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = { menu = false; confirmDelete = true },
                        )
                    }
                },
                scrollBehavior = scroll,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: avatar, name, on/off
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(person.copy(name = name), 96.dp)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { v -> name = v; update { it.copy(name = v.trim()) } },
                        label = { Text(stringResource(R.string.editor_name)) },
                        placeholder = { Text(stringResource(R.string.editor_name_hint)) },
                        supportingText = { Text(stringResource(R.string.editor_name_help)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    SwitchRow(
                        title = stringResource(R.string.editor_enabled),
                        desc = null,
                        checked = person.enabled,
                        onChange = { on -> update { it.copy(enabled = on) } },
                    )
                }
            }

            // Names as notifications show them
            item {
                SectionCard(
                    Icons.AutoMirrored.Rounded.Chat,
                    stringResource(R.string.editor_aliases),
                    desc = stringResource(R.string.editor_aliases_help),
                ) {
                    EntriesEditor(
                        entries = person.aliases,
                        hint = stringResource(R.string.editor_aliases_hint),
                        keyboardType = KeyboardType.Text,
                        moveTargets = targets,
                        onAdd = { v -> update { it.copy(aliases = it.aliases + v) } },
                        onRemove = { v -> update { it.copy(aliases = it.aliases - v) } },
                        onMove = { v, t -> move(v, false, t) },
                    )
                }
            }

            // Phone numbers
            item {
                SectionCard(
                    Icons.Rounded.Phone,
                    stringResource(R.string.editor_numbers),
                    desc = stringResource(R.string.editor_numbers_help),
                ) {
                    EntriesEditor(
                        entries = person.numbers,
                        hint = stringResource(R.string.editor_numbers_hint),
                        keyboardType = KeyboardType.Phone,
                        moveTargets = targets,
                        onAdd = { v -> update { it.copy(numbers = it.numbers + v) } },
                        onRemove = { v -> update { it.copy(numbers = it.numbers - v) } },
                        onMove = { v, t -> move(v, true, t) },
                    )
                    TextButton(onClick = pickContact) {
                        Icon(Icons.Rounded.Contacts, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.editor_from_contact))
                    }
                }
            }

            item { SoundSection(person, update) }

            item {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.delete_person))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body, name.ifBlank { unnamed })) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onBack()
                    Store.delete(ctx, id)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SoundSection(person: Person, update: ((Person) -> Person) -> Unit) {
    val ctx = LocalContext.current
    var pickingCall by rememberSaveable { mutableStateOf(true) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
            r.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            r.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        val default = if (pickingCall) Settings.System.DEFAULT_RINGTONE_URI else Settings.System.DEFAULT_NOTIFICATION_URI
        val value = uri?.takeIf { it != default }?.toString()
        update { if (pickingCall) it.copy(callSound = value) else it.copy(messageSound = value) }
    }
    val open = { call: Boolean ->
        pickingCall = call
        val default = if (call) Settings.System.DEFAULT_RINGTONE_URI else Settings.System.DEFAULT_NOTIFICATION_URI
        val current = (if (call) person.callSound else person.messageSound)?.let(Uri::parse) ?: default
        picker.launch(
            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, if (call) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, default)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)
        )
    }
    val defaultLabel = stringResource(R.string.sound_default)
    val title = { uri: String? ->
        uri?.let { runCatching { RingtoneManager.getRingtone(ctx, Uri.parse(it))?.getTitle(ctx) }.getOrNull() } ?: defaultLabel
    }
    val callTitle = remember(person.callSound) { title(person.callSound) }
    val messageTitle = remember(person.messageSound) { title(person.messageSound) }
    var volume by remember(person.id) { mutableFloatStateOf(person.volume) }

    SectionCard(Icons.Rounded.MusicNote, stringResource(R.string.editor_sound)) {
        Column {
            ListItem(
                headlineContent = { Text(stringResource(R.string.sound_call)) },
                supportingContent = { Text(callTitle) },
                leadingContent = { Icon(Icons.Rounded.Call, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { open(true) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.sound_message)) },
                supportingContent = { Text(messageTitle) },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.Chat, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { open(false) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.sound_volume)) },
                supportingContent = {
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        onValueChangeFinished = { update { it.copy(volume = volume) } },
                        valueRange = 0.1f..1f,
                    )
                },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null) },
                trailingContent = { Text("${(volume * 100).roundToInt()}%") },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
            SwitchRow(
                title = stringResource(R.string.sound_vibrate),
                desc = null,
                checked = person.vibrate,
                onChange = { on -> update { it.copy(vibrate = on) } },
                icon = Icons.Rounded.Vibration,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                LoudAlert.start(ctx, "test", call = true, sound = LoudAlert.Sound.of(person.copy(volume = volume), true), why = "TEST")
            }) { Text(stringResource(R.string.sound_test_call)) }
            FilledTonalButton(onClick = {
                LoudAlert.start(ctx, "test", call = false, sound = LoudAlert.Sound.of(person.copy(volume = volume), false), why = "TEST")
            }) { Text(stringResource(R.string.sound_test_message)) }
            IconButton(onClick = { LoudAlert.stop() }) { Icon(Icons.Rounded.Stop, stringResource(R.string.stop)) }
        }
    }
}
