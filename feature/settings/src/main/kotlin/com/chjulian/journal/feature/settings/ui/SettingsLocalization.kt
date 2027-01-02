package com.chjulian.journal.feature.settings.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.ReminderSlot
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.feature.settings.navigation.SettingsCategory
import com.chjulian.journal.resources.R as StringsR

sealed interface SettingsText {
    data class Raw(val value: String) : SettingsText
    data class Resource(@param:StringRes val resId: Int) : SettingsText
    data class ImportSummary(
        val importedCount: Int,
        val updatedCount: Int,
        val mediaCount: Int,
    ) : SettingsText

    data class RestoreSummary(
        val importedCount: Int,
        val updatedCount: Int,
        val mediaCount: Int,
    ) : SettingsText

    data class PinInvalidAttempts(val remainingAttempts: Int) : SettingsText
    data class PinLockedOut(val seconds: Long) : SettingsText
}

@Composable
internal fun SettingsText.resolve(): String = when (this) {
    is SettingsText.Raw -> value
    is SettingsText.Resource -> stringResource(resId)
    is SettingsText.ImportSummary -> stringResource(
        StringsR.string.settings_import_completed_summary,
        pluralStringResource(StringsR.plurals.settings_count_imported, importedCount, importedCount),
        pluralStringResource(StringsR.plurals.settings_count_updated, updatedCount, updatedCount),
        pluralStringResource(StringsR.plurals.settings_count_media, mediaCount, mediaCount),
    )

    is SettingsText.RestoreSummary -> stringResource(
        StringsR.string.backup_restore_completed_summary,
        pluralStringResource(StringsR.plurals.settings_count_imported, importedCount, importedCount),
        pluralStringResource(StringsR.plurals.settings_count_updated, updatedCount, updatedCount),
        pluralStringResource(StringsR.plurals.settings_count_media, mediaCount, mediaCount),
    )

    is SettingsText.PinInvalidAttempts -> pluralStringResource(
        StringsR.plurals.settings_pin_invalid_attempts,
        remainingAttempts,
        remainingAttempts,
    )

    is SettingsText.PinLockedOut -> stringResource(StringsR.string.settings_pin_locked_out, seconds)
}

@StringRes
internal fun SettingsCategory.titleRes(): Int = when (this) {
    SettingsCategory.APPEARANCE -> StringsR.string.settings_category_appearance
    SettingsCategory.REMINDERS -> StringsR.string.settings_category_reminders
    SettingsCategory.PRIVACY_SECURITY -> StringsR.string.settings_category_privacy_security
    SettingsCategory.DATA_EXPORT -> StringsR.string.settings_category_data_export
    SettingsCategory.CLOUD_BACKUP -> StringsR.string.settings_category_cloud_backup
    SettingsCategory.LOCAL_AI -> StringsR.string.settings_category_local_ai
    SettingsCategory.APP_UPDATES -> StringsR.string.settings_category_app_updates
}

@Composable
internal fun SettingsCategory.localizedTitle(): String = stringResource(titleRes())

@StringRes
internal fun AppThemeMode.labelRes(): Int = when (this) {
    AppThemeMode.SYSTEM -> StringsR.string.settings_theme_system
    AppThemeMode.LIGHT -> StringsR.string.settings_theme_light
    AppThemeMode.DARK -> StringsR.string.settings_theme_dark
}

@Composable
internal fun AppThemeMode.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun AppColorScheme.labelRes(): Int = when (this) {
    AppColorScheme.DYNAMIC -> StringsR.string.settings_color_dynamic
    AppColorScheme.CORAL -> StringsR.string.settings_color_coral
    AppColorScheme.ROSE -> StringsR.string.settings_color_rose
    AppColorScheme.PURPLE -> StringsR.string.settings_color_purple
    AppColorScheme.INDIGO -> StringsR.string.settings_color_indigo
    AppColorScheme.BLUE -> StringsR.string.settings_color_blue
    AppColorScheme.CYAN -> StringsR.string.settings_color_cyan
    AppColorScheme.TEAL -> StringsR.string.settings_color_teal
    AppColorScheme.GREEN -> StringsR.string.settings_color_green
    AppColorScheme.LIME -> StringsR.string.settings_color_lime
    AppColorScheme.AMBER -> StringsR.string.settings_color_amber
    AppColorScheme.ORANGE -> StringsR.string.settings_color_orange
}

@Composable
internal fun AppColorScheme.localizedLabel(): String = stringResource(labelRes())

@Composable
internal fun AppFontFamily.localizedLabel(): String = when (this) {
    AppFontFamily.GOOGLE_SANS_FLEX -> stringResource(StringsR.string.settings_font_default_label)
    else -> label
}

@StringRes
internal fun AppFontFamily.taglineRes(): Int = when (this) {
    AppFontFamily.GOOGLE_SANS_FLEX -> StringsR.string.settings_font_google_sans_flex_tagline
    AppFontFamily.INTER -> StringsR.string.settings_font_inter_tagline
    AppFontFamily.PLUS_JAKARTA_SANS -> StringsR.string.settings_font_plus_jakarta_sans_tagline
    AppFontFamily.OUTFIT -> StringsR.string.settings_font_outfit_tagline
    AppFontFamily.QUICKSAND -> StringsR.string.settings_font_quicksand_tagline
    AppFontFamily.SPACE_GROTESK -> StringsR.string.settings_font_space_grotesk_tagline
    AppFontFamily.LORA -> StringsR.string.settings_font_lora_tagline
    AppFontFamily.MERRIWEATHER -> StringsR.string.settings_font_merriweather_tagline
    AppFontFamily.PLAYFAIR_DISPLAY -> StringsR.string.settings_font_playfair_display_tagline
    AppFontFamily.BITTER -> StringsR.string.settings_font_bitter_tagline
    AppFontFamily.CAVEAT -> StringsR.string.settings_font_caveat_tagline
    AppFontFamily.JETBRAINS_MONO -> StringsR.string.settings_font_jetbrains_mono_tagline
}

