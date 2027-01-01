package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.audio.PlaybackState
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity
import com.example.data.system.SystemPermissionsStatus
import com.example.data.util.PhoneUtils
import com.example.ui.components.ContactAvatar
import com.example.ui.components.ContactStatusBadge
import com.example.ui.components.EmptyIllustratedState
import com.example.ui.components.RecordedPillBadge
import com.example.ui.theme.BannerDeepCanvas
import com.example.ui.theme.CoralRec
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.CallStats

@Composable
fun RecentsScreen(
    calls: List<CallRecordEntity>,
    contactsById: Map<Long, ContactEntity>,
    stats: CallStats,
    permissionsStatus: SystemPermissionsStatus,
    query: String,
    activeFilter: CallFilter,
    playbackState: PlaybackState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (CallFilter) -> Unit,
    onCallClick: (CallRecordEntity) -> Unit,
    onQuickDial: (String) -> Unit,
    onTogglePlay: (CallRecordEntity) -> Unit,
    onSyncSystemCalls: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestAllPermissions: () -> Unit,
    onOpenDialpad: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasAnyData = stats.totalCalls > 0
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_calls_banner)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.recents_title),
                    style = MaterialTheme.typography.displayMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSyncSystemCalls,
                        modifier = Modifier.testTag("recents_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = "Sistem aramalarını eşitle",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("recents_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings)
                        )
                    }
                }
            }
        }

        // System Dialer / Call Log Setup Card if missing
        if (!permissionsStatus.isDefaultDialer || !permissionsStatus.allCoreGranted) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, CoralRec.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Tüm aramaları otomatik yakalayın",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Sistem arama geçmişini okumak ve gelen/giden her aramayı kaydetmek için uygulamayı varsayılan yapın ve izinleri verin.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!permissionsStatus.isDefaultDialer) {
                                Button(
                                    onClick = onRequestDefaultDialer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PhoneInTalk, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Varsayılan Yap")
                                }
                            }
                            if (!permissionsStatus.allCoreGranted) {
                                OutlinedButton(
                                    onClick = onRequestAllPermissions,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("İzinleri Ver")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Atmospheric Hero Stats Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(142.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(BannerDeepCanvas)
            ) {
                AsyncImage(
                    model = R.drawable.img_calls_banner,
                    contentDescription = stringResource(R.string.cd_banner_art),
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    BannerDeepCanvas.copy(alpha = 0.88f),
                                    BannerDeepCanvas.copy(alpha = 0.35f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.recents_banner_title),
                            style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.recents_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BannerStat(label = stringResource(R.string.stat_total), value = stats.totalCalls.toString())
                        BannerStat(label = stringResource(R.string.stat_saved), value = stats.savedCalls.toString())
                        BannerStat(label = stringResource(R.string.stat_unsaved), value = stats.unsavedCalls.toString())
                        BannerStat(label = stringResource(R.string.stat_recorded), value = stats.recordedCalls.toString())
                    }
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.recents_search_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("recents_search_input")
            )
        }

        // Filter chips
        item {
            val filters = listOf(
                CallFilter.ALL to R.string.filter_all,
                CallFilter.SAVED to R.string.filter_saved,
                CallFilter.UNSAVED to R.string.filter_unsaved,
                CallFilter.RECORDED to R.string.filter_recorded,
                CallFilter.STARRED to R.string.filter_starred
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { (filter, labelRes) ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(stringResource(labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("recents_filter_${filter.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (calls.isEmpty()) {
            item {
                EmptyIllustratedState(
                    title = stringResource(
                        if (!hasAnyData) R.string.empty_recents_title else R.string.empty_filter_title
                    ),
                    subtitle = stringResource(
                        if (!hasAnyData) R.string.empty_recents_subtitle else R.string.empty_filter_subtitle
                    ),
                    actionLabel = if (!hasAnyData) stringResource(R.string.nav_dialpad) else null,
                    actionTestTag = "recents_empty_cta",
                    onAction = if (!hasAnyData) onOpenDialpad else null
                )
            }
        } else {
            items(calls, key = { it.id }) { call ->
                val contact = call.contactId?.let { contactsById[it] }
                val isPlaying = playbackState.activeCallId == call.id && playbackState.isPlaying
                CallRowCard(
                    call = call,
                    contact = contact,
                    isPlaying = isPlaying,
                    onClick = { onCallClick(call) },
                    onTogglePlay = { onTogglePlay(call) },
                    onDial = { onQuickDial(call.phoneNumber) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun BannerStat(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MonoFontFamily,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
private fun CallRowCard(
    call: CallRecordEntity,
    contact: ContactEntity?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayTitle = when {
        call.isQuickMemo -> call.note.takeIf { it.isNotBlank() } ?: stringResource(R.string.rec_quick_memo_title)
        contact != null -> contact.name
        !call.contactNameSnapshot.isNullOrBlank() -> call.contactNameSnapshot
        else -> PhoneUtils.formatDisplayNumber(call.phoneNumber)
    }

    val (dirIcon, dirTint) = when (call.direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade to MaterialTheme.colorScheme.primary
        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived to MaterialTheme.colorScheme.secondary
        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed to CoralRec
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("call_row_${call.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (call.isQuickMemo) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.rec_quick_memo_title),
                        tint = CoralRec,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                ContactAvatar(
                    name = contact?.name ?: call.contactNameSnapshot,
                    isSaved = call.isSavedContact,
                    avatarColorHex = contact?.avatarColorHex ?: "#0A7E64",
                    size = 46.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (call.direction == CallDirection.MISSED) CoralRec
                            else MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (call.isStarred) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFE5A00D),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!call.isQuickMemo) {
                        Icon(
                            imageVector = dirIcon,
                            contentDescription = null,
                            tint = dirTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = PhoneUtils.formatRelativeTimestamp(call.timestamp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!call.isQuickMemo) {
                        ContactStatusBadge(isSaved = call.isSavedContact)
                    }
                    if (call.hasRecording) {
                        RecordedPillBadge(durationSeconds = call.durationSeconds)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (call.hasRecording) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("call_play_${call.id}")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.cd_pause_recording else R.string.cd_play_recording
                            ),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (!call.isQuickMemo) {
                    IconButton(
                        onClick = onDial,
                        modifier = Modifier.testTag("call_dial_${call.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = stringResource(R.string.cd_call_number),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
