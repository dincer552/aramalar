package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.ContactEntity
import com.example.data.util.PhoneUtils
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactStatusBadge
import com.example.ui.components.PulsingRecDot
import com.example.ui.components.WaveformBarView
import com.example.ui.theme.CoralRec
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.RecordingSessionState

@Composable
fun ActiveRecordingScreen(
    state: RecordingSessionState,
    contacts: List<ContactEntity>,
    onStartRecording: () -> Unit,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    onDiscard: () -> Unit,
    onUpdateNumber: (String) -> Unit,
    onUpdateDirection: (CallDirection) -> Unit,
    onUpdateNote: (String) -> Unit,
    onConsumeAutoStart: () -> Unit,
    onOpenSystemDialer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }
    var dialerOpenedOnce by remember { mutableStateOf(false) }

    val matchedContact = remember(state.phoneNumber, contacts) {
        val norm = PhoneUtils.normalize(state.phoneNumber)
        if (norm.length < 3) null else contacts.firstOrNull { it.normalizedNumber == norm }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            permissionDeniedPermanently = false
            onStartRecording()
            if (state.phoneNumber.isNotBlank() && state.attachToCallId == null && !dialerOpenedOnce) {
                dialerOpenedOnce = true
                onOpenSystemDialer(state.phoneNumber)
            }
        } else {
            val activity = context as? Activity
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
            } ?: true
            permissionDeniedPermanently = !shouldShowRationale
        }
    }

    LaunchedEffect(state.autoStartRequested) {
        if (state.autoStartRequested && !state.isRecording) {
            onConsumeAutoStart()
            if (hasAudioPermission) {
                onStartRecording()
                if (state.phoneNumber.isNotBlank() && state.attachToCallId == null && !dialerOpenedOnce) {
                    dialerOpenedOnce = true
                    onOpenSystemDialer(state.phoneNumber)
                }
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    BackHandler {
        if (state.isRecording) showDiscardConfirm = true else onDiscard()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (state.isRecording) showDiscardConfirm = true else onDiscard() },
                        modifier = Modifier.testTag("rec_session_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            state.isRecording && !state.isPaused -> MaterialTheme.colorScheme.tertiaryContainer
                            state.isPaused -> MaterialTheme.colorScheme.surfaceContainerHigh
                            !hasAudioPermission -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isRecording) {
                                PulsingRecDot(isPulsing = !state.isPaused, size = 8.dp)
                            }
                            Text(
                                text = stringResource(
                                    when {
                                        !hasAudioPermission -> R.string.rec_status_permission_needed
                                        state.isRecording && state.isPaused -> R.string.rec_status_paused
                                        state.isRecording -> R.string.rec_status_recording
                                        else -> R.string.rec_status_ready
                                    }
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                    Spacer(Modifier.size(48.dp))
                }

                Spacer(Modifier.height(18.dp))

                // Contact / Number Avatar
                ContactAvatar(
                    name = matchedContact?.name,
                    isSaved = matchedContact != null,
                    avatarColorHex = matchedContact?.avatarColorHex ?: "#0A7E64",
                    size = 76.dp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        matchedContact != null -> matchedContact.name
                        state.phoneNumber.isNotBlank() -> PhoneUtils.formatDisplayNumber(state.phoneNumber)
                        else -> stringResource(R.string.rec_quick_memo_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                if (state.phoneNumber.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    ContactStatusBadge(isSaved = matchedContact != null)
                }

                Spacer(Modifier.height(22.dp))

                // Timer display
                Text(
                    text = PhoneUtils.formatDuration(state.elapsedSeconds),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isRecording && !state.isPaused) CoralRec else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("rec_session_timer")
                )

                Spacer(Modifier.height(18.dp))

                // Live Waveform Panel
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        WaveformBarView(
                            samples = if (state.liveAmplitudes.isEmpty()) List(32) { 0.08f } else state.liveAmplitudes,
                            progress = if (state.isRecording && !state.isPaused) 1f else 0f,
                            activeColor = CoralRec,
                            inactiveColor = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (state.errorMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Permission explanation card if missing
                if (!hasAudioPermission) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CoralRec.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(
                                    if (permissionDeniedPermanently) R.string.rec_permission_denied_desc
                                    else R.string.rec_permission_desc
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (permissionDeniedPermanently) {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        runCatching { context.startActivity(intent) }
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralRec),
                                modifier = Modifier.testTag("rec_grant_permission_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        if (permissionDeniedPermanently) R.string.action_open_app_settings
                                        else R.string.action_grant_mic
                                    )
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Speakerphone tip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.rec_speaker_tip),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // System dialer launcher button when a number is present
                if (state.phoneNumber.isNotBlank() && state.attachToCallId == null) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { onOpenSystemDialer(state.phoneNumber) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rec_open_dialer_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_open_system_dialer))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Editable number & call direction (only when creating a new record)
                if (state.attachToCallId == null) {
                    OutlinedTextField(
                        value = state.phoneNumber,
                        onValueChange = onUpdateNumber,
                        label = { Text(stringResource(R.string.label_phone)) },
                        placeholder = { Text(stringResource(R.string.rec_number_placeholder)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rec_session_number_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            CallDirection.OUTGOING to "Giden",
                            CallDirection.INCOMING to "Gelen",
                            CallDirection.MISSED to "Cevapsız"
                        ).forEach { (dir, label) ->
                            FilterChip(
                                selected = state.direction == dir,
                                onClick = { onUpdateDirection(dir) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Call Note
                OutlinedTextField(
                    value = state.note,
                    onValueChange = onUpdateNote,
                    label = { Text(stringResource(R.string.detail_note_label)) },
                    placeholder = { Text(stringResource(R.string.rec_note_placeholder)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rec_session_note_input")
                )

                Spacer(Modifier.height(26.dp))

                // Controls Row
                if (!state.isRecording) {
                    Button(
                        onClick = {
                            if (hasAudioPermission) {
                                onStartRecording()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralRec,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("rec_start_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Kaydı Başlat",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Discard button
                        Surface(
                            onClick = { showDiscardConfirm = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("rec_discard_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Stop & Save Hero
                        Surface(
                            onClick = onStopAndSave,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .height(64.dp)
                                .testTag("rec_stop_save_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_stop_and_save),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        // Pause / Resume button
                        Surface(
                            onClick = onTogglePause,
                            shape = CircleShape,
                            color = if (state.isPaused) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("rec_pause_resume_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = stringResource(
                                        if (state.isPaused) R.string.action_resume else R.string.action_pause
                                    ),
                                    tint = if (state.isPaused) MaterialTheme.colorScheme.primary else CoralRec,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.rec_discard_title)) },
            text = { Text(stringResource(R.string.rec_discard_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDiscard()
                    },
                    modifier = Modifier.testTag("rec_discard_confirm_button")
                ) {
                    Text(
                        stringResource(R.string.rec_discard_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(stringResource(R.string.rec_keep_recording))
                }
            }
        )
    }
}
