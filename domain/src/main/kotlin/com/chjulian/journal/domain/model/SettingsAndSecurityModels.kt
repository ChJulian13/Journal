package com.chjulian.journal.domain.model

enum class MediaLayoutMode {
    COMPACT,
    FULL,
}

enum class EntriesLayoutMode(val label: String) {
    CARDS("Tarjetas"),
    LIST("Listado"),
    MASONRY("Mosaico"),
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

enum class AppLanguage(val languageTag: String?, val nativeName: String) {
    SYSTEM(null, ""),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    PORTUGUESE("pt", "Português"),
    FRENCH("fr", "Français"),
    JAPANESE("ja", "日本語"),
    ARABIC("ar", "العربية");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return SYSTEM
            return entries.firstOrNull { entry ->
                val entryTag = entry.languageTag ?: return@firstOrNull false
                normalized == entryTag || normalized.startsWith("$entryTag-") || normalized.startsWith("${entryTag}_")
            } ?: SYSTEM
        }
    }
}

enum class AppStartDestination(val label: String) {
    HOME("Página principal"),
    NEW_ENTRY("Entrada en blanco"),
}

enum class AppFontFamily(val label: String, val tagline: String) {
    GOOGLE_SANS_FLEX("Predeterminada", "Expresiva y equilibrada"),
    INTER("Inter", "Limpia y moderna"),
    PLUS_JAKARTA_SANS("Plus Jakarta", "Geométrica cálida"),
    OUTFIT("Outfit", "Minimalista y precisa"),
    QUICKSAND("Quicksand", "Suave y redondeada"),
    SPACE_GROTESK("Space Grotesk", "Editorial contemporánea"),
    LORA("Lora", "Serif literaria"),
    MERRIWEATHER("Merriweather", "Lectura clásica"),
    PLAYFAIR_DISPLAY("Playfair", "Elegante de revista"),
    BITTER("Bitter", "Serif cálida para leer"),
    CAVEAT("Caveat", "Manuscrita natural"),
    JETBRAINS_MONO("JetBrains Mono", "Estilo máquina nítido"),
}

enum class AppColorScheme(val label: String, val seedColorArgb: Long?) {
    DYNAMIC("Dinámica", null),
    CORAL("Coral", 0xFFFFA79BL),
    ROSE("Rosa", 0xFFFFB2BDL),
    PURPLE("Lavanda", 0xFFD7BBFCL),
    INDIGO("Índigo", 0xFFC5C0FFL),
    BLUE("Azul", 0xFFB0C6FFL),
    CYAN("Cielo", 0xFF86D1EAL),
    TEAL("Menta", 0xFF82D5C7L),
    GREEN("Verde", 0xFF9CD59FL),
    LIME("Lima", 0xFFC3CD7CL),
    AMBER("Ámbar", 0xFFE8C16CL),
    ORANGE("Naranja", 0xFFFFB68DL),
}

enum class AutoLockTimeout(val durationMs: Long, val label: String) {
    IMMEDIATE(0L, "Inmediato"),
    ONE_MINUTE(60_000L, "1 minuto"),
    FIVE_MINUTES(300_000L, "5 minutos"),
}

enum class UserGoal(val label: String, val emoji: String) {
    GRATITUDE("Gratitud", "🙏"),
    MINDFULNESS("Bienestar y calma", "🌿"),
    SELF_REFLECTION("Autoconocimiento", "💭"),
    GOALS("Metas y hábitos", "🎯"),
    MEMORIES("Guardar recuerdos", "📸"),
}

data class SecurityConfig(
    val appLockEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val flagSecureEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilEpochMs: Long = 0L,
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val selectedGoals: Set<UserGoal> = emptySet(),
    val mediaLayoutMode: MediaLayoutMode = MediaLayoutMode.COMPACT,
    val entriesLayoutMode: EntriesLayoutMode = EntriesLayoutMode.CARDS,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorScheme: AppColorScheme = AppColorScheme.DYNAMIC,
    val pureBlackDark: Boolean = false,
    val appFontFamily: AppFontFamily = AppFontFamily.GOOGLE_SANS_FLEX,
    val appLanguageTag: String? = null,
    val startDestination: AppStartDestination = AppStartDestination.HOME,
    val preferredMusicProvider: MusicProvider = MusicProvider.SPOTIFY,
    val saveCapturedPhotosToGallery: Boolean = true,
)

data class ExportOptions(
    val includeMedia: Boolean = true,
    val includeTrash: Boolean = false,
    val destinationUriString: String,
)

sealed interface ExportProgress {
    data object Preparing : ExportProgress
    data class InProgress(val processed: Int, val total: Int, val message: String) : ExportProgress {
        val fraction: Float
            get() = if (total <= 0) 0f else (processed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    data class Completed(val summary: ExportSummary) : ExportProgress
    data class Failed(val message: String) : ExportProgress
}

data class ExportSummary(
    val entryCount: Int,
    val mediaCount: Int,
    val totalBytes: Long,
)

sealed interface PinVerificationResult {
    data object Success : PinVerificationResult
    data class Invalid(val remainingAttemptsBeforeLockout: Int) : PinVerificationResult
    data class LockedOut(val lockoutUntilEpochMs: Long) : PinVerificationResult
}
