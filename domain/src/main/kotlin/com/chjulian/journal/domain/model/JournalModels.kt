package com.chjulian.journal.domain.model

import com.chjulian.journal.core.richtext.RichMarkdownCodec

enum class EntryFontStyle(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    ROUNDED("Redonda"),
    CONDENSED("Condensada"),
    MONO("Máquina"),
    CURSIVE("Manuscrita"),
}

enum class EntryColorTheme(val label: String, val seedColorArgb: Long?) {
    DEFAULT("Predeterminado", null),
    ROSE("Rosa", 0xFFFFB2BDL),
    LAVENDER("Lavanda", 0xFFD7BBFCL),
    SKY("Cielo", 0xFF86D1EAL),
    MINT("Menta", 0xFF82D5C7L),
    SAGE("Salvia", 0xFF9CD59FL),
    AMBER("Ámbar", 0xFFE8C16CL),
    PEACH("Durazno", 0xFFFFB68DL),
}

enum class EntryLayoutStyle(val label: String) {
    STANDARD("Estándar"),
    CENTERED("Centrado"),
    MEDIA_FIRST("Galería arriba"),
}

enum class EntryBackgroundStyle(val label: String) {
    NONE("Ninguno"),
    SUNSET_ARCHES("Atardecer"),
    BOTANICAL("Botánico"),
    STARRY_NIGHT("Noche"),
    WAVES("Ondas"),
    EXPRESSIVE_SHAPES("Formas"),
    NOTEBOOK_LINED("Rayado"),
    DOT_GRID("Punteado"),
    MOUNTAINS("Montañas"),
    RAIN("Lluvia"),
    SAKURA("Pétalos"),
    CLOUDS("Nubes"),
    SUNBURST("Sol"),
    AURORA("Aurora"),
    GEOMETRIC_GRID("Cuadrícula"),
    PAPER_CORNERS("Editorial"),
    LOVE_HEARTS("Amor"),
    LOVE_COUPLE_MW("Ella y él"),
    LOVE_COUPLE_WW("Ellas"),
    LOVE_COUPLE_MM("Ellos"),
    LOVE_PRIDE("Amor libre"),
}

data class EntryStyle(
    val fontStyle: EntryFontStyle = EntryFontStyle.SANS,
    val colorTheme: EntryColorTheme = EntryColorTheme.DEFAULT,
    val layoutStyle: EntryLayoutStyle = EntryLayoutStyle.STANDARD,
    val backgroundStyle: EntryBackgroundStyle = EntryBackgroundStyle.NONE,
)

data class JournalEntry(
    val id: String,
    val title: String,
    val bodyMarkdown: String,
    val mood: Mood?,
    val tags: List<Tag>,
    val attachments: List<MediaAttachment>,
    val isFavorite: Boolean,
    val isDraft: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val deletedAtEpochMs: Long? = null,
    val location: LocationSnapshot? = null,
    val health: HealthSnapshot? = null,
    val drawings: List<InkDrawing> = emptyList(),
    val songs: List<SongReference> = emptyList(),
    val style: EntryStyle = EntryStyle(),
) {
    val wordCount: Int
        get() = RichMarkdownCodec.countWords(bodyMarkdown)

    val hasContent: Boolean
        get() = title.isNotBlank() ||
            bodyMarkdown.isNotBlank() ||
            mood != null ||
            attachments.isNotEmpty() ||
            location != null ||
            health != null ||
            drawings.isNotEmpty() ||
            songs.isNotEmpty()
}

data class InkDrawing(
    val id: String,
    val entryId: String,
    val strokesJsonPath: String,
    val previewPath: String,
    val strokeCount: Int,
    val createdAtEpochMs: Long,
)

data class MediaAttachment(
    val id: String,
    val entryId: String,
    val type: MediaType,
    val relativePath: String,
    val thumbnailPath: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val displayOrder: Int = 0,
)

enum class MediaType {
    IMAGE,
    VIDEO,
    AUDIO,
}

enum class Mood(
    val level: Int,
    val emoji: String,
    val label: String,
) {
    VERY_BAD(1, "😞", "Muy mal"),
    BAD(2, "😕", "Mal"),
    NEUTRAL(3, "😐", "Neutral"),
    GOOD(4, "🙂", "Bien"),
    GREAT(5, "😄", "Excelente");

    companion object {
        fun fromLevel(level: Int?): Mood? = entries.firstOrNull { it.level == level }
    }
}

data class Tag(
    val id: String,
    val name: String,
    val colorHex: String? = null,
)

data class EntryFilter(
    val query: String = "",
    val moods: Set<Mood> = emptySet(),
    val tagNames: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
    val withAttachmentsOnly: Boolean = false,
    val draftsOnly: Boolean = false,
    val fromEpochMs: Long? = null,
    val toEpochMs: Long? = null,
    val exactEpochDay: Long? = null,
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            moods.isNotEmpty() ||
            tagNames.isNotEmpty() ||
            favoritesOnly ||
            withAttachmentsOnly ||
            draftsOnly ||
            fromEpochMs != null ||
            toEpochMs != null ||
            exactEpochDay != null
}
