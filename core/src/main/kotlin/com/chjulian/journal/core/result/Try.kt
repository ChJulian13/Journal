package com.chjulian.journal.core.result

/**
 * Typed result wrapper used across domain and data layers for predictable error propagation.
 */
sealed interface Try<out T> {
    data class Success<T>(val value: T) : Try<T>
    data class Failure(val error: AppError) : Try<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    fun getOrNull(): T? = when (this) {
        is Success -> value
        is Failure -> null
    }

    fun errorOrNull(): AppError? = when (this) {
        is Success -> null
        is Failure -> error
    }
}

inline fun <T, R> Try<T>.map(transform: (T) -> R): Try<R> = when (this) {
    is Try.Success -> Try.Success(transform(value))
    is Try.Failure -> this
}

inline fun <T, R> Try<T>.flatMap(transform: (T) -> Try<R>): Try<R> = when (this) {
    is Try.Success -> transform(value)
    is Try.Failure -> this
}

inline fun <T> tryCatching(
    errorMapper: (Throwable) -> AppError = { AppError.Unknown(it.message ?: "Error inesperado") },
    block: () -> T,
): Try<T> = try {
    Try.Success(block())
} catch (ce: kotlin.coroutines.cancellation.CancellationException) {
    throw ce
} catch (t: Throwable) {
    Try.Failure(errorMapper(t))
}
