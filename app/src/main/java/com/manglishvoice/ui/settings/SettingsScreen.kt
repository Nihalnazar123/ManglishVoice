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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.manglishvoice.AppConfig
import com.manglishvoice.R
import com.manglishvoice.domain.model.SetupStatus
import com.manglishvoice.ui.navigation.SetupStep
import com.manglishvoice.ui.theme.ManglishVoiceTheme

/**
 * Settings screen skeleton for Phase 2.
 * Setup items link directly to live onboarding screens; future preferences are clearly marked
 * with their target phase and disabled until DataStore/Room/speech engines are implemented.
 */
@Composable
fun SettingsScreen(
    setupStatus: SetupStatus,
    appVersion: String,
    onOpenSetupStep: (SetupStep) -> Unit,
    modifier: Modifier = Modifier
) {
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
                PlannedSwitchRow(
                    title = stringResource(R.string.settings_correction_title),
                    description = stringResource(R.string.settings_correction_desc),
                    phaseBadge = stringResource(R.string.settings_badge_phase, 8)
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                PlannedInfoRow(
                    title = stringResource(R.string.settings_mode_title),
                    description = stringResource(R.string.settings_mode_desc),
                    phaseBadge = stringResource(R.string.settings_badge_phase, 9)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionHeader(stringResource(R.string.settings_section_privacy))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                PlannedSwitchRow(
                    title = stringResource(R.string.settings_history_toggle_title),
                    description = stringResource(R.string.settings_history_toggle_desc),
                    phaseBadge = stringResource(R.string.settings_badge_phase, 11)
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                PlannedInfoRow(
                    title = stringResource(R.string.settings_clear_history_title),
                    description = stringResource(R.string.settings_clear_history_desc),
                    phaseBadge = stringResource(R.string.settings_badge_phase, 11)
                )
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
private fun PlannedSwitchRow(
    title: String,
    description: String,
    phaseBadge: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    modifier = Modifier.weight(1f, fill = false)
                )
                PhaseTag(phaseBadge)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = false,
            onCheckedChange = null,
            enabled = false
        )
    }
}

@Composable
private fun PlannedInfoRow(
    title: String,
    description: String,
    phaseBadge: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            PhaseTag(phaseBadge)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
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

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    ManglishVoiceTheme {
        SettingsScreen(
            setupStatus = SetupStatus(isMicPermissionGranted = true),
            appVersion = "0.1.0",
            onOpenSetupStep = {}
        )
    }
}
