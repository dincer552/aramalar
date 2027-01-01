package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ContactEntity
import com.example.data.model.RecordingPreferences
import com.example.data.util.PhoneUtils
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactStatusBadge
import com.example.ui.components.PulsingRecDot
import com.example.ui.theme.CoralRec
import com.example.ui.theme.MonoFontFamily

private data class DialKey(val digit: String, val letters: String, val longPressDigit: String? = null)

private val dialRows = listOf(
    listOf(DialKey("1", ""), DialKey("2", "ABC"), DialKey("3", "DEF")),
    listOf(DialKey("4", "GHI"), DialKey("5", "JKL"), DialKey("6", "MNO")),
    listOf(DialKey("7", "PQRS"), DialKey("8", "TUV"), DialKey("9", "WXYZ")),
    listOf(DialKey("*", ""), DialKey("0", "+", "+"), DialKey("#", ""))
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadScreen(
    dialInput: String,
    matchedContact: ContactEntity?,
    preferences: RecordingPreferences,
    onAppendDigit: (String) -> Unit,
    onDeleteDigit: () -> Unit,
    onClearInput: () -> Unit,
    onCallAndRecord: (String) -> Unit,
    onQuickRecord: () -> Unit,
    onAddContact: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val autoBadgeRes = when {
        !preferences.autoRecordAll -> R.string.badge_auto_record_off
        preferences.autoRecordSaved && preferences.autoRecordUnsaved -> R.string.badge_auto_record_all
        preferences.autoRecordSaved -> R.string.badge_auto_record_saved
        preferences.autoRecordUnsaved -> R.string.badge_auto_record_unsaved
        else -> R.string.badge_auto_record_off
    }
    val willAutoRecord = preferences.shouldRecordCall(
        isSaved = matchedContact != null,
        contactAutoRecord = matchedContact?.autoRecord ?: true
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val compactHeight = maxHeight < 680.dp
        val keySize = if (compactHeight) 64.dp else 74.dp
        val rowSpacing = if (compactHeight) 10.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Auto-Record status pill + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(999.dp),
                    color = if (preferences.autoRecordAll && (preferences.autoRecordSaved || preferences.autoRecordUnsaved)) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .testTag("dialpad_auto_record_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (preferences.autoRecordAll && (preferences.autoRecordSaved || preferences.autoRecordUnsaved)) {
                            PulsingRecDot(isPulsing = true, size = 8.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.FiberManualRecord,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(8.dp)
                            )
                        }
                        Text(
                            text = stringResource(autoBadgeRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dialpad_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.action_settings)
                    )
                }
            }

            Spacer(Modifier.height(if (compactHeight) 14.dp else 28.dp))

            // Number display card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compactHeight) 96.dp else 118.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (dialInput.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dialpad_hint),
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.dialpad_sub_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = PhoneUtils.formatDisplayNumber(dialInput),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = when {
                                dialInput.length <= 11 -> 34.sp
                                dialInput.length <= 15 -> 27.sp
                                else -> 22.sp
                            },
                            letterSpacing = 0.5.sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialpad_number_display")
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                        if (matchedContact != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ContactAvatar(
                                        name = matchedContact.name,
                                        isSaved = true,
                                        avatarColorHex = matchedContact.avatarColorHex,
                                        size = 24.dp
                                    )
                                    Text(
                                        text = matchedContact.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    ContactStatusBadge(isSaved = true)
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContactStatusBadge(isSaved = false)
                                Text(
                                    text = stringResource(
                                        if (willAutoRecord) R.string.dialpad_unsaved_match
                                        else R.string.dialpad_unsaved_no_rec
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (compactHeight) 14.dp else 24.dp))

            // Dialpad 3x4 Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(rowSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                dialRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .size(keySize)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        interactionSource = interaction,
                                        indication = ripple(),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAppendDigit(key.digit)
                                        },
                                        onLongClick = key.longPressDigit?.let { lp ->
                                            {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onAppendDigit(lp)
                                            }
                                        }
                                    )
                                    .testTag("dial_key_${key.digit}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = key.digit,
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = if (compactHeight) 24.sp else 28.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    if (key.letters.isNotEmpty()) {
                                        Text(
                                            text = key.letters,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 1.1.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (compactHeight) 18.dp else 28.dp))

            // Primary action bar: Add Contact / Call & Record / Backspace or Quick Record
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Left slot: Add Contact (if unsaved number entered) OR Quick Voice Record
                if (dialInput.isNotBlank() && matchedContact == null) {
                    Surface(
                        onClick = { onAddContact(dialInput) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("dialpad_add_contact_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = stringResource(R.string.action_save_contact),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onQuickRecord,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("dialpad_quick_record_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.action_quick_record),
                                tint = CoralRec,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Center hero Call & Record button
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (dialInput.isNotBlank()) {
                            onCallAndRecord(dialInput)
                        } else {
                            onQuickRecord()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(64.dp)
                        .widthIn(min = 148.dp)
                        .testTag("dialpad_call_button")
                ) {
                    Icon(
                        imageVector = if (dialInput.isNotBlank()) Icons.Filled.Call else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            when {
                                dialInput.isBlank() -> R.string.action_quick_record
                                willAutoRecord -> R.string.action_call_and_record
                                else -> R.string.action_call
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // Right slot: Backspace (when input entered) or invisible balanced spacer
                if (dialInput.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .combinedClickable(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDeleteDigit()
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClearInput()
                                }
                            )
                            .testTag("dialpad_backspace_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.action_delete_digit),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(56.dp))
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
