package com.chjulian.journal.designsystem.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.AppErrorCode
import com.chjulian.journal.resources.R as StringsR

object AppErrorMessageResolver {

    fun resolve(context: Context, error: AppError): String {
        val resId = when (error.code) {
            AppErrorCode.GENERIC -> StringsR.string.error_generic
            AppErrorCode.STORAGE -> StringsR.string.error_storage
            AppErrorCode.VALIDATION -> StringsR.string.error_validation
            AppErrorCode.SECURITY -> StringsR.string.error_security
            AppErrorCode.DATABASE -> StringsR.string.error_database
            AppErrorCode.EXPORT -> StringsR.string.error_export
            AppErrorCode.NOT_FOUND -> StringsR.string.error_not_found
            AppErrorCode.PIN_LENGTH -> StringsR.string.error_pin_length
            AppErrorCode.PIN_MISMATCH -> StringsR.string.error_pin_mismatch
            AppErrorCode.LANGUAGE_SAVE -> StringsR.string.error_language_save
            null -> return error.message.ifBlank { context.getString(StringsR.string.error_generic) }
        }
        return if (error.args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *error.args.toTypedArray())
        }
    }
}

@Composable
fun AppError.localizedMessage(): String =
    AppErrorMessageResolver.resolve(LocalContext.current, this)
