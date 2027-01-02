package com.chjulian.journal.data.backup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.security.CloudBackupPassphraseStore
import com.chjulian.journal.domain.repository.BackupRepository
import com.chjulian.journal.resources.R as StringsR
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@HiltWorker
class CloudBackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val backupRepository: BackupRepository,
    private val passphraseStore: CloudBackupPassphraseStore,
    private val preferencesDataStore: PreferencesDataStore,
    private val notificationHelper: BackupNotificationHelper,
    private val featureFlags: JournalFeatureFlags,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!featureFlags.cloudBackupEnabled) {
            WorkManager.getInstance(applicationContext).cancelUniqueWork(WORK_NAME)
            return Result.success()
        }

        val config = preferencesDataStore.getCloudBackupConfig()
        if (!config.frequency.isAutomatic || !config.connected) {
            return Result.success()
        }

        val localized = LocalizedContextHelper.wrap(applicationContext)
        val passphrase = passphraseStore.load()
        if (passphrase.isNullOrBlank()) {
            notificationHelper.showActionRequired(
                localized.getString(StringsR.string.notif_backup_action_reactivate),
            )
            return Result.success()
        }

        notificationHelper.showProgress(
            title = localized.getString(StringsR.string.notif_backup_auto_title),
            message = localized.getString(StringsR.string.notif_backup_connecting_drive),
            indeterminate = true,
        )

        val token = when (val tokenResult = requestSilentDriveAccessToken()) {
            is SilentTokenResult.Token -> tokenResult.accessToken
            SilentTokenResult.RequiresUserAction -> {
                notificationHelper.showActionRequired(
                    localized.getString(StringsR.string.notif_backup_action_session_expired),
                )
                return Result.success()
            }
            SilentTokenResult.TransientFailure -> {
                notificationHelper.cancelProgress()
                return if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
            }
        }

        return when (val result = backupRepository.backupToGoogleDrive(token, passphrase)) {
            is Try.Success -> Result.success()
            is Try.Failure -> when (result.error) {
                is AppError.Security -> {
                    notificationHelper.showActionRequired(
                        localized.getString(StringsR.string.notif_backup_action_reconnect),
                    )
                    Result.success()
                }
                is AppError.Storage -> {
                    notificationHelper.showActionRequired(
                        localized.getString(StringsR.string.notif_backup_action_no_space),
                    )
                    Result.success()
                }
                else -> {
                    notificationHelper.cancelProgress()
                    if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
                }
            }
        }
    }

    private sealed interface SilentTokenResult {
        data class Token(val accessToken: String) : SilentTokenResult
        data object RequiresUserAction : SilentTokenResult
        data object TransientFailure : SilentTokenResult
    }

    private suspend fun requestSilentDriveAccessToken(): SilentTokenResult =
        suspendCancellableCoroutine { continuation ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
                .build()

            Identity.getAuthorizationClient(applicationContext)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    val token = result.accessToken
                    when {
                        result.hasResolution() -> continuation.resume(SilentTokenResult.RequiresUserAction)
                        !token.isNullOrBlank() -> continuation.resume(SilentTokenResult.Token(token))
                        else -> continuation.resume(SilentTokenResult.TransientFailure)
                    }
                }
                .addOnFailureListener { error ->
                    if (!continuation.isActive) return@addOnFailureListener
                    val requiresAction = error is ApiException && (
                        error.statusCode == CommonStatusCodes.SIGN_IN_REQUIRED ||
                            error.statusCode == CommonStatusCodes.RESOLUTION_REQUIRED
                        )
                    continuation.resume(
                        if (requiresAction) {
                            SilentTokenResult.RequiresUserAction
                        } else {
                            SilentTokenResult.TransientFailure
                        },
                    )
                }
        }

    companion object {
        const val WORK_NAME = "journal_periodic_cloud_backup"
        private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
