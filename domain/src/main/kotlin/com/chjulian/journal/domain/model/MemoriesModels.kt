package com.chjulian.journal.domain.model

enum class CollectionIconKey(val label: String) {
    BOOK("Cuaderno"),
    FLIGHT("Viajes"),
    FAVORITE("Personal"),
    LIGHTBULB("Ideas"),
    NATURE("Naturaleza"),
    HOME("Familia"),
    CAMERA("Fotos"),
    STAR("Destacado"),
}

data class JournalCollection(
    val id: String,
    val name: String,
    val description: String = "",
    val shapeToken: ProfileAvatarShape = ProfileAvatarShape.COOKIE_9,
    val colorSeedArgb: Long = 0xFFB0C6FFL,
    val iconKey: CollectionIconKey = CollectionIconKey.BOOK,
    val entryCount: Int = 0,
    val coverMediaPath: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

data class TimeCapsule(
    val id: String,
    val title: String,
    val bodyMarkdown: String,
    val mood: Mood? = null,
    val createdAtEpochMs: Long,
    val unlockAtEpochMs: Long,
    val openedAtEpochMs: Long? = null,
    val convertedEntryId: String? = null,
) {
    fun isUnlocked(nowEpochMs: Long): Boolean = nowEpochMs >= unlockAtEpochMs
    fun isSealed(nowEpochMs: Long): Boolean = !isUnlocked(nowEpochMs)
    val isOpened: Boolean
        get() = openedAtEpochMs != null
}

data class GalleryMemoryItem(
    val id: String,
    val entryId: String,
    val entryTitle: String,
    val createdAtEpochMs: Long,
    val path: String,
    val thumbnailPath: String?,
    val isVideo: Boolean,
    val isDrawing: Boolean,
)

data class MapMemoryPin(
    val entryId: String,
    val entryTitle: String,
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtEpochMs: Long,
    val mood: Mood?,
    val thumbnailPath: String?,
)

// Not annotated @Immutable / @Stable because it holds List collections.
data class MemoriesOverview(
    val galleryItems: List<GalleryMemoryItem> = emptyList(),
    val mapPins: List<MapMemoryPin> = emptyList(),
    val collections: List<JournalCollection> = emptyList(),
    val capsules: List<TimeCapsule> = emptyList(),
)
