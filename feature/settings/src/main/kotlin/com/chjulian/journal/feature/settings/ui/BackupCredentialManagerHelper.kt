package com.chjulian.journal.feature.settings.ui

import android.app.Activity
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.chjulian.journal.resources.R as StringsR

internal sealed interface SaveCredentialResult {
    data object Saved : SaveCredentialResult
    data object Cancelled : SaveCredentialResult
    data object Unavailable : SaveCredentialResult
    data object Failed : SaveCredentialResult
}

internal sealed interface RetrieveCredentialResult {
    data class Found(val passphrase: String) : RetrieveCredentialResult
    data object NotFound : RetrieveCredentialResult
    data object Cancelled : RetrieveCredentialResult
    data class Error(val message: String) : RetrieveCredentialResult
}

internal object BackupCredentialManagerHelper {
    private const val BACKUP_CREDENTIAL_ID = "Copia de seguridad de Journal"

    suspend fun saveBackupPassphrase(
        activity: Activity,
        passphrase: String,
    ): SaveCredentialResult {
        if (passphrase.isBlank()) return SaveCredentialResult.Cancelled
        return try {
            val request = CreatePasswordRequest(
                id = BACKUP_CREDENTIAL_ID,
                password = passphrase,
            )
            CredentialManager.create(activity).createCredential(
                context = activity,
                request = request,
            )
            SaveCredentialResult.Saved
        } catch (_: CreateCredentialCancellationException) {
            SaveCredentialResult.Cancelled
        } catch (_: CreateCredentialNoCreateOptionException) {
            SaveCredentialResult.Unavailable
        } catch (_: CreateCredentialUnsupportedException) {
            SaveCredentialResult.Unavailable
        } catch (_: CreateCredentialException) {
            SaveCredentialResult.Failed
        }
    }

    suspend fun retrieveBackupPassphrase(
        activity: Activity,
    ): RetrieveCredentialResult {
        return try {
            val request = GetCredentialRequest(
                credentialOptions = listOf(GetPasswordOption()),
            )
            val response = CredentialManager.create(activity).getCredential(
                context = activity,
                request = request,
            )
            val password = (response.credential as? PasswordCredential)?.password
            if (!password.isNullOrBlank()) {
                RetrieveCredentialResult.Found(password)
            } else {
                RetrieveCredentialResult.NotFound
            }
        } catch (_: GetCredentialCancellationException) {
            RetrieveCredentialResult.Cancelled
        } catch (_: NoCredentialException) {
            RetrieveCredentialResult.NotFound
        } catch (_: GetCredentialUnsupportedException) {
            RetrieveCredentialResult.Error(activity.getString(StringsR.string.backup_credential_unavailable))
        } catch (_: GetCredentialException) {
            RetrieveCredentialResult.Error(activity.getString(StringsR.string.backup_credential_open_failed))
        }
    }
}