@Composable
internal fun AppFontFamily.localizedTagline(): String = stringResource(taglineRes())

@StringRes
internal fun EntriesLayoutMode.labelRes(): Int = when (this) {
    EntriesLayoutMode.CARDS -> StringsR.string.settings_entries_layout_cards
    EntriesLayoutMode.LIST -> StringsR.string.settings_entries_layout_list
    EntriesLayoutMode.MASONRY -> StringsR.string.settings_entries_layout_masonry
}

@Composable
internal fun EntriesLayoutMode.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun AppStartDestination.labelRes(): Int = when (this) {
    AppStartDestination.HOME -> StringsR.string.settings_start_destination_home
    AppStartDestination.NEW_ENTRY -> StringsR.string.settings_start_destination_new_entry
}

@Composable
internal fun AppStartDestination.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun AutoLockTimeout.labelRes(): Int = when (this) {
    AutoLockTimeout.IMMEDIATE -> StringsR.string.settings_auto_lock_immediate
    AutoLockTimeout.ONE_MINUTE -> StringsR.string.settings_auto_lock_one_minute
    AutoLockTimeout.FIVE_MINUTES -> StringsR.string.settings_auto_lock_five_minutes
}

@Composable
internal fun AutoLockTimeout.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun UserGoal.labelRes(): Int = when (this) {
    UserGoal.GRATITUDE -> StringsR.string.onboarding_goal_gratitude
    UserGoal.MINDFULNESS -> StringsR.string.onboarding_goal_mindfulness
    UserGoal.SELF_REFLECTION -> StringsR.string.onboarding_goal_self_reflection
    UserGoal.GOALS -> StringsR.string.onboarding_goal_goals
    UserGoal.MEMORIES -> StringsR.string.onboarding_goal_memories
}

@Composable
internal fun UserGoal.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun CloudBackupFrequency.labelRes(): Int = when (this) {
    CloudBackupFrequency.DAILY -> StringsR.string.backup_frequency_daily
    CloudBackupFrequency.WEEKLY -> StringsR.string.backup_frequency_weekly
    CloudBackupFrequency.MONTHLY -> StringsR.string.backup_frequency_monthly
    CloudBackupFrequency.MANUAL_ONLY -> StringsR.string.backup_frequency_manual
    CloudBackupFrequency.DISABLED -> StringsR.string.backup_frequency_disabled
}

@Composable
internal fun CloudBackupFrequency.localizedLabel(): String = stringResource(labelRes())

@StringRes
internal fun CloudBackupFrequency.optionLabelRes(): Int = when (this) {
    CloudBackupFrequency.DISABLED -> StringsR.string.backup_frequency_option_disabled
    else -> labelRes()
}

@Composable
internal fun CloudBackupFrequency.localizedOptionLabel(): String = stringResource(optionLabelRes())

@StringRes
internal fun LocalAiModelOption.descriptionRes(): Int = when (this) {
    LocalAiModelOption.QWEN_0_6B -> StringsR.string.settings_ai_option_qwen_desc
    LocalAiModelOption.GEMMA_4_E2B -> StringsR.string.settings_ai_option_gemma_desc
}

@Composable
internal fun LocalAiModelOption.localizedDescription(): String = stringResource(descriptionRes())

@StringRes
internal fun ProfileAvatarShape.labelRes(): Int = when (this) {
    ProfileAvatarShape.COOKIE_9 -> StringsR.string.onboarding_avatar_shape_cookie
    ProfileAvatarShape.CLOVER_4 -> StringsR.string.onboarding_avatar_shape_clover
    ProfileAvatarShape.SUNNY -> StringsR.string.onboarding_avatar_shape_sunny
    ProfileAvatarShape.FLOWER -> StringsR.string.onboarding_avatar_shape_flower
    ProfileAvatarShape.SOFT_BURST -> StringsR.string.onboarding_avatar_shape_burst
    ProfileAvatarShape.ARCH -> StringsR.string.onboarding_avatar_shape_arch
    ProfileAvatarShape.CIRCLE -> StringsR.string.onboarding_avatar_shape_circle
    ProfileAvatarShape.HEART -> StringsR.string.onboarding_avatar_shape_heart
}

@Composable
internal fun ProfileAvatarShape.localizedLabel(): String = stringResource(labelRes())

@Composable
internal fun ReminderSlot.localizedLabel(): String = when (id) {
    ReminderConfig.SLOT_MORNING -> stringResource(StringsR.string.reminder_slot_morning)
    ReminderConfig.SLOT_AFTERNOON -> stringResource(StringsR.string.reminder_slot_afternoon)
    ReminderConfig.SLOT_EVENING -> stringResource(StringsR.string.reminder_slot_evening)
    else -> label
}
