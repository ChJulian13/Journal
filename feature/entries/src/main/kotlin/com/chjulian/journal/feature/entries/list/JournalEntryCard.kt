package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.chjulian.journal.designsystem.component.ContextBadgesRow
import com.chjulian.journal.designsystem.component.EntryBackgroundLayer
import com.chjulian.journal.designsystem.component.EntryBackgroundPreset
import com.chjulian.journal.designsystem.component.ExpressiveMediaStrip
import com.chjulian.journal.designsystem.theme.EntryFontPreset
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.designsystem.theme.resolveEntryJournalFonts
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.feature.entries.ui.formatDayNumber
import com.chjulian.journal.feature.entries.ui.formatMonthAndWeekday
import com.chjulian.journal.feature.entries.ui.formatTimeShort
import com.chjulian.journal.feature.entries.ui.formatWordCountLabel
import com.chjulian.journal.feature.entries.ui.localizedLabel
import com.chjulian.journal.feature.entries.ui.resolveMediaItems
import com.chjulian.journal.feature.entries.ui.stripMarkdown
import com.chjulian.journal.feature.entries.ui.toMediaStripMode
import com.chjulian.journal.resources.R as StringsR

private val EntryCardShape = RoundedCornerShape(28.dp)
private const val MaxVisibleTags = 3

internal fun EntryFontStyle.toFontPreset(): EntryFontPreset = when (this) {
    EntryFontStyle.SANS -> EntryFontPreset.SANS
    EntryFontStyle.SERIF -> EntryFontPreset.SERIF
    EntryFontStyle.ROUNDED -> EntryFontPreset.ROUNDED
    EntryFontStyle.CONDENSED -> EntryFontPreset.CONDENSED
    EntryFontStyle.MONO -> EntryFontPreset.MONO
    EntryFontStyle.CURSIVE -> EntryFontPreset.CURSIVE
}

internal fun EntryBackgroundStyle.toBackgroundPreset(): EntryBackgroundPreset = when (this) {
    EntryBackgroundStyle.NONE -> EntryBackgroundPreset.NONE
    EntryBackgroundStyle.SUNSET_ARCHES -> EntryBackgroundPreset.SUNSET_ARCHES
    EntryBackgroundStyle.BOTANICAL -> EntryBackgroundPreset.BOTANICAL
    EntryBackgroundStyle.STARRY_NIGHT -> EntryBackgroundPreset.STARRY_NIGHT
    EntryBackgroundStyle.WAVES -> EntryBackgroundPreset.WAVES
    EntryBackgroundStyle.EXPRESSIVE_SHAPES -> EntryBackgroundPreset.EXPRESSIVE_SHAPES
    EntryBackgroundStyle.NOTEBOOK_LINED -> EntryBackgroundPreset.NOTEBOOK_LINED
    EntryBackgroundStyle.DOT_GRID -> EntryBackgroundPreset.DOT_GRID
    EntryBackgroundStyle.MOUNTAINS -> EntryBackgroundPreset.MOUNTAINS
    EntryBackgroundStyle.RAIN -> EntryBackgroundPreset.RAIN
    EntryBackgroundStyle.SAKURA -> EntryBackgroundPreset.SAKURA
    EntryBackgroundStyle.CLOUDS -> EntryBackgroundPreset.CLOUDS
    EntryBackgroundStyle.SUNBURST -> EntryBackgroundPreset.SUNBURST
    EntryBackgroundStyle.AURORA -> EntryBackgroundPreset.AURORA
    EntryBackgroundStyle.GEOMETRIC_GRID -> EntryBackgroundPreset.GEOMETRIC_GRID
    EntryBackgroundStyle.PAPER_CORNERS -> EntryBackgroundPreset.PAPER_CORNERS
    EntryBackgroundStyle.LOVE_HEARTS -> EntryBackgroundPreset.LOVE_HEARTS
    EntryBackgroundStyle.LOVE_COUPLE_MW -> EntryBackgroundPreset.LOVE_COUPLE_MW
    EntryBackgroundStyle.LOVE_COUPLE_WW -> EntryBackgroundPreset.LOVE_COUPLE_WW
    EntryBackgroundStyle.LOVE_COUPLE_MM -> EntryBackgroundPreset.LOVE_COUPLE_MM
    EntryBackgroundStyle.LOVE_PRIDE -> EntryBackgroundPreset.LOVE_PRIDE
}

