package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioQuality
import com.example.data.model.RecordingPreferences
import com.example.data.system.SystemPermissionsStatus
import com.example.data.util.PhoneUtils
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.CallStats

@Composable
fun SettingsScreen(
    preferences: RecordingPreferences,
    permissionsStatus: SystemPermissionsStatus,
    stats: CallStats,
    onRequestDefaultDialer: () -> Unit,
    onRequestAllPermissions: () -> Unit,
    onAutoAllChange: (Boolean) -> Unit,
    onAutoSavedChange: (Boolean) -> Unit,
    onAutoUnsavedChange: (Boolean) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onClearAllRecordings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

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
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                // System Dialer & Permissions Hub
                SectionHeader("Sistem Arama ve İzinler")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PermissionStatusLine("Varsayılan Arama Uygulaması", permissionsStatus.isDefaultDialer)
                        PermissionStatusLine("Arama Kaydı (Kayıtlı / Kayıtsız)", permissionsStatus.hasReadCallLog)
                        PermissionStatusLine("Doğrudan Arama ve Çağrı Algılama", permissionsStatus.hasCallPhone && permissionsStatus.hasReadPhoneState)
                        PermissionStatusLine("Telefon Rehberi Eşitleme", permissionsStatus.hasReadContacts)
                        PermissionStatusLine("Mikrofon Ses Kaydı", permissionsStatus.hasRecordAudio)
                        PermissionStatusLine("Kayıt Bildirimleri", permissionsStatus.hasPostNotifications)

                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!permissionsStatus.isDefaultDialer) {
                                Button(
                                    onClick = onRequestDefaultDialer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_set_default_dialer_button")
                                ) {
                                    Icon(Icons.Filled.PhoneInTalk, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Varsayılan Yap")
                                }
                            }
                            if (!permissionsStatus.allCoreGranted || !permissionsStatus.hasPostNotifications) {
                                OutlinedButton(
                                    onClick = onRequestAllPermissions,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_grant_all_perms_button")
                                ) {
                                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("İzinleri Ver")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Auto Record Rules Section
                SectionHeader(stringResource(R.string.settings_section_auto))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column {
                        SwitchSettingRow(
                            title = stringResource(R.string.settings_auto_all_title),
                            description = stringResource(R.string.settings_auto_all_desc),
                            checked = preferences.autoRecordAll,
                            enabled = true,
                            testTag = "settings_switch_all",
                            onCheckedChange = onAutoAllChange
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SwitchSettingRow(
                            title = stringResource(R.string.settings_auto_saved_title),
                            description = stringResource(R.string.settings_auto_saved_desc),
                            checked = preferences.autoRecordSaved,
                            enabled = preferences.autoRecordAll,
                            testTag = "settings_switch_saved",
                            onCheckedChange = onAutoSavedChange
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SwitchSettingRow(
                            title = stringResource(R.string.settings_auto_unsaved_title),
                            description = stringResource(R.string.settings_auto_unsaved_desc),
                            checked = preferences.autoRecordUnsaved,
                            enabled = preferences.autoRecordAll,
                            testTag = "settings_switch_unsaved",
                            onCheckedChange = onAutoUnsavedChange
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Audio Quality Section
                SectionHeader(stringResource(R.string.settings_section_audio))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column {
                        QualityRow(
                            title = stringResource(R.string.settings_quality_standard),
                            description = stringResource(R.string.settings_quality_standard_desc),
                            selected = preferences.audioQuality == AudioQuality.STANDARD,
                            testTag = "settings_quality_standard",
                            onClick = { onQualityChange(AudioQuality.STANDARD) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        QualityRow(
                            title = stringResource(R.string.settings_quality_high),
                            description = stringResource(R.string.settings_quality_high_desc),
                            selected = preferences.audioQuality == AudioQuality.HIGH,
                            testTag = "settings_quality_high",
                            onClick = { onQualityChange(AudioQuality.HIGH) }
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Storage & Privacy Section
                SectionHeader(stringResource(R.string.settings_section_storage))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_storage_label),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${stats.recordedCalls} kayıt · ${PhoneUtils.formatDuration(stats.totalRecordingSeconds)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Text(
                                text = PhoneUtils.formatFileSize(stats.totalRecordingBytes),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        if (stats.recordedCalls > 0) {
                            Spacer(Modifier.height(12.dp))
                            TextButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.testTag("settings_clear_recordings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_clear_all),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Aramalar, varsayılan arama uygulaması olarak ayarlandığında gelen ve giden aramaları uygulama içinden yönetir, sistem arama geçmişini eşitler ve desteklenen cihazlarda kayıtları cihazınızın özel depolama alanında saklar. Üretici ve Android sürümü kısıtlamaları nedeniyle telefon görüşmesi ses kaydı her cihazda desteklenmeyebilir; en iyi sonuç için hoparlör önerilir.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_clear_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllRecordings()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(
            color = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
private fun SwitchSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                )
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun QualityRow(
    title: String,
    description: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun PermissionStatusLine(
    label: String,
    granted: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
            contentDescription = if (granted) "Etkin" else "İzin gerekli",
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
    }
}
