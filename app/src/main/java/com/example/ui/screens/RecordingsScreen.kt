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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.audio.PlaybackState
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity
import com.example.data.model.RecordingFilter
import com.example.data.util.PhoneUtils
import com.example.ui.components.ContactStatusBadge
import com.example.ui.components.EmptyIllustratedState
import com.example.ui.components.WaveformBarView
import com.example.ui.theme.CoralRec
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.CallStats

@Composable
fun RecordingsScreen(
    recordings: List<CallRecordEntity>,
    contactsById: Map<Long, ContactEntity>,
    stats: CallStats,
    query: String,
    activeFilter: RecordingFilter,
    playbackState: PlaybackState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (RecordingFilter) -> Unit,
    onRecordingClick: (CallRecordEntity) -> Unit,
    onTogglePlay: (CallRecordEntity) -> Unit,
    onShare: (CallRecordEntity) -> Unit,
    onDelete: (CallRecordEntity) -> Unit,
    onStartQuickRecord: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.recordings_title),
                    style = MaterialTheme.typography.displayMedium
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("recordings_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.action_settings)
                    )
                }
            }
        }

        // Summary storage strip
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.recordings_summary_count, stats.recordedCalls),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${PhoneUtils.formatDuration(stats.totalRecordingSeconds)} · ${PhoneUtils.formatFileSize(stats.totalRecordingBytes)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.recordings_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear_search))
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
                    .testTag("recordings_search_input")
            )
        }

        // Filter Chips
        item {
            val filters = listOf(
                RecordingFilter.ALL to R.string.filter_all,
                RecordingFilter.SAVED to R.string.filter_saved,
                RecordingFilter.UNSAVED to R.string.filter_unsaved,
                RecordingFilter.STARRED to R.string.filter_starred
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
                        modifier = Modifier.testTag("recordings_filter_${filter.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (recordings.isEmpty()) {
            item {
                EmptyIllustratedState(
                    title = stringResource(
                        if (stats.recordedCalls == 0) R.string.empty_recordings_title else R.string.empty_filter_title
                    ),
                    subtitle = stringResource(
                        if (stats.recordedCalls == 0) R.string.empty_recordings_subtitle else R.string.empty_filter_subtitle
                    ),
                    actionLabel = if (stats.recordedCalls == 0) stringResource(R.string.action_quick_record) else null,
                    actionTestTag = "recordings_empty_cta",
                    onAction = if (stats.recordedCalls == 0) onStartQuickRecord else null
                )
            }
        } else {
            items(recordings, key = { it.id }) { call ->
                val contact = call.contactId?.let { contactsById[it] }
                val isCurrent = playbackState.activeCallId == call.id
                val progress = if (isCurrent && playbackState.durationMs > 0) {
                    (playbackState.positionMs.toFloat() / playbackState.durationMs).coerceIn(0f, 1f)
                } else 0f

                RecordingCard(
                    call = call,
                    contact = contact,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    progress = progress,
                    onClick = { onRecordingClick(call) },
                    onTogglePlay = { onTogglePlay(call) },
                    onShare = { onShare(call) },
                    onDelete = { onDelete(call) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun RecordingCard(
    call: CallRecordEntity,
    contact: ContactEntity?,
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when {
        call.isQuickMemo -> call.note.takeIf { it.isNotBlank() } ?: stringResource(R.string.rec_quick_memo_title)
        contact != null -> contact.name
        !call.contactNameSnapshot.isNullOrBlank() -> call.contactNameSnapshot
        else -> PhoneUtils.formatDisplayNumber(call.phoneNumber)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("recording_card_${call.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiaryContainer
                        )
                        .clickable(onClick = onTogglePlay)
                        .testTag("recording_play_${call.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.cd_pause_recording else R.string.cd_play_recording
                        ),
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else CoralRec,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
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
                    Text(
                        text = "${PhoneUtils.formatRelativeTimestamp(call.timestamp)} · ${PhoneUtils.formatFileSize(call.recordingSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                if (!call.isQuickMemo) {
                    ContactStatusBadge(isSaved = call.isSavedContact)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Captured waveform preview + duration
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                WaveformBarView(
                    samples = call.parsedWaveform(),
                    progress = progress,
                    activeColor = MaterialTheme.colorScheme.primary,
                    inactiveColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = PhoneUtils.formatDuration(call.durationSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            if (call.note.isNotBlank() && !call.isQuickMemo) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = call.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("recording_share_${call.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.action_share),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("recording_delete_${call.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