@Composable
fun JournalEntryCard(
    entry: JournalEntry,
    filesDirPath: String,
    mediaLayoutMode: MediaLayoutMode,
    isSelected: Boolean,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val excerpt = remember(entry.bodyMarkdown) { stripMarkdown(entry.bodyMarkdown) }
    val mediaItems = remember(entry.attachments, filesDirPath) {
        resolveMediaItems(entry.attachments, filesDirPath)
    }
    val hasAudio = remember(entry.attachments) {
        entry.attachments.any { it.type == MediaType.AUDIO }
    }
    val hasDrawings = entry.drawings.isNotEmpty()
    val hasSongs = entry.songs.isNotEmpty()
    val hasContext = entry.location != null || entry.health?.hasData == true

    val baseColorScheme = MaterialTheme.colorScheme
    val isDark = baseColorScheme.surface.luminance() < 0.5f
    val seedArgb = entry.style.colorTheme.seedColorArgb
    val cardColorScheme = when {
        seedArgb != null -> remember(seedArgb, isDark) {
            buildSeededColorScheme(seedColor = Color(seedArgb), darkTheme = isDark)
        }
        entry.isDraft -> remember(baseColorScheme.tertiary, isDark) {
            buildSeededColorScheme(seedColor = baseColorScheme.tertiary, darkTheme = isDark)
        }
        else -> baseColorScheme
    }
    val containerColor = when {
        isSelected -> cardColorScheme.secondaryContainer.copy(alpha = 0.42f)
        entry.isDraft -> cardColorScheme.primaryContainer.copy(alpha = 0.24f)
        else -> cardColorScheme.surfaceContainerLow
    }
    val contentFonts = if (entry.style.fontStyle != EntryFontStyle.SANS) {
        remember(entry.style.fontStyle) {
            resolveEntryJournalFonts(entry.style.fontStyle.toFontPreset())
        }
    } else {
        journalFonts
    }
    val border = when {
        isSelected -> BorderStroke(width = 2.dp, color = cardColorScheme.primary)
        entry.isDraft -> BorderStroke(
            width = 1.5.dp,
            color = cardColorScheme.primary.copy(alpha = 0.55f),
        )
        else -> null
    }

    MaterialTheme(colorScheme = cardColorScheme) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = EntryCardShape,
            color = containerColor,
            tonalElevation = if (isSelected) 2.dp else 1.dp,
            border = border,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (entry.style.backgroundStyle != EntryBackgroundStyle.NONE) {
                    EntryBackgroundLayer(
                        preset = entry.style.backgroundStyle.toBackgroundPreset(),
                        compact = true,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                EntryCardHeader(
                    createdAtEpochMs = entry.createdAtEpochMs,
                    isFavorite = entry.isFavorite,
                    isDraft = entry.isDraft,
                    journalFonts = journalFonts,
                    onToggleFavorite = onToggleFavorite,
                )

                if (entry.title.isNotBlank()) {
                    Text(
                        text = entry.title,
                        style = contentFonts.entryTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (entry.isDraft) {
                    Text(
                        text = stringResource(StringsR.string.entries_untitled_draft),
                        style = contentFonts.entryTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (excerpt.isNotBlank()) {
                    Text(
                        text = excerpt,
                        style = contentFonts.entryBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (mediaItems.isNotEmpty()) {
                    ExpressiveMediaStrip(
                        items = mediaItems,
                        mode = mediaLayoutMode.toMediaStripMode(),
                        onClick = { onClick() },
                    )
                }

                if (hasAudio || hasDrawings || hasSongs || hasContext) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .blockParentHorizontalSwipe()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (hasSongs) {
                            val firstSong = entry.songs.first()
                            val extraCount = entry.songs.size - 1
                            val songLabel = if (extraCount > 0) {
                                "${firstSong.title} +$extraCount"
                            } else {
                                firstSong.title
                            }
                            SongBadgePill(
                                label = songLabel,
                                journalFonts = journalFonts,
                                onClick = onClick,
                            )
                        }
                        if (hasAudio) {
                            AudioBadgePill(
                                journalFonts = journalFonts,
                                onClick = onClick,
                            )
                        }
                        if (hasDrawings) {
                            DrawingBadgePill(
                                journalFonts = journalFonts,
                                onClick = onClick,
                            )
                        }
                        if (hasContext) {
                            ContextBadgesRow(
                                locationLabel = entry.location?.placeName,
                                stepsCount = entry.health?.stepsCount,
                                sleepMinutes = entry.health?.sleepMinutes,
                                activeMinutes = entry.health?.activeMinutes,
                                scrollable = false,
                            )
                        }
                    }
                }

                if (entry.isDraft || entry.mood != null || entry.tags.isNotEmpty() || entry.wordCount > 0) {
                    EntryCardFooter(
                        isDraft = entry.isDraft,
                        mood = entry.mood,
                        tags = entry.tags,
                        wordCount = entry.wordCount,
                        journalFonts = journalFonts,
                        onClick = onClick,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun EntryCardHeader(
    createdAtEpochMs: Long,
    isFavorite: Boolean,
    isDraft: Boolean,
    journalFonts: JournalFonts,
    onToggleFavorite: () -> Unit,
) {
    val dayNumber = remember(createdAtEpochMs) { formatDayNumber(createdAtEpochMs) }
    val monthWeekday = remember(createdAtEpochMs) { formatMonthAndWeekday(createdAtEpochMs) }
    val timeShort = remember(createdAtEpochMs) { formatTimeShort(createdAtEpochMs) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayNumber,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = monthWeekday,
                style = journalFonts.editorialDate,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = timeShort,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (!isDraft) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) {
                            StringsR.string.entries_action_unfavorite
                        } else {
                            StringsR.string.entries_action_favorite
                        },
                    ),
                    tint = if (isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun DraftBadgePill(
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        label = {
            Text(
                text = stringResource(StringsR.string.entries_badge_draft),
                style = journalFonts.chipLabel,
                maxLines = 1,
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        border = null,
    )
}

@Composable
private fun MoodPillBadge(
    mood: Mood,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    SuggestionChip(
        onClick = onClick,
        label = {
            Text(
                text = "${mood.emoji} ${mood.localizedLabel()}",
                style = journalFonts.chipLabel,
                maxLines = 1,
            )
        },
        colors = SuggestionChipDefaults.suggestionChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = null,
    )
}

@Composable
private fun EntryCardFooter(
    isDraft: Boolean,
    mood: Mood?,
    tags: List<Tag>,
    wordCount: Int,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    val visibleTags = remember(tags) { tags.take(MaxVisibleTags) }
    val overflowCount = (tags.size - MaxVisibleTags).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .blockParentHorizontalSwipe()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isDraft) {
                DraftBadgePill(
                    journalFonts = journalFonts,
                    onClick = onClick,
                )
            }
            if (mood != null) {
                MoodPillBadge(
                    mood = mood,
                    journalFonts = journalFonts,
                    onClick = onClick,
                )
            }
            visibleTags.forEach { tag ->
                CompactTagBadge(
                    label = "#${tag.name}",
                    journalFonts = journalFonts,
                    onClick = onClick,
                )
            }
            if (overflowCount > 0) {
                CompactTagBadge(
                    label = "+$overflowCount",
                    journalFonts = journalFonts,
                    onClick = onClick,
                )
            }
        }
        if (wordCount > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatWordCountLabel(wordCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private fun Modifier.blockParentHorizontalSwipe(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        var totalDx = 0f
        var totalDy = 0f
        var lockedHorizontal = false
        val touchSlop = viewConfiguration.touchSlop

        do {
            val event = awaitPointerEvent(pass = PointerEventPass.Main)
            val change = event.changes.firstOrNull() ?: break
            val delta = change.positionChangeIgnoreConsumed()
            totalDx += delta.x
            totalDy += delta.y

            if (!lockedHorizontal && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                if (abs(totalDx) > abs(totalDy)) {
                    lockedHorizontal = true
                } else {
                    break
                }
            }
            if (lockedHorizontal) {
                change.consume()
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
private fun SongBadgePill(
    label: String,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        label = {
            Text(
                text = label,
                style = journalFonts.chipLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        ),
        border = null,
    )
}

@Composable
private fun AudioBadgePill(
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        label = {
            Text(
                text = stringResource(StringsR.string.entries_quick_audio),
                style = journalFonts.chipLabel,
                maxLines = 1,
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        ),
        border = null,
    )
}

@Composable
private fun DrawingBadgePill(
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Draw,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        label = {
            Text(
                text = stringResource(StringsR.string.entries_quick_drawing),
                style = journalFonts.chipLabel,
                maxLines = 1,
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leadingIconContentColor = MaterialTheme.colorScheme.primary,
        ),
        border = null,
    )
}

@Composable
private fun CompactTagBadge(
    label: String,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    SuggestionChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = journalFonts.chipLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = SuggestionChipDefaults.suggestionChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = null,
    )
}
