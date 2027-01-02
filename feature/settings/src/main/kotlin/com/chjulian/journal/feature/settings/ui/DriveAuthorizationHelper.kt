package com.chjulian.journal.feature.settings.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.chjulian.journal.resources.R as StringsR
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope

internal sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class ResolutionRequired(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}

internal object DriveAuthorizationHelper {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    fun authorize(
        activity: Activity,
        onResult: (DriveAuthOutcome) -> Unit,
    ) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                val pendingIntent = result.pendingIntent
                val token = result.accessToken
                when {
                    result.hasResolution() && pendingIntent != null -> {
                        onResult(DriveAuthOutcome.ResolutionRequired(pendingIntent))
                    }
                    !token.isNullOrBlank() -> {
                        onResult(DriveAuthOutcome.Authorized(token))
                    }
                    else -> {
                        onResult(DriveAuthOutcome.Failed(activity.getString(StringsR.string.backup_drive_auth_denied)))
                    }
                }
            }
            .addOnFailureListener { error ->
                val message = if (error is ApiException) {
                    activity.getString(StringsR.string.backup_drive_connect_failed_code, error.statusCode)
                } else {
                    activity.getString(StringsR.string.backup_drive_connect_failed)
                }
                onResult(DriveAuthOutcome.Failed(message))
            }
    }

    fun handleAuthorizationResult(
        activity: Activity,
        data: Intent?,
    ): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Failed(activity.getString(StringsR.string.backup_drive_auth_cancelled))
        }
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Failed(activity.getString(StringsR.string.backup_drive_no_token))
            }
        } catch (error: ApiException) {
            DriveAuthOutcome.Failed(activity.getString(StringsR.string.backup_drive_auth_failed_code, error.statusCode))
        }
    }
}
