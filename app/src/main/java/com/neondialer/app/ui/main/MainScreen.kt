package com.neondialer.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neondialer.app.compat.DeviceCompat
import com.neondialer.app.data.AppLanguage
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.AppSettingsStore
import com.neondialer.app.data.BlockedNumbersRepository
import com.neondialer.app.data.CallLogRepository
import com.neondialer.app.data.ContactApps
import com.neondialer.app.data.ContactEntry
import com.neondialer.app.data.ContactsRepository
import com.neondialer.app.data.SwipeAction
import com.neondialer.app.data.WallpaperStore
import com.neondialer.app.logic.CallDayGroup
import com.neondialer.app.logic.CallFilter
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.logic.CallRecord
import com.neondialer.app.logic.GroupedCallItem
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.logic.SwipeOutcomeKind
import com.neondialer.app.recording.RecordingEntry
import com.neondialer.app.recording.RecordingLibrary
import com.neondialer.app.recording.RecordingMatch
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.data.CalendarMode
import com.neondialer.app.data.DefaultTabPref
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.NeonBackground
import com.neondialer.app.ui.theme.liquidGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MainScreen(
    settings: AppSettings,
    initialDialNumber: String = "",
    onOpenSettingsOverlay: (() -> Unit)? = null,
    onOpenContactSheet: ((ContactEntry) -> Unit)? = null,
    onOpenHistorySheet: ((GroupedCallItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalNeonPalette.current
    val hazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }

    val contactsRepo = remember { ContactsRepository(context) }
    val callLogRepo = remember { CallLogRepository(context) }
    val blockedRepo = remember { BlockedNumbersRepository(context) }

    var selectedTab by remember {
        mutableStateOf(
            if (initialDialNumber.isNotBlank()) MainTab.KEYPAD
            else when (settings.defaultTab) {
                DefaultTabPref.FAVORITES -> MainTab.FAVORITES
                DefaultTabPref.RECENTS -> MainTab.RECENTS
                DefaultTabPref.CONTACTS -> MainTab.CONTACTS
                DefaultTabPref.KEYPAD -> MainTab.KEYPAD
            }
        )
    }
    var dialDigits by remember { mutableStateOf(initialDialNumber) }
    var callFilter by remember { mutableStateOf(CallFilter.ALL) }
    var recentsSearch by remember { mutableStateOf("") }

    var contacts by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }
    var rawCalls by remember { mutableStateOf<List<CallRecord>>(emptyList()) }
    var recordingMap by remember { mutableStateOf<Map<Long, RecordingEntry>>(emptyMap()) }
    var dayGroups by remember { mutableStateOf<List<CallDayGroup>>(emptyList()) }
    var listWallpaper by remember { mutableStateOf<Bitmap?>(null) }

    var hasContactsPerm by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CONTACTS)) }
    var hasCallLogPerm by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CALL_LOG)) }
    var isDefaultDialer by remember { mutableStateOf(DeviceCompat.isDefaultDialer(context)) }

    var showAddContactDialog by remember { mutableStateOf(false) }
    var pendingAddNumber by remember { mutableStateOf("") }
    var pendingAddName by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var activeProfile by remember { mutableStateOf<Triple<String, String, ContactEntry?>?>(null) }
    var activeProfileBlocked by remember { mutableStateOf(false) }
    var activeVideoSheet by remember { mutableStateOf<Pair<Long?, String>?>(null) }
    var activeHistorySheet by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeHistoryCalls by remember { mutableStateOf<List<CallRecord>>(emptyList()) }

    val callState by CallManager.state.collectAsStateWithLifecycle()

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = DeviceCompat.isDefaultDialer(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasContactsPerm = hasPermission(context, Manifest.permission.READ_CONTACTS)
        hasCallLogPerm = hasPermission(context, Manifest.permission.READ_CALL_LOG)
        CallManager.refreshSims(context)
    }

    fun requestAllCorePermissions() {
        val perms = buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) add(Manifest.permission.READ_PHONE_NUMBERS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
        permLauncher.launch(perms)
        if (!isDefaultDialer) {
            DeviceCompat.createDefaultDialerIntent(context)?.let { intent ->
                runCatching { roleLauncher.launch(intent) }
            }
        }
    }

    suspend fun reloadData() {
        val loadedContacts = if (hasContactsPerm) contactsRepo.loadContacts() else emptyList()
        val loadedCalls = if (hasCallLogPerm) callLogRepo.loadRecentCalls() else emptyList()
        val loadedRecordings = RecordingLibrary.loadAll(context)
        // Match recordings to calls ONCE per data load (never on tab switch)
        val matched = withContext(Dispatchers.Default) {
            buildMap<Long, RecordingEntry> {
                for (call in loadedCalls) {
                    val rec = RecordingMatch.findMatchForCall(call, loadedRecordings)
                    if (rec != null) put(call.id, rec)
                }
            }
        }
        contacts = loadedContacts
        rawCalls = loadedCalls
        recordingMap = matched
    }

    LaunchedEffect(hasContactsPerm, hasCallLogPerm) {
        CallManager.initContext(context)
        reloadData()
    }

    LaunchedEffect(settings.wallpaperPath) {
        listWallpaper = WallpaperStore.loadBitmap(settings.wallpaperPath)
    }

    val effectiveJalali = when (settings.calendarMode) {
        CalendarMode.AUTO -> settings.language == AppLanguage.PERSIAN
        CalendarMode.JALALI -> true
        CalendarMode.GREGORIAN -> false
    }

    // Group recents in the background when filter, search, language, or source logs change
    LaunchedEffect(rawCalls, callFilter, recentsSearch, effectiveJalali) {
        val grouped = withContext(Dispatchers.Default) {
            CallGrouping.groupByDay(
                records = rawCalls,
                filter = callFilter,
                query = recentsSearch,
                useJalali = effectiveJalali
            )
        }
        dayGroups = grouped
    }

    val openSettings: () -> Unit = {
        if (onOpenSettingsOverlay != null) onOpenSettingsOverlay()
        else showSettings = true
    }

    val openProfileFor: (String, String, ContactEntry?) -> Unit = { name, number, entry ->
        activeProfile = Triple(name, number, entry ?: contacts.firstOrNull { c ->
            c.numbers.any { PhoneFormatter.areEquivalent(it.number, number) }
        })
        scope.launch { activeProfileBlocked = blockedRepo.isBlocked(number) }
    }

    val openHistoryFor: (String, String) -> Unit = { name, number ->
        activeHistorySheet = name to number
        scope.launch {
            activeHistoryCalls = if (hasCallLogPerm) callLogRepo.loadHistoryForNumber(number) else emptyList()
        }
    }

    val handleSwipe: (SwipeAction, GroupedCallItem) -> Unit = { action, item ->
        val res = CallGrouping.resolveSwipe(action, item)
        when (res.kind) {
            SwipeOutcomeKind.DIAL_NUMBER -> CallManager.placeCall(context, res.number)
            SwipeOutcomeKind.OPEN_SMS -> ContactApps.openSms(context, res.number)
            SwipeOutcomeKind.OPEN_WHATSAPP -> ContactApps.openWhatsAppChat(context, res.number)
            SwipeOutcomeKind.DELETE_CALL -> scope.launch {
                callLogRepo.deleteByIds(res.ids)
                reloadData()
                snackbarHostState.showSnackbar("Call deleted")
            }
            SwipeOutcomeKind.BLOCK_NUMBER -> scope.launch {
                val ok = blockedRepo.block(res.number)
                snackbarHostState.showSnackbar(if (ok) "Number blocked" else "Set NeonDialer as default dialer to block")
            }
            SwipeOutcomeKind.NONE -> Unit
        }
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        NeonBackground(
            listBg = settings.listBg,
            isDark = palette.isDark,
            accent = palette.accent,
            wallpaper = listWallpaper
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "main_tab_switch"
                ) { tab ->
                    when (tab) {
                        MainTab.FAVORITES -> FavoritesTab(
                            favorites = contacts.filter { it.starred },
                            onCallNumber = { CallManager.placeCall(context, it) },
                            onMessage = { ContactApps.openWhatsAppChat(context, it) },
                            onOpenSettings = openSettings
                        )
                        MainTab.RECENTS -> RecentsScreen(
                            dayGroups = dayGroups,
                            recordingByCallId = recordingMap,
                            filter = callFilter,
                            searchQuery = recentsSearch,
                            swipeStart = settings.swipeStart,
                            swipeEnd = settings.swipeEnd,
                            hasCallLogPermission = hasCallLogPerm,
                            onRequestPermissions = { requestAllCorePermissions() },
                            onFilterChange = { callFilter = it },
                            onSearchQueryChange = { recentsSearch = it },
                            onCallNumber = { CallManager.placeCall(context, it) },
                            onOpenInfo = { item ->
                                if (onOpenHistorySheet != null) onOpenHistorySheet(item)
                                else {
                                    val name = item.primary.displayName?.takeIf { it.isNotBlank() }
                                        ?: PhoneFormatter.formatDisplay(item.primary.number)
                                    openProfileFor(name, item.primary.number, null)
                                }
                            },
                            onSwipeAction = handleSwipe,
                            onClearLog = {
                                scope.launch {
                                    callLogRepo.clearAll()
                                    reloadData()
                                    snackbarHostState.showSnackbar("Call log cleared")
                                }
                            },
                            onOpenSettings = openSettings
                        )
                        MainTab.CONTACTS -> ContactsScreen(
                            contacts = contacts,
                            hasContactsPermission = hasContactsPerm,
                            isRtlScript = settings.language.isRtl,
                            onRequestPermissions = { requestAllCorePermissions() },
                            onOpenProfile = { contact ->
                                if (onOpenContactSheet != null) onOpenContactSheet(contact)
                                else openProfileFor(contact.displayName, contact.primaryNumber, contact)
                            },
                            onCallNumber = { CallManager.placeCall(context, it) },
                            onAddContact = {
                                pendingAddName = ""
                                pendingAddNumber = ""
                                showAddContactDialog = true
                            },
                            onEditContact = { contact ->
                                if (onOpenContactSheet != null) onOpenContactSheet(contact)
                                else openProfileFor(contact.displayName, contact.primaryNumber, contact)
                            },
                            onShareContact = { contact ->
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${contact.displayName}\n${contact.primaryNumber}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, "Share contact")) }
                            },
                            onDeleteContact = { contact ->
                                scope.launch {
                                    contactsRepo.deleteContact(contact.id)
                                    reloadData()
                                    snackbarHostState.showSnackbar("Deleted ${contact.displayName}")
                                }
                            },
                            onBlockContact = { contact ->
                                scope.launch {
                                    val ok = blockedRepo.block(contact.primaryNumber)
                                    snackbarHostState.showSnackbar(if (ok) "Blocked ${contact.displayName}" else "Set as default dialer to block")
                                }
                            },
                            onOpenSettings = openSettings
                        )
                        MainTab.KEYPAD -> KeypadScreen(
                            digits = dialDigits,
                            contacts = contacts,
                            availableSims = callState.availableSims,
                            skin = settings.keypadSkin,
                            scale = settings.keypadScale,
                            font = settings.keypadFont,
                            customFontPath = settings.customFontPath,
                            language = settings.language,
                            hapticsEnabled = settings.keypadHaptics,
                            tonesEnabled = settings.keypadTones,
                            onDigitsChange = { dialDigits = it },
                            onCall = { number, sim ->
                                if (number.isNotBlank()) {
                                    CallManager.placeCall(context, number, sim?.handle)
                                } else {
                                    rawCalls.firstOrNull()?.number?.let { last -> dialDigits = last }
                                }
                            },
                            onAddNumber = { number ->
                                pendingAddName = ""
                                pendingAddNumber = number
                                showAddContactDialog = true
                            }
                        )
                    }
                }

                // Floating iOS 26 sliding-lens bottom dock
                LiquidDock(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
    }

    if (showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("New contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pendingAddName,
                        onValueChange = { pendingAddName = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_contact_name")
                    )
                    OutlinedTextField(
                        value = pendingAddNumber,
                        onValueChange = { pendingAddNumber = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_contact_phone")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAddContactDialog = false
                        scope.launch {
                            val ok = contactsRepo.createContact(pendingAddName, pendingAddNumber)
                            if (ok) reloadData()
                            snackbarHostState.showSnackbar(if (ok) "Contact saved" else "Grant contacts permission to save")
                        }
                    },
                    modifier = Modifier.testTag("save_contact_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSettings) {
        SettingsScreen(
            settings = settings,
            onClose = { showSettings = false }
        )
    }

    activeProfile?.let { (name, number, entry) ->
        ContactProfileSheet(
            displayName = name,
            phoneNumber = number,
            contact = entry,
            isBlocked = activeProfileBlocked,
            onDismiss = { activeProfile = null },
            onCall = { num ->
                activeProfile = null
                CallManager.placeCall(context, num)
            },
            onMessage = { num ->
                ContactApps.openSms(context, num)
            },
            onWhatsApp = { num ->
                ContactApps.openWhatsAppChat(context, num)
            },
            onOpenVideoSheet = { cid, num ->
                activeVideoSheet = cid to num
            },
            onOpenFullHistory = { n, num ->
                activeProfile = null
                openHistoryFor(n, num)
            },
            onToggleFavorite = { c ->
                scope.launch {
                    contactsRepo.toggleStarred(c.id, !c.starred)
                    reloadData()
                    activeProfile = Triple(c.displayName, c.primaryNumber, c.copy(starred = !c.starred))
                }
            },
            onToggleBlock = { num ->
                scope.launch {
                    val ok = if (activeProfileBlocked) blockedRepo.unblock(num) else blockedRepo.block(num)
                    if (ok) activeProfileBlocked = !activeProfileBlocked
                    snackbarHostState.showSnackbar(
                        when {
                            !ok -> "Set NeonDialer as default dialer to manage block list"
                            activeProfileBlocked -> "Number blocked"
                            else -> "Number unblocked"
                        }
                    )
                }
            },
            onShare = { n, num ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$n\n$num")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(Intent.createChooser(share, "Share contact")) }
            }
        )
    }

    activeVideoSheet?.let { (cid, num) ->
        VideoCallAppsSheet(
            contactId = cid,
            phoneNumber = num,
            onDismiss = { activeVideoSheet = null }
        )
    }

    activeHistorySheet?.let { (name, num) ->
        FullCallHistorySheet(
            displayName = name,
            phoneNumber = num,
            history = activeHistoryCalls,
            useJalali = effectiveJalali,
            onDismiss = { activeHistorySheet = null },
            onCall = { n ->
                activeHistorySheet = null
                CallManager.placeCall(context, n)
            },
            onDeleteAllHistory = { n ->
                scope.launch {
                    callLogRepo.deleteAllForNumber(n)
                    reloadData()
                    snackbarHostState.showSnackbar("History deleted")
                }
            }
        )
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<ContactEntry>,
    onCallNumber: (String) -> Unit,
    onMessage: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val hazeState = LocalHazeState.current
    val sourceMod = if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = sourceMod
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(top = 68.dp, bottom = 104.dp)
        ) {
            if (favorites.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Star,
                    title = "No favorites yet",
                    subtitle = "Star contacts for instant one-tap calling."
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favorites, key = { it.id }) { fav ->
                        Column(
                            modifier = Modifier
                                .liquidGlass(shape = RoundedCornerShape(24.dp), blurRadius = 18.dp, elevated = false)
                                .clickable { onCallNumber(fav.primaryNumber) }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fav.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "★",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                )
                            }
                            Text(
                                text = fav.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { onCallNumber(fav.primaryNumber) }) {
                                    Icon(Icons.Rounded.Call, "Call", tint = palette.success, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onMessage(fav.primaryNumber) }) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, "WhatsApp", tint = palette.accent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Minimal floating top row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                    .clickable(onClick = onOpenSettings)
                    .testTag("favorites_settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Settings, "Settings", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
