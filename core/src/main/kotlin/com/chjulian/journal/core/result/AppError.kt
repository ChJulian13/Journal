package com.chjulian.journal.core.result

/**
 * Sealed domain/data error hierarchy. Never include raw journal text, PINs, or cryptographic keys.
 */
sealed interface AppError {
    val message: String

    data class Validation(override val message: String) : AppError
    data class Storage(override val message: String) : AppError
    data class Security(override val message: String) : AppError
    data class Database(override val message: String) : AppError
    data class Export(override val message: String) : AppError
    data class NotFound(override val message: String) : AppError
    data class Unknown(override val message: String) : AppError
}
