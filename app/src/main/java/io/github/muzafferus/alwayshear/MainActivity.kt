@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.muzafferus.alwayshear

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.muzafferus.alwayshear.ui.ActivityScreen
import io.github.muzafferus.alwayshear.ui.AlwaysHearTheme
import io.github.muzafferus.alwayshear.ui.PeopleScreen
import io.github.muzafferus.alwayshear.ui.PersonEditor
import io.github.muzafferus.alwayshear.ui.SettingsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Store.migrate(this)
        if (Store.settings(this).enabled) KeepAliveService.start(this)
        // Extras are used by the screenshot test: tab = 0..2, open_first = open the first card.
        val tab = intent.getIntExtra("tab", 0).coerceIn(0, 2)
        val openFirst = intent.getBooleanExtra("open_first", false)
        setContent { AlwaysHearTheme { App(tab, openFirst) } }
    }
}

/** Short messages at the bottom of the screen. */
class Toaster(private val host: SnackbarHostState, private val scope: CoroutineScope) {
    fun show(message: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            val r = host.showSnackbar(message, action, withDismissAction = action == null, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) onAction()
        }
    }
}

/** Everything the screens read, re-read after each change and on every return to the app. */
data class AppData(
    val people: List<Person>,
    val settings: Settings,
    val perms: List<Pair<Permission, Boolean>>,
    val recent: List<RecentLog.Entry>,
) {
    val missing get() = perms.count { !it.second }
}

@Composable
private fun App(initialTab: Int, openFirst: Boolean) {
    val ctx = LocalContext.current
    val storeV by Store.version.collectAsState()
    val logV by RecentLog.version.collectAsState()
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }

    val data = remember(storeV, logV, resumeTick) {
        AppData(
            people = Store.people(ctx),
            settings = Store.settings(ctx),
            perms = Permission.entries.map { it to it.granted(ctx) },
            recent = RecentLog.read(ctx),
        )
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toaster = remember { Toaster(snackbar, scope) }

    val requester = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        resumeTick++
        // Denied for good: the system dialog no longer shows, so open App info instead.
        if (r.values.any { !it }) ctx.startActivity(Permission.appInfo(ctx))
    }
    val grant: (Permission) -> Unit = { p -> p.runtime()?.let { requester.launch(it) } ?: p.openSettings(ctx) }

    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var editing by rememberSaveable { mutableStateOf(if (openFirst) data.people.firstOrNull()?.id else null) }

    BackHandler(enabled = editing != null) { editing = null }

    AnimatedContent(
        targetState = editing,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith fadeOut()
            } else {
                fadeIn() togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "editor",
    ) { id ->
        if (id != null) {
            val person = data.people.firstOrNull { it.id == id }
            if (person == null) {
                LaunchedEffect(id) { editing = null }
            } else {
                PersonEditor(
                    person = person,
                    all = data.people,
                    snackbar = snackbar,
                    toaster = toaster,
                    onBack = { editing = null },
                    onOpen = { editing = it },
                )
            }
        } else {
            MainTabs(
                tab = tab,
                onTab = { tab = it },
                data = data,
                snackbar = snackbar,
                toaster = toaster,
                onGrant = grant,
                onOpen = { editing = it },
            )
        }
    }
}

private data class TabSpec(val title: Int, val icon: ImageVector)

private val tabs = listOf(
    TabSpec(R.string.tab_people, Icons.Rounded.People),
    TabSpec(R.string.tab_activity, Icons.Rounded.History),
    TabSpec(R.string.tab_settings, Icons.Rounded.Settings),
)

@Composable
private fun MainTabs(
    tab: Int,
    onTab: (Int) -> Unit,
    data: AppData,
    snackbar: SnackbarHostState,
    toaster: Toaster,
    onGrant: (Permission) -> Unit,
    onOpen: (String) -> Unit,
) {
    val ctx = LocalContext.current
    var addSheet by remember { mutableStateOf(false) }

    val newEmptyCard = {
        val p = Person()
        Store.upsert(ctx, p)
        onOpen(p.id)
    }
    val pickContact = rememberContactPicker(toaster) { picked ->
        val p = Person(
            name = picked.name,
            aliases = listOfNotNull(picked.name.ifBlank { null }),
            numbers = picked.numbers,
            photoUri = picked.photoUri,
        )
        Store.upsert(ctx, p)
        onOpen(p.id)
    }

    key(tab) {
        val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = {
                        Text(if (tab == 0) stringResource(R.string.app_name) else stringResource(tabs[tab].title))
                    },
                    actions = {
                        if (tab == 1 && data.recent.isNotEmpty()) {
                            TextButton(onClick = { RecentLog.clear(ctx) }) { Text(stringResource(R.string.clear)) }
                        }
                    },
                    scrollBehavior = scroll,
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { onTab(i) },
                            icon = { Icon(t.icon, null) },
                            label = { Text(stringResource(t.title)) },
                        )
                    }
                }
            },
            floatingActionButton = {
                if (tab == 0 && data.people.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        onClick = { addSheet = true },
                        icon = { Icon(Icons.Rounded.PersonAdd, null) },
                        text = { Text(stringResource(R.string.add_person)) },
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            val contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            )
            when (tab) {
                0 -> PeopleScreen(
                    data = data,
                    padding = contentPadding,
                    onGrant = onGrant,
                    onOpen = onOpen,
                    onPickContact = pickContact,
                    onEmptyCard = newEmptyCard,
                )
                1 -> ActivityScreen(data = data, padding = contentPadding, toaster = toaster, onOpen = onOpen)
                else -> SettingsScreen(data = data, padding = contentPadding, toaster = toaster, onGrant = onGrant)
            }
        }
    }

    if (addSheet) {
        ModalBottomSheet(onDismissRequest = { addSheet = false }, sheetState = rememberModalBottomSheetState()) {
            Text(
                stringResource(R.string.add_person),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            SheetItem(Icons.Rounded.Contacts, R.string.add_from_contacts, R.string.add_from_contacts_desc) {
                addSheet = false
                pickContact()
            }
            SheetItem(Icons.Rounded.Edit, R.string.add_empty_card, R.string.add_empty_card_desc) {
                addSheet = false
                newEmptyCard()
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SheetItem(icon: ImageVector, title: Int, desc: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(desc)) },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    )
}

/**
 * Returns a function that opens the contact picker. With contacts access the whole contact
 * (all numbers, photo) is read; without it, the system picker for a single number is used.
 */
@Composable
fun rememberContactPicker(toaster: Toaster, onPicked: (Contacts.Picked) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val noNumber = stringResource(R.string.contact_no_number)
    val limited = stringResource(R.string.contacts_limited)

    val handle = { p: Contacts.Picked? ->
        if (p != null) {
            if (p.numbers.isEmpty()) toaster.show(noNumber)
            onPicked(p)
        }
    }
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) handle(Contacts.readContact(ctx, uri))
    }
    val pickPhone = rememberLauncherForActivityResult(Contacts.PickPhone()) { uri ->
        if (uri != null) handle(Contacts.readPhone(ctx, uri))
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            pickContact.launch(null)
        } else {
            toaster.show(limited)
            pickPhone.launch(Unit)
        }
    }
    return {
        if (Contacts.canRead(ctx)) pickContact.launch(null) else ask.launch(Manifest.permission.READ_CONTACTS)
    }
}
