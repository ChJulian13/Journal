package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.EntryBackgroundLayer
import com.chjulian.journal.designsystem.component.ExpressiveMediaThumbnail
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.designsystem.theme.resolveEntryJournalFonts
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.feature.entries.ui.extractChecklistPreview
import com.chjulian.journal.feature.entries.ui.formatDayMonthShort
import com.chjulian.journal.feature.entries.ui.localizedLabel
import com.chjulian.journal.feature.entries.ui.resolveMediaItems
import com.chjulian.journal.feature.entries.ui.stripMarkdown
import com.chjulian.journal.resources.R as StringsR
import kotlin.math.roundToInt

internal val EntryMasonryCardShape = RoundedCornerShape(22.dp)

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun JournalEntryMasonryCard(
    entry: JournalEntry,
    filesDirPath: String,
    isSelected: Boolean,
    isRadialActive: Boolean,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
    onLongPress: (IntRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var cardBoundsInRoot by remember { mutableStateOf(IntRect.Zero) }

    val excerpt = remember(entry.bodyMarkdown) { stripMarkdown(entry.bodyMarkdown) }
    val checklistPreview = remember(entry.bodyMarkdown) {
        extractChecklistPreview(entry.bodyMarkdown, maxItems = 5)
    }
    val mediaItems = remember(entry.attachments, filesDirPath) {
        resolveMediaItems(entry.attachments, filesDirPath)
    }
    val hasAudio = remember(entry.attachments) {
        entry.attachments.any { it.type == MediaType.AUDIO }
    }
    val hasDrawings = entry.drawings.isNotEmpty()
    val hasSongs = entry.songs.isNotEmpty()
    val shortDate = remember(entry.createdAtEpochMs) {
        formatDayMonthShort(entry.createdAtEpochMs)
    }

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
        isSelected -> cardColorScheme.secondaryContainer.copy(alpha = 0.45f)
        entry.isDraft -> cardColorScheme.primaryContainer.copy(alpha = 0.26f)
        seedArgb != null -> cardColorScheme.primaryContainer.copy(alpha = 0.34f)
        else -> cardColorScheme.surfaceContainerLow
    }
    val border = when {
        isRadialActive -> null
        isSelected -> BorderStroke(width = 2.dp, color = cardColorScheme.primary)
        entry.isDraft -> BorderStroke(
            width = 1.4.dp,
            color = cardColorScheme.primary.copy(alpha = 0.5f),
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
    val checklistItems = checklistPreview.first
    val checklistRemaining = checklistPreview.second
    val showCompactBadges = entry.isDraft || hasSongs || entry.mood != null || entry.tags.isNotEmpty()

    MaterialTheme(colorScheme = cardColorScheme) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    val bounds = coords.boundsInRoot()
                    cardBoundsInRoot = IntRect(
                        left = bounds.left.roundToInt(),
                        top = bounds.top.roundToInt(),
                        right = bounds.right.roundToInt(),
                        bottom = bounds.bottom.roundToInt(),
                    )
                },
            shape = EntryMasonryCardShape,
            color = containerColor,
            tonalElevation = if (isRadialActive || isSelected) 4.dp else 1.dp,
            border = border,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(EntryMasonryCardShape)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClickLabel = stringResource(StringsR.string.entries_masonry_long_press_label),
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress(cardBoundsInRoot)
                        },
                    ),
            ) {
                if (entry.style.backgroundStyle != EntryBackgroundStyle.NONE) {
                    EntryBackgroundLayer(
                        preset = entry.style.backgroundStyle.toBackgroundPreset(),
                        compact = true,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (mediaItems.isNotEmpty()) {
                        ExpressiveMediaThumbnail(
                            item = mediaItems.first(),
                            extraCount = mediaItems.size - 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (mediaItems.size > 1) 148.dp else 132.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (entry.title.isNotBlank()) {
                            Text(
                                text = entry.title,
                                style = contentFonts.entryTitle.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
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

                        if (checklistItems.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                checklistItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (item.checked) {
                                                Icons.Rounded.CheckBox
                                            } else {
                                                Icons.Rounded.CheckBoxOutlineBlank
                                            },
                                            contentDescription = null,
                                            tint = if (item.checked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = item.text,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = if (item.checked) {
                                                    TextDecoration.LineThrough
                                                } else {
                                                    TextDecoration.None
                                                },
                                            ),
                                            color = if (item.checked) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (checklistRemaining > 0) {
                                    Text(
                                        text = stringResource(StringsR.string.entries_checklist_more, checklistRemaining),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else if (excerpt.isNotBlank()) {
                            Text(
                                text = excerpt,
                                style = contentFonts.entryBody.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (mediaItems.isEmpty()) 5 else 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (showCompactBadges) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (entry.isDraft) {
                                    MasonryMiniPill(
                                        text = stringResource(StringsR.string.entries_badge_draft),
                                        icon = Icons.Rounded.EditNote,
                                        isAccent = true,
                                    )
                                }
                                val mood = entry.mood
                                if (hasSongs) {
                                    MasonryMiniPill(
                                        text = entry.songs.first().title,
                                        icon = Icons.Rounded.MusicNote,
                                        isAccent = false,
                                    )
                                } else if (mood != null) {
                                    MasonryMiniPill(
                                        text = mood.localizedLabel(),
                                        icon = null,
                                        isAccent = false,
                                    )
                                }
                                if (!entry.isDraft && entry.tags.isNotEmpty() && !hasSongs) {
                                    MasonryMiniPill(
                                        text = "#${entry.tags.first().name}",
                                        icon = null,
                                        isAccent = false,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = shortDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (hasAudio) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(StringsR.string.entries_attachment_audio_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            if (hasDrawings) {
                                Icon(
                                    imageVector = Icons.Rounded.Draw,
                                    contentDescription = stringResource(StringsR.string.entries_attachment_drawing_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            if (entry.isFavorite) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = stringResource(StringsR.string.entries_favorite_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasonryMiniPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    isAccent: Boolean,
) {
    val containerColor = if (isAccent) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
    }
    val contentColor = if (isAccent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
