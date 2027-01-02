package com.chjulian.journal.feature.settings.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IntentionsRhythmStep(
    selectedGoals: Set<UserGoal>,
    weeklyGoalDays: Int,
    selectedReminderSlotId: String?,
    startDestination: AppStartDestination,
    onToggleGoal: (UserGoal) -> Unit,
    onWeeklyGoalDaysChange: (Int) -> Unit,
    onSelectReminderSlot: (String?) -> Unit,
    onStartDestinationChange: (AppStartDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissionState = rememberNotificationPermissionState(
        onPermissionGrantedForSlot = { slotId -> onSelectReminderSlot(slotId) },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        OnboardingStepEyebrow(
            icon = Icons.Rounded.TrackChanges,
            label = stringResource(StringsR.string.onboarding_intentions_eyebrow),
            shapeToken = ExpressiveShapeToken.CLOVER_4,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_intentions_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(StringsR.string.onboarding_intentions_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_goals_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UserGoal.entries.forEach { goal ->
                    val selected = goal in selectedGoals
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleGoal(goal) },
                        label = {
                            Text(
                                text = goal.localizedLabel(),
                                maxLines = 1,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = goal.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        shape = CircleShape,
                    )
                }
            }
        }

        WeeklyGoalSelectorCard(
            weeklyGoalDays = weeklyGoalDays,
            onWeeklyGoalDaysChange = onWeeklyGoalDaysChange,
        )

        ReminderQuickPickerCard(
            selectedReminderSlotId = selectedReminderSlotId,
            isPermanentlyDenied = permissionState.isPermanentlyDenied,
            onOpenSettings = permissionState.openSettings,
            onSelectSlot = { slotId ->
                if (slotId == null || slotId == selectedReminderSlotId) {
                    onSelectReminderSlot(null)
                } else {
                    permissionState.requestOrEnable(slotId) { grantedId ->
                        onSelectReminderSlot(grantedId)
                    }
                }
            },
        )

        StartDestinationOnboardingCard(
            startDestination = startDestination,
            onStartDestinationChange = onStartDestinationChange,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StartDestinationOnboardingCard(
    startDestination: AppStartDestination,
    onStartDestinationChange: (AppStartDestination) -> Unit,
) {
    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val helperText = stringResource(
        if (startDestination == AppStartDestination.NEW_ENTRY) {
            StringsR.string.onboarding_start_dest_helper_new_entry
        } else {
            StringsR.string.onboarding_start_dest_helper_home
        },
    )

    Surface(
        shape = SegmentedListDefaults.CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.onboarding_start_dest_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToggleButton(
                    checked = startDestination == AppStartDestination.HOME,
                    onCheckedChange = { if (it) onStartDestinationChange(AppStartDestination.HOME) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = buttonColors,
                    contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(StringsR.string.onboarding_start_dest_home),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                ToggleButton(
                    checked = startDestination == AppStartDestination.NEW_ENTRY,
                    onCheckedChange = { if (it) onStartDestinationChange(AppStartDestination.NEW_ENTRY) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = buttonColors,
                    contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(StringsR.string.onboarding_start_dest_new_entry),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeeklyGoalSelectorCard(
    weeklyGoalDays: Int,
    onWeeklyGoalDaysChange: (Int) -> Unit,
) {
    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
    )
    val badgeLabel = if (weeklyGoalDays == 7) {
        stringResource(StringsR.string.onboarding_weekly_goal_every_day)
    } else {
        pluralStringResource(StringsR.plurals.onboarding_weekly_goal_days_per_week, weeklyGoalDays, weeklyGoalDays)
    }
    val helperText = stringResource(
        when (weeklyGoalDays) {
            in 1..2 -> StringsR.string.onboarding_weekly_goal_helper_low
            in 3..5 -> StringsR.string.onboarding_weekly_goal_helper_mid
            else -> StringsR.string.onboarding_weekly_goal_helper_high
        },
    )

    Surface(
        shape = SegmentedListDefaults.CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(StringsR.string.onboarding_weekly_goal_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (day in 1..7) {
                    val shapes = when (day) {
                        1 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        7 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = weeklyGoalDays == day,
                        onCheckedChange = { if (it) onWeeklyGoalDaysChange(day) },
                        shapes = shapes,
                        colors = buttonColors,
                        contentPadding = PaddingValues(start = 2.dp, top = 8.dp, end = 2.dp, bottom = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderQuickPickerCard(
    selectedReminderSlotId: String?,
    isPermanentlyDenied: Boolean,
    onOpenSettings: () -> Unit,
    onSelectSlot: (String?) -> Unit,
) {
    val options = listOf(
        null to stringResource(StringsR.string.onboarding_reminder_not_now),
        ReminderConfig.SLOT_MORNING to stringResource(
            StringsR.string.onboarding_reminder_slot_time,
            stringResource(StringsR.string.reminder_slot_morning),
            "07:30",
        ),
        ReminderConfig.SLOT_AFTERNOON to stringResource(
            StringsR.string.onboarding_reminder_slot_time,
            stringResource(StringsR.string.reminder_slot_afternoon),
            "14:00",
        ),
        ReminderConfig.SLOT_EVENING to stringResource(
            StringsR.string.onboarding_reminder_slot_time,
            stringResource(StringsR.string.reminder_slot_evening),
            "21:00",
        ),
    )

    Surface(
        shape = SegmentedListDefaults.CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = stringResource(StringsR.string.onboarding_reminder_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(StringsR.string.onboarding_reminder_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isPermanentlyDenied) {
                NotificationPermissionDeniedBanner(onOpenSettings = onOpenSettings)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                options.forEach { (slotId, label) ->
                    FilterChip(
                        selected = selectedReminderSlotId == slotId,
                        onClick = { onSelectSlot(slotId) },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PrivacyProtectionStep(
    cloudBackupEnabled: Boolean,
    enableAppLock: Boolean,
    biometricEnabled: Boolean,
    enableFlagSecure: Boolean,
    enableAutoBackupWifi: Boolean,
    isCloudBackupConnected: Boolean,
    isBackingUpToDrive: Boolean,
    cloudBackupError: String?,
    onAppLockChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onFlagSecureChange: (Boolean) -> Unit,
    onAutoBackupWifiChange: (Boolean) -> Unit,
    onBackupToDrive: (accessToken: String, passphrase: String) -> Unit,
    onClearCloudBackupError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }
    val showBiometric = enableAppLock && biometricSupported
    val privacyCount = if (showBiometric) 2 else 1
    val backupCount = if (isCloudBackupConnected) 2 else 1

    var showPassphraseDialog by remember { mutableStateOf(false) }
    var pendingPassphrase by remember { mutableStateOf("") }
    var lastUploadedPassphrase by remember { mutableStateOf<String?>(null) }
    var awaitingBackupSave by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isBackingUpToDrive, isCloudBackupConnected, cloudBackupError) {
        if (!isBackingUpToDrive && awaitingBackupSave) {
            awaitingBackupSave = false
            val pass = lastUploadedPassphrase
            lastUploadedPassphrase = null
            if (isCloudBackupConnected && cloudBackupError == null && pass != null) {
                context.findActivity()?.let { activity ->
                    BackupCredentialManagerHelper.saveBackupPassphrase(activity, pass)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            lastUploadedPassphrase = null
            awaitingBackupSave = false
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val activity = context.findActivity()
        if (result.resultCode != Activity.RESULT_OK || activity == null) {
            pendingPassphrase = ""
            authError = context.getString(StringsR.string.backup_drive_auth_cancelled)
            return@rememberLauncherForActivityResult
        }
        when (val outcome = DriveAuthorizationHelper.handleAuthorizationResult(activity, result.data)) {
            is DriveAuthOutcome.Authorized -> {
                val pass = pendingPassphrase
                pendingPassphrase = ""
                authError = null
                if (pass.isNotEmpty()) {
                    lastUploadedPassphrase = pass
                    awaitingBackupSave = true
                    onBackupToDrive(outcome.accessToken, pass)
                }
            }

            is DriveAuthOutcome.Failed -> {
                pendingPassphrase = ""
                authError = outcome.message
            }

            is DriveAuthOutcome.ResolutionRequired -> Unit
        }
    }

    fun startDriveBackup(passphrase: String) {
        val activity = context.findActivity()
        if (activity == null) {
            authError = context.getString(StringsR.string.backup_drive_auth_start_failed)
            return
        }
        authError = null
        onClearCloudBackupError()
        pendingPassphrase = passphrase
        DriveAuthorizationHelper.authorize(activity) { outcome ->
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    val pass = pendingPassphrase
                    pendingPassphrase = ""
                    if (pass.isNotEmpty()) {
                        lastUploadedPassphrase = pass
                        awaitingBackupSave = true
                        onBackupToDrive(outcome.accessToken, pass)
                    }
                }

                is DriveAuthOutcome.ResolutionRequired -> {
                    driveAuthLauncher.launch(IntentSenderRequest.Builder(outcome.pendingIntent).build())
                }

                is DriveAuthOutcome.Failed -> {
                    pendingPassphrase = ""
                    authError = outcome.message
                }
            }
        }
    }

    if (cloudBackupEnabled && showPassphraseDialog) {
        BackupPassphraseDialog(
            mode = BackupPassphraseMode.CREATE,
            description = stringResource(StringsR.string.onboarding_backup_passphrase_desc),
            onConfirm = { passphrase ->
                showPassphraseDialog = false
                startDriveBackup(passphrase)
            },
            onDismiss = { showPassphraseDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OnboardingStepEyebrow(
            icon = Icons.Rounded.Shield,
            label = stringResource(
                if (cloudBackupEnabled) {
                    StringsR.string.onboarding_privacy_eyebrow_with_backup
                } else {
                    StringsR.string.onboarding_privacy_eyebrow
                },
            ),
            shapeToken = ExpressiveShapeToken.SOFT_BURST,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_privacy_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(StringsR.string.onboarding_privacy_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsMasterSwitchBanner(
            title = stringResource(StringsR.string.settings_pin_lock_title),
            checked = enableAppLock,
            onCheckedChange = onAppLockChange,
        )

        SettingsSectionDescription(
            text = stringResource(StringsR.string.settings_security_description),
        )

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            if (showBiometric) {
                SettingsSegmentedSwitchRow(
                    index = 0,
                    count = privacyCount,
                    leadingIcon = Icons.Rounded.Fingerprint,
                    title = stringResource(StringsR.string.settings_biometric_title),
                    subtitle = stringResource(StringsR.string.settings_biometric_subtitle),
                    checked = biometricEnabled,
                    onCheckedChange = onBiometricChange,
                )
            }
            SettingsSegmentedSwitchRow(
                index = if (showBiometric) 1 else 0,
                count = privacyCount,
                leadingIcon = Icons.Rounded.ScreenshotMonitor,
                title = stringResource(StringsR.string.settings_screen_privacy_title),
                subtitle = stringResource(StringsR.string.settings_screen_privacy_subtitle),
                checked = enableFlagSecure,
                onCheckedChange = onFlagSecureChange,
            )
        }

        if (cloudBackupEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
                SegmentedListSectionHeader(title = stringResource(StringsR.string.onboarding_backup_section_title))

                val activeError = authError ?: cloudBackupError
                if (activeError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                authError = null
                                onClearCloudBackupError()
                            },
                        ) {
                            Text(
                                text = stringResource(StringsR.string.common_ok),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (isBackingUpToDrive) {
                    Surface(
                        shape = SegmentedListDefaults.CardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(StringsR.string.onboarding_backup_working),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    SegmentedListRow(
                        index = 0,
                        count = backupCount,
                        title = stringResource(
                            if (isCloudBackupConnected) {
                                StringsR.string.onboarding_backup_connected_title
                            } else {
                                StringsR.string.onboarding_backup_connect_title
                            },
                        ),
                        subtitle = stringResource(
                            if (isCloudBackupConnected) {
                                StringsR.string.onboarding_backup_connected_subtitle
                            } else {
                                StringsR.string.onboarding_backup_connect_subtitle
                            },
                        ),
                        leadingIcon = if (isCloudBackupConnected) {
                            Icons.Rounded.CloudDone
                        } else {
                            Icons.Rounded.CloudUpload
                        },
                        trailingContent = {
                            Icon(
                                imageVector = if (isCloudBackupConnected) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                },
                                contentDescription = null,
                                tint = if (isCloudBackupConnected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        onClick = { showPassphraseDialog = true },
                    )
                    if (isCloudBackupConnected) {
                        SettingsSegmentedSwitchRow(
                            index = 1,
                            count = backupCount,
                            leadingIcon = Icons.Rounded.Wifi,
                            title = stringResource(StringsR.string.onboarding_backup_auto_wifi_title),
                            subtitle = stringResource(StringsR.string.onboarding_backup_auto_wifi_subtitle),
                            checked = enableAutoBackupWifi,
                            onCheckedChange = onAutoBackupWifiChange,
                        )
                    }
                }
            }
        }
    }
}

private fun UserGoal.icon(): ImageVector = when (this) {
    UserGoal.GRATITUDE -> Icons.Rounded.Favorite
    UserGoal.MINDFULNESS -> Icons.Rounded.Spa
    UserGoal.SELF_REFLECTION -> Icons.Rounded.SelfImprovement
    UserGoal.GOALS -> Icons.Rounded.TrackChanges
    UserGoal.MEMORIES -> Icons.Rounded.PhotoLibrary
}
