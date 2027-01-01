package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ContactEntity
import com.example.data.util.PhoneUtils
import com.example.telecom.ActiveTelecomCallState
import com.example.telecom.TelecomCallManager
import com.example.telecom.TelecomCallPhase
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactStatusBadge
import com.example.ui.components.PulsingRecDot
import com.example.ui.theme.BannerDeepCanvas
import com.example.ui.theme.CoralRec
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.MonoFontFamily

@Composable
fun InCallScreen(
    callState: ActiveTelecomCallState,
    matchedContact: ContactEntity?,
    recordingSeconds: Int,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showKeypad by remember { mutableStateOf(false) }

    val displayName = matchedContact?.name
        ?: callState.callerName
        ?: PhoneUtils.formatDisplayNumber(callState.phoneNumber).ifBlank { "Bilinmeyen Numara" }

    val phaseText = when (callState.phase) {
        TelecomCallPhase.RINGING -> "Gelen Arama..."
        TelecomCallPhase.DIALING -> "Aranıyor..."
        TelecomCallPhase.ACTIVE -> PhoneUtils.formatDuration(
            maxOf(callState.callDurationSeconds, recordingSeconds)
        )
        TelecomCallPhase.HOLDING -> "Bekletiliyor"
        TelecomCallPhase.DISCONNECTED -> "Arama Sonlandı"
        TelecomCallPhase.IDLE -> ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BannerDeepCanvas, Color(0xFF0A2421), BannerDeepCanvas)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top REC status
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (callState.isRecording) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CoralRec.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, CoralRec.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PulsingRecDot(isPulsing = true, size = 9.dp)
                            Text(
                                text = "KAYDEDİLİYOR · ${PhoneUtils.formatDuration(recordingSeconds)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                ContactAvatar(
                    name = matchedContact?.name ?: callState.callerName,
                    isSaved = matchedContact != null,
                    avatarColorHex = matchedContact?.avatarColorHex ?: "#0A7E64",
                    size = 96.dp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.displayMedium.copy(color = Color.White),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                ContactStatusBadge(isSaved = matchedContact != null)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                )
            }

            // Optional DTMF keypad
            AnimatedVisibility(visible = showKeypad) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                        listOf('*', '0', '#')
                    ).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            row.forEach { d ->
                                Surface(
                                    onClick = { TelecomCallManager.playDtmf(d) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.size(58.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = d.toString(),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Call controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (callState.phase != TelecomCallPhase.RINGING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallToggleTile(
                            icon = if (callState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (callState.isMuted) "Ses Aç" else "Sessiz",
                            active = callState.isMuted,
                            onClick = { TelecomCallManager.toggleMute() }
                        )
                        InCallToggleTile(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Hoparlör",
                            active = callState.isSpeakerOn,
                            onClick = { TelecomCallManager.toggleSpeaker() }
                        )
                        InCallToggleTile(
                            icon = if (callState.phase == TelecomCallPhase.HOLDING) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            label = if (callState.phase == TelecomCallPhase.HOLDING) "Devam" else "Beklet",
                            active = callState.phase == TelecomCallPhase.HOLDING,
                            onClick = { TelecomCallManager.toggleHold() }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallToggleTile(
                            icon = if (callState.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            label = if (callState.isRecording) "Kaydı Bitir" else "Kaydet",
                            active = callState.isRecording,
                            activeColor = CoralRec,
                            onClick = {
                                if (callState.isRecording) onStopRecord() else onStartRecord()
                            }
                        )
                        InCallToggleTile(
                            icon = Icons.Filled.Dialpad,
                            label = "Tuşlar",
                            active = showKeypad,
                            onClick = { showKeypad = !showKeypad }
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                    Surface(
                        onClick = { TelecomCallManager.disconnect() },
                        shape = CircleShape,
                        color = CoralRec,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incall_hangup_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "Aramayı kapat",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = { TelecomCallManager.reject() },
                            shape = CircleShape,
                            color = CoralRec,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("incall_reject_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "Reddet",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { TelecomCallManager.answer() },
                            shape = CircleShape,
                            color = EmeraldPrimaryDark,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("incall_answer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "Cevapla",
                                    tint = BannerDeepCanvas,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InCallToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = EmeraldPrimaryDark,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) activeColor else Color.White.copy(alpha = 0.14f),
            modifier = Modifier.size(62.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.sp
            )
        )
    }
}
