package com.chjulian.journal.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.chjulian.journal.data.reminder.ReminderConfigDto
import com.chjulian.journal.data.reminder.toDomain
import com.chjulian.journal.data.reminder.toDto
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AppUpdatePreferences
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class StoredPin(
    val hashBase64: String,
    val saltBase64: String,
)

@Singleton
class PreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {
    val securityConfigFlow: Flow<SecurityConfig> = dataStore.data.map { prefs ->
        prefs.toSecurityConfig()
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        prefs.toUserPreferences()
    }

    val reminderConfigFlow: Flow<ReminderConfig> = dataStore.data.map { prefs ->
        prefs.toReminderConfig()
    }

    val cloudBackupConfigFlow: Flow<CloudBackupConfig> = dataStore.data.map { prefs ->
        prefs.toCloudBackupConfig()
    }

    val appUpdatePreferencesFlow: Flow<AppUpdatePreferences> = dataStore.data.map { prefs ->
        prefs.toAppUpdatePreferences()
    }

    val localAiModelPathFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.LOCAL_AI_MODEL_PATH]?.takeIf { it.isNotBlank() }
    }

    val localAiModelOptionFlow: Flow<LocalAiModelOption?> = dataStore.data.map { prefs ->
        val name = prefs[Keys.LOCAL_AI_MODEL_OPTION]
        LocalAiModelOption.entries.firstOrNull { it.name == name }
    }

    suspend fun getSecurityConfig(): SecurityConfig = dataStore.data.first().toSecurityConfig()

    suspend fun getStoredPin(): StoredPin? {
        val prefs = dataStore.data.first()
        val hash = prefs[Keys.PIN_HASH].orEmpty()
        val salt = prefs[Keys.PIN_SALT].orEmpty()
        if (hash.isBlank() || salt.isBlank()) return null
        return StoredPin(hashBase64 = hash, saltBase64 = salt)
    }

    suspend fun savePin(hashBase64: String, saltBase64: String) {
        dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hashBase64
            prefs[Keys.PIN_SALT] = saltBase64
        }
    }

    suspend fun clearPin() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_EPOCH_MS] = 0L
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_TIMEOUT] = timeout.name
        }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.FLAG_SECURE_ENABLED] = enabled
        }
    }

    suspend fun updateFailedAttempts(failedAttempts: Int, lockoutUntilEpochMs: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = failedAttempts
            prefs[Keys.LOCKOUT_UNTIL_EPOCH_MS] = lockoutUntilEpochMs
        }
    }

    suspend fun completeOnboarding(goals: Set<UserGoal>) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.SELECTED_GOALS] = goals.mapTo(linkedSetOf()) { it.name }
        }
    }

    suspend fun updateSelectedGoals(goals: Set<UserGoal>) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_GOALS] = goals.mapTo(linkedSetOf()) { it.name }
        }
    }

    suspend fun setMediaLayoutMode(mode: MediaLayoutMode) {
        dataStore.edit { prefs ->
            prefs[Keys.MEDIA_LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setEntriesLayoutMode(mode: EntriesLayoutMode) {
        dataStore.edit { prefs ->
            prefs[Keys.ENTRIES_LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setColorScheme(scheme: AppColorScheme) {
        dataStore.edit { prefs ->
            prefs[Keys.COLOR_SCHEME] = scheme.name
        }
    }

    suspend fun setPureBlackDark(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.PURE_BLACK_DARK] = enabled
        }
    }

    suspend fun setAppFontFamily(fontFamily: AppFontFamily) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_FONT_FAMILY] = fontFamily.name
        }
    }

    suspend fun setAppLanguageTag(languageTag: String?) {
        dataStore.edit { prefs ->
            val normalized = languageTag?.trim()?.takeIf { it.isNotEmpty() }
            if (normalized == null) {
                prefs.remove(Keys.APP_LANGUAGE_TAG)
            } else {
                prefs[Keys.APP_LANGUAGE_TAG] = normalized
            }
        }
    }

    suspend fun setStartDestination(destination: AppStartDestination) {
        dataStore.edit { prefs ->
            prefs[Keys.START_DESTINATION] = destination.name
        }
    }

    suspend fun setPreferredMusicProvider(provider: MusicProvider) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_MUSIC_PROVIDER] = provider.name
        }
    }

    suspend fun setSaveCapturedPhotosToGallery(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SAVE_CAPTURED_PHOTOS_TO_GALLERY] = enabled
        }
    }

    suspend fun restoreBackupPreferences(
        themeMode: AppThemeMode,
        colorScheme: AppColorScheme,
        pureBlackDark: Boolean,
        appFontFamily: AppFontFamily,
        entriesLayoutMode: EntriesLayoutMode,
        mediaLayoutMode: MediaLayoutMode,
        startDestination: AppStartDestination,
        preferredMusicProvider: MusicProvider,
        saveCapturedPhotosToGallery: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.COLOR_SCHEME] = colorScheme.name
            prefs[Keys.PURE_BLACK_DARK] = pureBlackDark
            prefs[Keys.APP_FONT_FAMILY] = appFontFamily.name
            prefs[Keys.ENTRIES_LAYOUT_MODE] = entriesLayoutMode.name
            prefs[Keys.MEDIA_LAYOUT_MODE] = mediaLayoutMode.name
            prefs[Keys.START_DESTINATION] = startDestination.name
            prefs[Keys.PREFERRED_MUSIC_PROVIDER] = preferredMusicProvider.name
            prefs[Keys.SAVE_CAPTURED_PHOTOS_TO_GALLERY] = saveCapturedPhotosToGallery
        }
    }

    suspend fun saveReminderConfig(config: ReminderConfig) {
        val encoded = json.encodeToString(config.toDto())
        dataStore.edit { prefs ->
            prefs[Keys.REMINDER_CONFIG_JSON] = encoded
        }
    }

    suspend fun getCloudBackupConfig(): CloudBackupConfig =
        dataStore.data.first().toCloudBackupConfig()

    suspend fun saveCloudBackupConfig(config: CloudBackupConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.CLOUD_BACKUP_CONNECTED] = config.connected
            prefs[Keys.CLOUD_BACKUP_FREQUENCY] = config.frequency.name
            prefs[Keys.CLOUD_BACKUP_WIFI_ONLY] = config.wifiOnly
            prefs[Keys.CLOUD_BACKUP_HAS_AUTO_PASSPHRASE] = config.hasSavedAutoPassphrase
            prefs[Keys.CLOUD_BACKUP_AUTO_WIFI] = config.autoBackupWifiEnabled
            prefs[Keys.CLOUD_BACKUP_LAST_MS] = config.lastBackupEpochMs
            prefs[Keys.CLOUD_BACKUP_LAST_BYTES] = config.lastBackupSizeBytes
        }
    }

    suspend fun getLocalAiModelPath(): String? =
        dataStore.data.first()[Keys.LOCAL_AI_MODEL_PATH]?.takeIf { it.isNotBlank() }

    suspend fun getLocalAiModelOption(): LocalAiModelOption? {
        val name = dataStore.data.first()[Keys.LOCAL_AI_MODEL_OPTION]
        return LocalAiModelOption.entries.firstOrNull { it.name == name }
    }

    suspend fun saveLocalAiModel(path: String, option: LocalAiModelOption?) {
        dataStore.edit { prefs ->
            prefs[Keys.LOCAL_AI_MODEL_PATH] = path
            if (option != null) {
                prefs[Keys.LOCAL_AI_MODEL_OPTION] = option.name
            } else {
                prefs.remove(Keys.LOCAL_AI_MODEL_OPTION)
            }
        }
    }

    suspend fun clearLocalAiModel() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.LOCAL_AI_MODEL_PATH)
            prefs.remove(Keys.LOCAL_AI_MODEL_OPTION)
        }
    }

    suspend fun getAppUpdatePreferences(): AppUpdatePreferences =
        dataStore.data.first().toAppUpdatePreferences()

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }

    suspend fun saveLastUpdateCheckEpochMs(epochMs: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_MS] = epochMs
        }
    }

    private fun Preferences.toSecurityConfig(): SecurityConfig {
        val hasPin = !this[Keys.PIN_HASH].isNullOrBlank() && !this[Keys.PIN_SALT].isNullOrBlank()
        val timeoutName = this[Keys.AUTO_LOCK_TIMEOUT]
        val timeout = AutoLockTimeout.entries.firstOrNull { it.name == timeoutName }
            ?: AutoLockTimeout.IMMEDIATE
        return SecurityConfig(
            appLockEnabled = this[Keys.APP_LOCK_ENABLED] ?: false,
            hasPinConfigured = hasPin,
            biometricEnabled = this[Keys.BIOMETRIC_ENABLED] ?: false,
            autoLockTimeout = timeout,
            flagSecureEnabled = this[Keys.FLAG_SECURE_ENABLED] ?: false,
            failedAttempts = this[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilEpochMs = this[Keys.LOCKOUT_UNTIL_EPOCH_MS] ?: 0L,
        )
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val goals = this[Keys.SELECTED_GOALS]
            .orEmpty()
            .mapNotNull { name -> UserGoal.entries.firstOrNull { it.name == name } }
            .toSet()
        val layoutName = this[Keys.MEDIA_LAYOUT_MODE]
        val layoutMode = MediaLayoutMode.entries.firstOrNull { it.name == layoutName }
            ?: MediaLayoutMode.COMPACT
        val entriesLayoutName = this[Keys.ENTRIES_LAYOUT_MODE]
        val entriesLayoutMode = EntriesLayoutMode.entries.firstOrNull { it.name == entriesLayoutName }
            ?: EntriesLayoutMode.CARDS
        val themeModeName = this[Keys.THEME_MODE]
        val themeMode = AppThemeMode.entries.firstOrNull { it.name == themeModeName }
            ?: AppThemeMode.SYSTEM
        val colorSchemeName = this[Keys.COLOR_SCHEME]
        val colorScheme = AppColorScheme.entries.firstOrNull { it.name == colorSchemeName }
            ?: AppColorScheme.DYNAMIC
        val appFontName = this[Keys.APP_FONT_FAMILY]
        val appFontFamily = AppFontFamily.entries.firstOrNull { it.name == appFontName }
            ?: AppFontFamily.GOOGLE_SANS_FLEX
        val startDestinationName = this[Keys.START_DESTINATION]
        val startDestination = AppStartDestination.entries.firstOrNull { it.name == startDestinationName }
            ?: AppStartDestination.HOME
        val musicProviderName = this[Keys.PREFERRED_MUSIC_PROVIDER]
        val musicProvider = MusicProvider.entries.firstOrNull { it.name == musicProviderName }
            ?: MusicProvider.SPOTIFY
        return UserPreferences(
            onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
            selectedGoals = goals,
            mediaLayoutMode = layoutMode,
            entriesLayoutMode = entriesLayoutMode,
            themeMode = themeMode,
            colorScheme = colorScheme,
            pureBlackDark = this[Keys.PURE_BLACK_DARK] ?: false,
            appFontFamily = appFontFamily,
            appLanguageTag = this[Keys.APP_LANGUAGE_TAG]?.takeIf { it.isNotBlank() },
            startDestination = startDestination,
            preferredMusicProvider = musicProvider,
            saveCapturedPhotosToGallery = this[Keys.SAVE_CAPTURED_PHOTOS_TO_GALLERY] ?: true,
        )
    }

    private fun Preferences.toReminderConfig(): ReminderConfig {
        val rawJson = this[Keys.REMINDER_CONFIG_JSON] ?: return ReminderConfig()
        return runCatching {
            json.decodeFromString<ReminderConfigDto>(rawJson).toDomain()
        }.getOrDefault(ReminderConfig())
    }

    private fun Preferences.toAppUpdatePreferences(): AppUpdatePreferences = AppUpdatePreferences(
        autoCheckEnabled = this[Keys.AUTO_CHECK_UPDATES] ?: true,
        lastCheckEpochMs = this[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
    )

    private fun Preferences.toCloudBackupConfig(): CloudBackupConfig {
        val frequencyName = this[Keys.CLOUD_BACKUP_FREQUENCY]
        val frequency = CloudBackupFrequency.entries.firstOrNull { it.name == frequencyName }
            ?: if (this[Keys.CLOUD_BACKUP_AUTO_WIFI] == true) {
                CloudBackupFrequency.DAILY
            } else {
                CloudBackupFrequency.MANUAL_ONLY
            }
        return CloudBackupConfig(
            connected = this[Keys.CLOUD_BACKUP_CONNECTED] ?: false,
            frequency = frequency,
            wifiOnly = this[Keys.CLOUD_BACKUP_WIFI_ONLY] ?: true,
            hasSavedAutoPassphrase = this[Keys.CLOUD_BACKUP_HAS_AUTO_PASSPHRASE] ?: false,
            lastBackupEpochMs = this[Keys.CLOUD_BACKUP_LAST_MS] ?: 0L,
            lastBackupSizeBytes = this[Keys.CLOUD_BACKUP_LAST_BYTES] ?: 0L,
        )
    }

    object Keys {
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val FLAG_SECURE_ENABLED = booleanPreferencesKey("flag_secure_enabled")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL_EPOCH_MS = longPreferencesKey("lockout_until_epoch_ms")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")

        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_GOALS = stringSetPreferencesKey("selected_goals")
        val MEDIA_LAYOUT_MODE = stringPreferencesKey("media_layout_mode")
        val ENTRIES_LAYOUT_MODE = stringPreferencesKey("entries_layout_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val PURE_BLACK_DARK = booleanPreferencesKey("pure_black_dark")
        val APP_FONT_FAMILY = stringPreferencesKey("app_font_family")
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")
        val START_DESTINATION = stringPreferencesKey("start_destination")
        val PREFERRED_MUSIC_PROVIDER = stringPreferencesKey("preferred_music_provider")
        val SAVE_CAPTURED_PHOTOS_TO_GALLERY = booleanPreferencesKey("save_captured_photos_to_gallery")
        val REMINDER_CONFIG_JSON = stringPreferencesKey("reminder_config_json")

        val CLOUD_BACKUP_CONNECTED = booleanPreferencesKey("cloud_backup_connected")
        val CLOUD_BACKUP_FREQUENCY = stringPreferencesKey("cloud_backup_frequency")
        val CLOUD_BACKUP_WIFI_ONLY = booleanPreferencesKey("cloud_backup_wifi_only")
        val CLOUD_BACKUP_HAS_AUTO_PASSPHRASE = booleanPreferencesKey("cloud_backup_has_auto_passphrase")
        val CLOUD_BACKUP_AUTO_WIFI = booleanPreferencesKey("cloud_backup_auto_wifi")
        val CLOUD_BACKUP_LAST_MS = longPreferencesKey("cloud_backup_last_ms")
        val CLOUD_BACKUP_LAST_BYTES = longPreferencesKey("cloud_backup_last_bytes")

        val LOCAL_AI_MODEL_PATH = stringPreferencesKey("local_ai_model_path")
        val LOCAL_AI_MODEL_OPTION = stringPreferencesKey("local_ai_model_option")

        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
    }

    companion object {
        const val DATA_STORE_FILE_NAME = "journal_prefs"
    }
}
