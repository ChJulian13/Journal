package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.AppErrorCode
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.repository.PreferencesRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferencesDataStore,
) : PreferencesRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observePreferences(): Flow<UserPreferences> =
        preferencesDataStore.userPreferencesFlow

    override suspend fun completeOnboarding(goals: Set<UserGoal>): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_onboarding)) }) {
            preferencesDataStore.completeOnboarding(goals)
        }

    override suspend fun updateSelectedGoals(goals: Set<UserGoal>): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_goals)) }) {
            preferencesDataStore.updateSelectedGoals(goals)
        }

    override suspend fun setMediaLayoutMode(mode: MediaLayoutMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_media_layout)) }) {
            preferencesDataStore.setMediaLayoutMode(mode)
        }

    override suspend fun setEntriesLayoutMode(mode: EntriesLayoutMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_entries_layout)) }) {
            preferencesDataStore.setEntriesLayoutMode(mode)
        }

    override suspend fun setThemeMode(mode: AppThemeMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_theme)) }) {
            preferencesDataStore.setThemeMode(mode)
        }

    override suspend fun setColorScheme(scheme: AppColorScheme): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_color_scheme)) }) {
            preferencesDataStore.setColorScheme(scheme)
        }

    override suspend fun setPureBlackDark(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_pure_black)) }) {
            preferencesDataStore.setPureBlackDark(enabled)
        }

    override suspend fun setAppFontFamily(fontFamily: AppFontFamily): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_font)) }) {
            preferencesDataStore.setAppFontFamily(fontFamily)
        }

    override suspend fun setAppLanguage(language: AppLanguage): Try<Unit> =
        tryCatching(
            errorMapper = {
                AppError.Storage(
                    message = localized().getString(StringsR.string.error_language_save),
                    code = AppErrorCode.LANGUAGE_SAVE,
                )
            },
        ) {
            preferencesDataStore.setAppLanguageTag(language.languageTag)
            LocalizedContextHelper.persistLanguageTag(context, language.languageTag)
        }

    override suspend fun setStartDestination(destination: AppStartDestination): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_start_destination)) }) {
            preferencesDataStore.setStartDestination(destination)
        }

    override suspend fun setPreferredMusicProvider(provider: MusicProvider): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_music_provider)) }) {
            preferencesDataStore.setPreferredMusicProvider(provider)
        }

    override suspend fun setSaveCapturedPhotosToGallery(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_prefs_err_camera_gallery)) }) {
            preferencesDataStore.setSaveCapturedPhotosToGallery(enabled)
        }
}
