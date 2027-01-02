package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.ExpressiveMediaThumbnail
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.designsystem.theme.resolveEntryJournalFonts
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.feature.entries.ui.formatDayNumber
import com.chjulian.journal.feature.entries.ui.formatMonthShort
import com.chjulian.journal.feature.entries.ui.localizedLabel
import com.chjulian.journal.feature.entries.ui.resolveMediaItems
import com.chjulian.journal.feature.entries.ui.stripMarkdown
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JournalEntryListRow(
    entry: JournalEntry,
    index: Int,
    count: Int,
    filesDirPath: String,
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
    val dayNumber = remember(entry.createdAtEpochMs) { formatDayNumber(entry.createdAtEpochMs) }
    val monthShort = remember(entry.createdAtEpochMs) { formatMonthShort(entry.createdAtEpochMs) }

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
        seedArgb != null -> cardColorScheme.primaryContainer.copy(alpha = 0.22f)
        else -> cardColorScheme.surfaceContainerLow
    }
    val border = when {
        isSelected -> BorderStroke(width = 2.dp, color = cardColorScheme.primary)
        entry.isDraft -> BorderStroke(
            width = 1.2.dp,
            color = cardColorScheme.primary.copy(alpha = 0.45f),
        )
        else -> null
    }
    val contentFonts = if (entry.style.fontStyle != EntryFontStyle.SANS) {
        remember(entry.style.fontStyle) {
            resolveEntryJournalFonts(entry.style.fontStyle.toFontPreset())
        }
    } else {
        journalFonts
    }
    val rowShape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val hasTitle = entry.title.isNotBlank() || entry.isDraft
    val hasMeta = entry.isDraft || entry.mood != null || entry.tags.isNotEmpty() ||
        hasAudio || hasDrawings || hasSongs

    MaterialTheme(colorScheme = cardColorScheme) {
        Surface(
            onClick = onClick,
            shape = rowShape,
            color = containerColor,
            border = border,
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.width(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = dayNumber,
                        style = journalFonts.editorialDate.copy(
                            fontSize = 20.sp,
                            lineHeight = 22.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = monthShort,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (entry.title.isNotBlank()) {
                        Text(
                            text = entry.title,
                            style = contentFonts.entryTitle.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (entry.isDraft) {
                        Text(
                            text = stringResource(StringsR.string.entries_untitled_draft),
                            style = contentFonts.entryTitle.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (excerpt.isNotBlank()) {
                        Text(
                            text = excerpt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (hasTitle) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (hasMeta) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 1.dp),
                        ) {
                            val mood = entry.mood
                            if (entry.isDraft) {
                                val draftLabel = stringResource(StringsR.string.entries_badge_draft)
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = draftLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = draftLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            } else if (mood != null) {
                                Text(
                                    text = mood.localizedLabel(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            entry.tags.firstOrNull()?.let { firstTag ->
                                Text(
                                    text = "#${firstTag.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (hasSongs) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = stringResource(StringsR.string.entries_attachment_song_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            if (hasAudio) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(StringsR.string.entries_attachment_audio_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            if (hasDrawings) {
                                Icon(
                                    imageVector = Icons.Rounded.Draw,
                                    contentDescription = stringResource(StringsR.string.entries_attachment_drawing_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                if (mediaItems.isNotEmpty()) {
                    ExpressiveMediaThumbnail(
                        item = mediaItems.first(),
                        extraCount = mediaItems.size - 1,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (entry.isFavorite) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (entry.isFavorite) {
                                StringsR.string.entries_action_unfavorite
                            } else {
                                StringsR.string.entries_action_favorite
                            },
                        ),
                        tint = if (entry.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
