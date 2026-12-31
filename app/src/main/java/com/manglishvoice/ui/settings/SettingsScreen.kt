package com.manglishvoice.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.manglishvoice.AppConfig
import com.manglishvoice.R
import com.manglishvoice.data.preferences.KeyboardHeight
import com.manglishvoice.domain.model.SetupStatus
import com.manglishvoice.speech.OfflineModelState
import com.manglishvoice.speech.RecognitionMode
import com.manglishvoice.ui.navigation.SetupStep
import com.manglishvoice.ui.theme.ManglishVoiceTheme

/**
 * Settings screen for Manglish Voice.
 * Setup items link directly to live onboarding screens; completed speech preferences are wired
 * live via [com.manglishvoice.data.preferences.AppPreferences].
 */
@Composable
fun SettingsScreen(
    setupStatus: SetupStatus,
    appVersion: String,
    suggestionsEnabled: Boolean,
    doubleSpacePeriodEnabled: Boolean,
    hapticFeedbackEnabled: Boolean,
    keypressSoundEnabled: Boolean,
    numberRowEnabled: Boolean,
    keyboardHeight: KeyboardHeight,
    personalWords: List<String>,
    autoCorrectionEnabled: Boolean,
    recognitionMode: RecognitionMode,
    offlineModelState: OfflineModelState,
    historyEnabled: Boolean,
    onSuggestionsEnabledChanged: (Boolean) -> Unit,
    onDoubleSpacePeriodChanged: (Boolean) -> Unit,
    onHapticFeedbackChanged: (Boolean) -> Unit,
    onKeypressSoundChanged: (Boolean) -> Unit,
    onNumberRowChanged: (Boolean) -> Unit,
    onKeyboardHeightChanged: (KeyboardHeight) -> Unit,
    onAddPersonalWord: (String) -> Unit,
    onRemovePersonalWord: (String) -> Unit,
    onAutoCorrectionChanged: (Boolean) -> Unit,
    onRecognitionModeChanged: (RecognitionMode) -> Unit,
    onDownloadOfflineModel: () -> Unit,
    onDeleteOfflineModel: () -> Unit,
    onHistoryEnabledChanged: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSetupStep: (SetupStep) -> Unit,
    modifier: Modifier = Modifier
) {
    var showModeDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showPersonalDictDialog by remember { mutableStateOf(false) }
    var showHeightDialog by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        SectionHeader(stringResource(R.string.settings_section_setup))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SetupActionRow(
                    title = stringResource(R.string.setup_checklist_enable),
                    status = stringResource(
                        if (setupStatus.isKeyboardEnabled) R.string.status_enabled else R.string.status_not_enabled
                    ),
                    isComplete = setupStatus.isKeyboardEnabled,
                    onClick = { onOpenSetupStep(SetupStep.ENABLE_KEYBOARD) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SetupActionRow(
                    title = stringResource(R.string.setup_checklist_select),
                    status = stringResource(
                        if (setupStatus.isKeyboardSelected) R.string.status_selected else R.string.status_not_selected
                    ),
                    isComplete = setupStatus.isKeyboardSelected,
                    onClick = { onOpenSetupStep(SetupStep.SELECT_KEYBOARD) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SetupActionRow(
                    title = stringResource(R.string.setup_checklist_mic),
                    status = stringResource(
                        if (setupStatus.isMicPermissionGranted) R.string.status_granted else R.string.status_not_granted
                    ),
                    isComplete = setupStatus.isMicPermissionGranted,
                    onClick = { onOpenSetupStep(SetupStep.MIC_PERMISSION) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionHeader(stringResource(R.string.settings_section_speech))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                LiveSwitchRow(
                    title = stringResource(R.string.settings_suggestions_title),
                    description = stringResource(R.string.settings_suggestions_desc),
                    checked = suggestionsEnabled,
                    onCheckedChange = onSuggestionsEnabledChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveSwitchRow(
                    title = stringResource(R.string.settings_double_space_title),
                    description = stringResource(R.string.settings_double_space_desc),
                    checked = doubleSpacePeriodEnabled,
                    onCheckedChange = onDoubleSpacePeriodChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveSwitchRow(
                    title = stringResource(R.string.settings_haptic_title),
                    description = stringResource(R.string.settings_haptic_desc),
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = onHapticFeedbackChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveSwitchRow(
                    title = stringResource(R.string.settings_sound_title),
                    description = stringResource(R.string.settings_sound_desc),
                    checked = keypressSoundEnabled,
                    onCheckedChange = onKeypressSoundChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveSwitchRow(
                    title = stringResource(R.string.settings_number_row_title),
                    description = stringResource(R.string.settings_number_row_desc),
                    checked = numberRowEnabled,
                    onCheckedChange = onNumberRowChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveModeRow(
                    title = stringResource(R.string.settings_height_title),
                    description = "${keyboardHeight.keyRowDp}dp key height",
                    selectedLabel = stringResource(keyboardHeight.labelRes()),
                    onClick = { showHeightDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPersonalDictDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_personal_dict_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_personal_dict_desc,
                                personalWords.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.settings_personal_dict_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveSwitchRow(
                    title = stringResource(R.string.settings_correction_title),
                    description = stringResource(R.string.settings_correction_desc),
                    checked = autoCorrectionEnabled,
                    onCheckedChange = onAutoCorrectionChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                LiveModeRow(
                    title = stringResource(R.string.settings_mode_title),
                    description = stringResource(
                        when (recognitionMode) {
                            RecognitionMode.AUTO -> R.string.settings_mode_auto_desc
                            RecognitionMode.ONLINE -> R.string.settings_mode_online_desc
                            RecognitionMode.OFFLINE -> R.string.settings_mode_offline_desc
                        }
                    ),
                    selectedLabel = stringResource(recognitionMode.labelRes()),
                    onClick = { showModeDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                OfflineModelRow(
                    state = offlineModelState,
                    onDownload = onDownloadOfflineModel,
                    onDelete = onDeleteOfflineModel
                )
            }
        }

        if (showModeDialog) {
            RecognitionModeDialog(
                selectedMode = recognitionMode,
                onSelect = { mode ->
                    onRecognitionModeChanged(mode)
                    showModeDialog = false
                },
                onDismiss = { showModeDialog = false }
            )
        }

        if (showPersonalDictDialog) {
            PersonalDictionaryDialog(
                words = personalWords,
                onAddWord = onAddPersonalWord,
                onRemoveWord = onRemovePersonalWord,
                onDismiss = { showPersonalDictDialog = false }
            )
        }

        if (showHeightDialog) {
            AlertDialog(
                onDismissRequest = { showHeightDialog = false },
                title = { Text(stringResource(R.string.settings_height_title)) },
                text = {
                    Column {
                        KeyboardHeight.entries.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onKeyboardHeightChanged(preset)
                                        showHeightDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = preset == keyboardHeight,
                                    onClick = {
                                        onKeyboardHeightChanged(preset)
                                        showHeightDialog = false
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(preset.labelRes())} (${preset.keyRowDp}dp)",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showHeightDialog = false }) {
                        Text(stringResource(R.string.settings_dialog_close))
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionHeader(stringResource(R.string.settings_section_privacy))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                LiveSwitchRow(
                    title = stringResource(R.string.settings_history_toggle_title),
                    description = stringResource(R.string.settings_history_toggle_desc),
                    checked = historyEnabled,
                    onCheckedChange = onHistoryEnabledChanged
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showClearHistoryDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_clear_history_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_history_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.settings_clear_history_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_privacy_summary_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_summary_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionHeader(stringResource(R.string.settings_section_about))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                AboutRow(
                    label = stringResource(R.string.settings_about_version),
                    value = appVersion
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    label = stringResource(R.string.settings_about_package),
                    value = AppConfig.PACKAGE_NAME
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    label = stringResource(R.string.settings_about_locale),
                    value = AppConfig.MALAYALAM_LOCALE
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.history_clear_dialog_title)) },
            text = { Text(stringResource(R.string.history_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text(stringResource(R.string.history_clear_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.history_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SetupActionRow(
    title: String,
    status: String,
    isComplete: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isComplete) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_open_step),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LiveSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun LiveModeRow(
    title: String,
    description: String,
    selectedLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                PhaseTag(selectedLabel)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecognitionModeDialog(
    selectedMode: RecognitionMode,
    onSelect: (RecognitionMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_mode_title)) },
        text = {
            Column {
                RecognitionMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == selectedMode,
                            onClick = { onSelect(mode) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(mode.labelRes()),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(
                                    when (mode) {
                                        RecognitionMode.AUTO -> R.string.settings_mode_auto_desc
                                        RecognitionMode.ONLINE -> R.string.settings_mode_online_desc
                                        RecognitionMode.OFFLINE -> R.string.settings_mode_offline_desc
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_close))
            }
        }
    )
}

private fun RecognitionMode.labelRes(): Int = when (this) {
    RecognitionMode.AUTO -> R.string.settings_mode_auto
    RecognitionMode.ONLINE -> R.string.settings_mode_online
    RecognitionMode.OFFLINE -> R.string.settings_mode_offline
}

@Composable
private fun PhaseTag(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OfflineModelRow(
    state: OfflineModelState,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_offline_model_title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                val description = when (state) {
                    OfflineModelState.NotInstalled ->
                        stringResource(R.string.settings_offline_model_not_installed)
                    is OfflineModelState.Downloading ->
                        "${state.label} (${(state.progress * 100).toInt()}%)"
                    is OfflineModelState.Installed ->
                        stringResource(R.string.settings_offline_model_installed, state.sizeMb)
                    is OfflineModelState.Error -> state.message
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state is OfflineModelState.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            when (state) {
                OfflineModelState.NotInstalled -> {
                    TextButton(onClick = onDownload) {
                        Text(stringResource(R.string.settings_offline_model_download))
                    }
                }
                is OfflineModelState.Installed -> {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.settings_offline_model_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is OfflineModelState.Error -> {
                    TextButton(onClick = onDownload) {
                        Text(stringResource(R.string.settings_offline_model_retry))
                    }
                }
                is OfflineModelState.Downloading -> Unit
            }
        }
        if (state is OfflineModelState.Downloading) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PersonalDictionaryDialog(
    words: List<String>,
    onAddWord: (String) -> Unit,
    onRemoveWord: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_personal_dict_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.settings_personal_dict_hint),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (words.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_personal_dict_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    words.take(12).forEach { word ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveWord(word) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(
                                        R.string.settings_personal_dict_remove,
                                        word
                                    ),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_close))
            }
        },
        confirmButton = {
            TextButton(
                enabled = draft.trim().isNotEmpty(),
                onClick = {
                    val trimmed = draft.trim()
                    if (trimmed.isNotEmpty()) {
                        onAddWord(trimmed)
                        draft = ""
                    }
                }
            ) {
                Text(stringResource(R.string.settings_personal_dict_add))
            }
        }
    )
}

private fun KeyboardHeight.labelRes(): Int = when (this) {
    KeyboardHeight.COMPACT -> R.string.settings_height_compact
    KeyboardHeight.STANDARD -> R.string.settings_height_standard
    KeyboardHeight.TALL -> R.string.settings_height_tall
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    ManglishVoiceTheme {
        SettingsScreen(
            setupStatus = SetupStatus(isMicPermissionGranted = true),
            appVersion = "0.3.0",
            suggestionsEnabled = true,
            doubleSpacePeriodEnabled = true,
            hapticFeedbackEnabled = true,
            keypressSoundEnabled = false,
            numberRowEnabled = false,
            keyboardHeight = KeyboardHeight.STANDARD,
            personalWords = listOf("Kozhikode", "Eda"),
            autoCorrectionEnabled = true,
            recognitionMode = RecognitionMode.AUTO,
            offlineModelState = OfflineModelState.NotInstalled,
            historyEnabled = true,
            onSuggestionsEnabledChanged = {},
            onDoubleSpacePeriodChanged = {},
            onHapticFeedbackChanged = {},
            onKeypressSoundChanged = {},
            onNumberRowChanged = {},
            onKeyboardHeightChanged = {},
            onAddPersonalWord = {},
            onRemovePersonalWord = {},
            onAutoCorrectionChanged = {},
            onRecognitionModeChanged = {},
            onDownloadOfflineModel = {},
            onDeleteOfflineModel = {},
            onHistoryEnabledChanged = {},
            onClearHistory = {},
            onOpenSetupStep = {}
        )
    }
}
