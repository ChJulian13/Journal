package com.chjulian.journal.feature.settings.ui

import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacySecuritySettingsSection(
    config: SecurityConfig,
    onRequestSetupPin: () -> Unit,
    onDisableAppLock: () -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onAutoLockTimeoutChange: (AutoLockTimeout) -> Unit,
    onFlagSecureToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var showDisableConfirm by remember { mutableStateOf(false) }

    if (showDisableConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.settings_pin_disable_title),
            message = stringResource(StringsR.string.settings_pin_disable_message),
            confirmLabel = stringResource(StringsR.string.settings_pin_disable_confirm),
            isDestructive = true,
            onConfirm = {
                showDisableConfirm = false
                onDisableAppLock()
            },
            onDismiss = { showDisableConfirm = false },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsMasterSwitchBanner(
            title = stringResource(StringsR.string.settings_pin_lock_title),
            checked = config.appLockEnabled,
            onCheckedChange = { enabled ->
                if (enabled) onRequestSetupPin() else showDisableConfirm = true
            },
        )

        SettingsSectionDescription(
            text = stringResource(StringsR.string.settings_security_description),
        )

        if (config.appLockEnabled) {
            val lockGroupCount = if (biometricSupported) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
                SegmentedListRow(
                    index = 0,
                    count = lockGroupCount,
                    title = stringResource(StringsR.string.settings_pin_change_title),
                    subtitle = stringResource(StringsR.string.settings_pin_change_subtitle),
                    leadingIcon = Icons.Rounded.Key,
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = onRequestSetupPin,
                )

                if (biometricSupported) {
                    SettingsSegmentedSwitchRow(
                        index = 1,
                        count = lockGroupCount,
                        leadingIcon = Icons.Rounded.Fingerprint,
                        title = stringResource(StringsR.string.settings_biometric_title),
                        subtitle = stringResource(StringsR.string.settings_biometric_subtitle),
                        checked = config.biometricEnabled,
                        onCheckedChange = onBiometricToggle,
                    )
                }
            }

            Surface(
                shape = SegmentedListDefaults.CardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(StringsR.string.settings_auto_lock_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AutoLockTimeout.entries.forEach { timeout ->
                            ExpressiveTagChip(
                                label = timeout.localizedLabel(),
                                selected = config.autoLockTimeout == timeout,
                                onClick = { onAutoLockTimeoutChange(timeout) },
                            )
                        }
                    }
                }
            }
        }

        SettingsSegmentedSwitchRow(
            index = 0,
            count = 1,
            leadingIcon = Icons.Rounded.ScreenshotMonitor,
            title = stringResource(StringsR.string.settings_screen_privacy_title),
            subtitle = stringResource(StringsR.string.settings_screen_privacy_subtitle),
            checked = config.flagSecureEnabled,
            onCheckedChange = onFlagSecureToggle,
        )
    }
}
