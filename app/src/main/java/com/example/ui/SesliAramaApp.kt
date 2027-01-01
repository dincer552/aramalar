package com.example.ui

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.system.SystemPermissionsHelper
import com.example.data.util.PhoneUtils
import com.example.telecom.TelecomCallManager
import com.example.ui.components.CallDetailSheet
import com.example.ui.components.ContactDetailSheet
import com.example.ui.components.ContactEditorDialog
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.ActiveRecordingScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.DialpadScreen
import com.example.ui.screens.InCallScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.RecordingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CoralRec
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.SesliAramaViewModel

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

private val navDestinations = listOf(
    NavDestination(AppTab.DIALPAD, R.string.nav_dialpad, Icons.Filled.Dialpad, Icons.Outlined.Dialpad),
    NavDestination(AppTab.RECENTS, R.string.nav_recents, Icons.Filled.History, Icons.Outlined.History),
    NavDestination(AppTab.RECORDINGS, R.string.nav_recordings, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    NavDestination(AppTab.CONTACTS, R.string.nav_contacts, Icons.Filled.Contacts, Icons.Outlined.Contacts),
)

@Composable
fun SesliAramaApp(
    initialDialNumber: String? = null,
    viewModel: SesliAramaViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val dialInput by viewModel.dialInput.collectAsStateWithLifecycle()
    val matchedDialContact by viewModel.matchedDialContact.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val permissionsStatus by viewModel.permissionsStatus.collectAsStateWithLifecycle()
    val telecomCallState by viewModel.telecomCallState.collectAsStateWithLifecycle()
    val backgroundRecordSeconds by viewModel.backgroundRecordSeconds.collectAsStateWithLifecycle()
    val stats by viewModel.callStats.collectAsStateWithLifecycle()
    val filteredCalls by viewModel.filteredCalls.collectAsStateWithLifecycle()
    val filteredRecordings by viewModel.filteredRecordings.collectAsStateWithLifecycle()
    val filteredContacts by viewModel.filteredContacts.collectAsStateWithLifecycle()
    val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
    val allCalls by viewModel.allCalls.collectAsStateWithLifecycle()
    val contactsById by viewModel.contactsById.collectAsStateWithLifecycle()
    val recentsQuery by viewModel.recentsQuery.collectAsStateWithLifecycle()
    val recentsFilter by viewModel.recentsFilter.collectAsStateWithLifecycle()
    val recordingsQuery by viewModel.recordingsQuery.collectAsStateWithLifecycle()
    val recordingsFilter by viewModel.recordingsFilter.collectAsStateWithLifecycle()
    val contactsQuery by viewModel.contactsQuery.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsStateWithLifecycle()
    val selectedCallDetail by viewModel.selectedCallDetail.collectAsStateWithLifecycle()
    val selectedContactDetail by viewModel.selectedContactDetail.collectAsStateWithLifecycle()
    val contactDialog by viewModel.contactDialog.collectAsStateWithLifecycle()

    LaunchedEffect(initialDialNumber) {
        if (!initialDialNumber.isNullOrBlank()) {
            viewModel.setDialInput(initialDialNumber)
            viewModel.selectTab(AppTab.DIALPAD)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Refresh permissions & auto-sync system call logs whenever user returns to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsStatus(autoSyncCalls = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsStatus(autoSyncCalls = true)
    }

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissionsStatus(autoSyncCalls = true)
    }

    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0).orEmpty()
                    val number = cursor.getString(1).orEmpty()
                    viewModel.openNewContactDialog(prefillPhone = number)
                    viewModel.updateContactDialog { it.copy(name = name, phoneNumber = number) }
                }
            }
        }
    }

    fun requestDefaultDialer() {
        val intent = TelecomCallManager.createRequestDefaultDialerIntent(context)
        if (intent != null) {
            runCatching { defaultDialerLauncher.launch(intent) }
        }
    }

    fun requestAllPermissions() {
        multiPermissionLauncher.launch(SystemPermissionsHelper.allRequestablePermissions)
    }

    fun launchCallIntent(number: String) {
        runCatching {
            context.startActivity(viewModel.buildDirectOrDialIntent(number))
        }.onFailure {
            runCatching { context.startActivity(viewModel.buildDialIntent(number)) }
        }
    }

    fun handleCallAction(number: String) {
        val norm = PhoneUtils.normalize(number)
        val matched = allContacts.firstOrNull { it.normalizedNumber == norm }
        val shouldRecord = preferences.shouldRecordCall(
            isSaved = matched != null,
            contactAutoRecord = matched?.autoRecord ?: true
        )
        // If we are Default Dialer + have CALL_PHONE, Telecom InCallService handles the full UI + auto-recording!
        if (permissionsStatus.isDefaultDialer && permissionsStatus.hasCallPhone) {
            launchCallIntent(number)
        } else {
            viewModel.initiateCallAndMaybeRecord(number)
            if (!shouldRecord) launchCallIntent(number)
        }
    }

    fun launchShare(call: com.example.data.model.CallRecordEntity) {
        val intent = viewModel.buildShareRecordingIntent(call) ?: return
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            MiniAudioPlayerBar(
                                state = playbackState,
                                onTogglePlay = {
                                    playbackState.activeCallId?.let { id ->
                                        allCalls.firstOrNull { it.id == id }?.let(viewModel::togglePlayRecording)
                                    }
                                },
                                onSeek = viewModel::seekPlayback,
                                onRewind = { viewModel.seekPlaybackBy(-10_000) },
                                onForward = { viewModel.seekPlaybackBy(10_000) },
                                onCycleSpeed = viewModel::cyclePlaybackSpeed,
                                onClose = viewModel::closePlayer
                            )
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                navDestinations.forEach { dest ->
                                    val selected = selectedTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (selectedTab) {
                        AppTab.RECORDINGS -> FloatingActionButton(
                            onClick = {
                                viewModel.openRecordingSession(
                                    phoneNumber = "",
                                    direction = CallDirection.OUTGOING,
                                    autoStart = true
                                )
                            },
                            containerColor = CoralRec,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.testTag("fab_new_recording")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.action_quick_record)
                            )
                        }

                        AppTab.CONTACTS -> FloatingActionButton(
                            onClick = { viewModel.openNewContactDialog() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_contact")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = stringResource(R.string.action_new_contact)
                            )
                        }

                        else -> Unit
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (selectedTab) {
                                    AppTab.DIALPAD -> DialpadScreen(
                                        dialInput = dialInput,
                                        matchedContact = matchedDialContact,
                                        preferences = preferences,
                                        onAppendDigit = viewModel::appendDigit,
                                        onDeleteDigit = viewModel::deleteLastDigit,
                                        onClearInput = viewModel::clearDialInput,
                                        onCallAndRecord = ::handleCallAction,
                                        onQuickRecord = {
                                            viewModel.openRecordingSession(
                                                phoneNumber = dialInput,
                                                direction = CallDirection.OUTGOING,
                                                autoStart = true
                                            )
                                        },
                                        onAddContact = { viewModel.openNewContactDialog(prefillPhone = it) },
                                        onOpenSettings = viewModel::openSettings
                                    )

                                    AppTab.RECENTS -> RecentsScreen(
                                        calls = filteredCalls,
                                        contactsById = contactsById,
                                        stats = stats,
                                        permissionsStatus = permissionsStatus,
                                        query = recentsQuery,
                                        activeFilter = recentsFilter,
                                        playbackState = playbackState,
                                        onQueryChange = viewModel::setRecentsQuery,
                                        onFilterChange = viewModel::setRecentsFilter,
                                        onCallClick = viewModel::openCallDetail,
                                        onQuickDial = ::handleCallAction,
                                        onTogglePlay = viewModel::togglePlayRecording,
                                        onSyncSystemCalls = { viewModel.syncSystemCallLog(silent = false) },
                                        onRequestDefaultDialer = ::requestDefaultDialer,
                                        onRequestAllPermissions = ::requestAllPermissions,
                                        onOpenDialpad = { viewModel.selectTab(AppTab.DIALPAD) },
                                        onOpenSettings = viewModel::openSettings
                                    )

                                    AppTab.RECORDINGS -> RecordingsScreen(
                                        recordings = filteredRecordings,
                                        contactsById = contactsById,
                                        stats = stats,
                                        query = recordingsQuery,
                                        activeFilter = recordingsFilter,
                                        playbackState = playbackState,
                                        onQueryChange = viewModel::setRecordingsQuery,
                                        onFilterChange = viewModel::setRecordingsFilter,
                                        onRecordingClick = viewModel::openCallDetail,
                                        onTogglePlay = viewModel::togglePlayRecording,
                                        onShare = ::launchShare,
                                        onDelete = viewModel::deleteCall,
                                        onStartQuickRecord = {
                                            viewModel.openRecordingSession(
                                                phoneNumber = "",
                                                direction = CallDirection.OUTGOING,
                                                autoStart = true
                                            )
                                        },
                                        onOpenSettings = viewModel::openSettings
                                    )

                                    AppTab.CONTACTS -> ContactsScreen(
                                        contacts = filteredContacts,
                                        totalContactsCount = allContacts.size,
                                        query = contactsQuery,
                                        onQueryChange = viewModel::setContactsQuery,
                                        onContactClick = viewModel::openContactDetail,
                                        onQuickDial = ::handleCallAction,
                                        onNewContact = { viewModel.openNewContactDialog() },
                                        onPickSystemContact = {
                                            val pickIntent = Intent(
                                                Intent.ACTION_PICK,
                                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                                            )
                                            runCatching { pickContactLauncher.launch(pickIntent) }
                                        },
                                        onImportAllContacts = {
                                            if (permissionsStatus.hasReadContacts) {
                                                viewModel.importSystemContacts()
                                            } else {
                                                requestAllPermissions()
                                            }
                                        },
                                        onOpenSettings = viewModel::openSettings
                                    )
                                }
                            }
                            if (useRail) {
                                MiniAudioPlayerBar(
                                    state = playbackState,
                                    onTogglePlay = {
                                        playbackState.activeCallId?.let { id ->
                                            allCalls.firstOrNull { it.id == id }?.let(viewModel::togglePlayRecording)
                                        }
                                    },
                                    onSeek = viewModel::seekPlayback,
                                    onRewind = { viewModel.seekPlaybackBy(-10_000) },
                                    onForward = { viewModel.seekPlaybackBy(10_000) },
                                    onCycleSpeed = viewModel::cyclePlaybackSpeed,
                                    onClose = viewModel::closePlayer,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Settings Screen Overlay
        AnimatedVisibility(
            visible = isSettingsOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            SettingsScreen(
                preferences = preferences,
                permissionsStatus = permissionsStatus,
                stats = stats,
                onRequestDefaultDialer = ::requestDefaultDialer,
                onRequestAllPermissions = ::requestAllPermissions,
                onAutoAllChange = viewModel::setAutoRecordAll,
                onAutoSavedChange = viewModel::setAutoRecordSaved,
                onAutoUnsavedChange = viewModel::setAutoRecordUnsaved,
                onQualityChange = viewModel::setAudioQuality,
                onClearAllRecordings = viewModel::clearAllRecordings,
                onBack = viewModel::closeSettings
            )
        }

        // Full-screen Active Recording Session Overlay
        AnimatedVisibility(
            visible = session.isOpen,
            enter = fadeIn() + slideInVertically { it / 4 },
            exit = fadeOut() + slideOutVertically { it / 4 },
            modifier = Modifier.align(Alignment.Center)
        ) {
            ActiveRecordingScreen(
                state = session,
                contacts = allContacts,
                onStartRecording = viewModel::startMediaRecording,
                onTogglePause = viewModel::togglePauseResumeRecording,
                onStopAndSave = viewModel::stopAndSaveRecording,
                onDiscard = viewModel::discardRecordingSession,
                onUpdateNumber = viewModel::updateSessionNumber,
                onUpdateDirection = viewModel::updateSessionDirection,
                onUpdateNote = viewModel::updateSessionNote,
                onConsumeAutoStart = viewModel::consumeAutoStartFlag,
                onOpenSystemDialer = ::launchCallIntent
            )
        }

        // Live Telecom Default Dialer In-Call Screen
        AnimatedVisibility(
            visible = telecomCallState.isInCall,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val activeNorm = PhoneUtils.normalize(telecomCallState.phoneNumber)
            val activeContact = allContacts.firstOrNull {
                activeNorm.isNotEmpty() && it.normalizedNumber == activeNorm
            }
            InCallScreen(
                callState = telecomCallState,
                matchedContact = activeContact,
                recordingSeconds = backgroundRecordSeconds,
                onStartRecord = {
                    viewModel.startBackgroundCallRecording(
                        rawNumber = telecomCallState.phoneNumber,
                        direction = if (telecomCallState.isIncoming) CallDirection.INCOMING else CallDirection.OUTGOING
                    )
                },
                onStopRecord = viewModel::stopBackgroundCallRecording
            )
        }

        // Call Detail Bottom Sheet
        selectedCallDetail?.let { call ->
            CallDetailSheet(
                call = call,
                contact = call.contactId?.let { contactsById[it] },
                playbackState = playbackState,
                onDismiss = viewModel::closeCallDetail,
                onTogglePlay = { viewModel.togglePlayRecording(call) },
                onSeek = viewModel::seekPlayback,
                onCycleSpeed = viewModel::cyclePlaybackSpeed,
                onDial = {
                    val num = call.phoneNumber
                    viewModel.closeCallDetail()
                    handleCallAction(num)
                },
                onRecordForCall = {
                    viewModel.openRecordingSession(
                        phoneNumber = call.phoneNumber,
                        direction = call.direction,
                        attachToCallId = call.id,
                        autoStart = true
                    )
                },
                onSaveAsContact = {
                    viewModel.closeCallDetail()
                    viewModel.openNewContactDialog(prefillPhone = call.phoneNumber)
                },
                onToggleStar = { viewModel.toggleStar(call) },
                onSaveNote = { note -> viewModel.updateCallNote(call.id, note) },
                onShare = { launchShare(call) },
                onDelete = { viewModel.deleteCall(call) }
            )
        }

        // Contact Detail Bottom Sheet
        selectedContactDetail?.let { contact ->
            val contactCalls = allCalls.filter { it.contactId == contact.id }
            ContactDetailSheet(
                contact = contact,
                callCount = contactCalls.size,
                recordedCount = contactCalls.count { it.hasRecording },
                onDismiss = viewModel::closeContactDetail,
                onCallAndRecord = { handleCallAction(contact.phoneNumber) },
                onToggleFavorite = { viewModel.toggleContactFavorite(contact) },
                onToggleAutoRecord = { viewModel.toggleContactAutoRecord(contact) },
                onEdit = {
                    viewModel.closeContactDetail()
                    viewModel.openEditContactDialog(contact)
                },
                onAddToSystemContacts = {
                    runCatching {
                        context.startActivity(viewModel.buildInsertSystemContactIntent(contact.name, contact.phoneNumber))
                    }
                },
                onDelete = { viewModel.deleteContact(contact) }
            )
        }

        // Add / Edit Contact Dialog
        ContactEditorDialog(
            state = contactDialog,
            onUpdate = viewModel::updateContactDialog,
            onDismiss = viewModel::dismissContactDialog,
            onSave = viewModel::saveContactFromDialog
        )
    }
}
