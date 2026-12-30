package com.chjulian.journal.data.repository

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
) : PreferencesRepository {

    override fun observePreferences(): Flow<UserPreferences> =
        preferencesDataStore.userPreferencesFlow

    override suspend fun completeOnboarding(goals: Set<UserGoal>): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la configuración inicial.") }) {
            preferencesDataStore.completeOnboarding(goals)
        }

    override suspend fun updateSelectedGoals(goals: Set<UserGoal>): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudieron actualizar tus objetivos.") }) {
            preferencesDataStore.updateSelectedGoals(goals)
        }

    override suspend fun setMediaLayoutMode(mode: MediaLayoutMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la preferencia de vista.") }) {
            preferencesDataStore.setMediaLayoutMode(mode)
        }

    override suspend fun setEntriesLayoutMode(mode: EntriesLayoutMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar el estilo de vista.") }) {
            preferencesDataStore.setEntriesLayoutMode(mode)
        }

    override suspend fun setThemeMode(mode: AppThemeMode): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar el modo de tema.") }) {
            preferencesDataStore.setThemeMode(mode)
        }

    override suspend fun setColorScheme(scheme: AppColorScheme): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar el esquema de colores.") }) {
            preferencesDataStore.setColorScheme(scheme)
        }

    override suspend fun setPureBlackDark(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la preferencia de tema negro.") }) {
            preferencesDataStore.setPureBlackDark(enabled)
        }

    override suspend fun setAppFontFamily(fontFamily: AppFontFamily): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la tipografía.") }) {
            preferencesDataStore.setAppFontFamily(fontFamily)
        }

    override suspend fun setStartDestination(destination: AppStartDestination): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la pantalla de inicio.") }) {
            preferencesDataStore.setStartDestination(destination)
        }

    override suspend fun setPreferredMusicProvider(provider: MusicProvider): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la plataforma de música.") }) {
            preferencesDataStore.setPreferredMusicProvider(provider)
        }

    override suspend fun setSaveCapturedPhotosToGallery(enabled: Boolean): Try<Unit> =
        tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la preferencia de la cámara.") }) {
            preferencesDataStore.setSaveCapturedPhotosToGallery(enabled)
        }
}
