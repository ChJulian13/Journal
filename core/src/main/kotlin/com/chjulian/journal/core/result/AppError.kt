package com.chjulian.journal.core.result

/**
 * Typed error codes that can be localized in the UI layer without coupling :core/:domain to Android resources.
 */
enum class AppErrorCode {
    GENERIC,
    STORAGE,
    VALIDATION,
    SECURITY,
    DATABASE,
    EXPORT,
    NOT_FOUND,
    PIN_LENGTH,
    PIN_MISMATCH,
    LANGUAGE_SAVE,
}

/**
 * Sealed domain/data error hierarchy. Never include raw journal text, PINs, or cryptographic keys.
 */
sealed interface AppError {
    val message: String
    val code: AppErrorCode?
        get() = null
    val args: List<String>
        get() = emptyList()

    data class Validation(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class Storage(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class Security(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class Database(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class Export(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class NotFound(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError

    data class Unknown(
        override val message: String,
        override val code: AppErrorCode? = null,
        override val args: List<String> = emptyList(),
    ) : AppError
}
