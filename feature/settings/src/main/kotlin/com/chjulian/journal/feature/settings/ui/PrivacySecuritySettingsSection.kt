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
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.SecurityConfig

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
            title = "Desactivar bloqueo",
            message = "Se eliminará tu PIN y cualquiera con acceso a tu dispositivo podrá abrir Journal.",
            confirmLabel = "Desactivar",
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
            title = "Bloqueo con PIN",
            checked = config.appLockEnabled,
            onCheckedChange = { enabled ->
                if (enabled) onRequestSetupPin() else showDisableConfirm = true
            },
        )

        SettingsSectionDescription(
            text = "Protege tus entradas con un código de acceso y evita que se muestren en capturas o al cambiar de aplicación.",
        )

        if (config.appLockEnabled) {
            val lockGroupCount = if (biometricSupported) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
                SegmentedListRow(
                    index = 0,
                    count = lockGroupCount,
                    title = "Cambiar PIN",
                    subtitle = "Actualiza el código de acceso de Journal",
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
                        title = "Desbloqueo biométrico",
                        subtitle = "Usa huella o rostro como alternativa al PIN",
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
                        text = "Bloqueo automático",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AutoLockTimeout.entries.forEach { timeout ->
                            ExpressiveTagChip(
                                label = timeout.label,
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
            title = "Privacidad en pantalla",
            subtitle = "Bloquea capturas y oculta tus notas al cambiar de app",
            checked = config.flagSecureEnabled,
            onCheckedChange = onFlagSecureToggle,
        )
    }
}
