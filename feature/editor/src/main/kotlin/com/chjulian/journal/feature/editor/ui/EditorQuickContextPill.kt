package com.chjulian.journal.feature.editor.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.resources.R as StringsR

private val PillInnerHeight = 40.dp
private val PillOuterPadding = 6.dp
private val PillItemSpacing = 6.dp

@Composable
fun EditorQuickContextPill(
    selectedMood: Mood?,
    isMoodExpanded: Boolean,
    tagCount: Int,
    onToggleMood: () -> Unit,
    onOpenTags: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val moodActive = isMoodExpanded || selectedMood != null
    val tagsActive = tagCount > 0

    val moodContainerColor by animateColorAsState(
        targetValue = if (moodActive) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
        label = "quick_mood_container",
    )
    val moodContentColor by animateColorAsState(
        targetValue = if (moodActive) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        label = "quick_mood_content",
    )
    val tagContainerColor by animateColorAsState(
        targetValue = if (tagsActive) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
        label = "quick_tag_container",
    )
    val tagContentColor by animateColorAsState(
        targetValue = if (tagsActive) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        label = "quick_tag_content",
    )
    val tagLabel = if (tagCount > 0) {
        stringResource(StringsR.string.editor_context_topic_count, tagCount)
    } else {
        stringResource(StringsR.string.editor_context_topic)
    }
    val moodDescription = selectedMood?.let {
        stringResource(StringsR.string.editor_context_mood_selected_cd, stringResource(it.labelRes()))
    } ?: stringResource(StringsR.string.editor_context_mood_select_cd)

    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides PillInnerHeight) {
            Row(
                modifier = Modifier.padding(PillOuterPadding),
                horizontalArrangement = Arrangement.spacedBy(PillItemSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onToggleMood,
                    shape = CircleShape,
                    color = moodContainerColor,
                    contentColor = moodContentColor,
                    modifier = Modifier
                        .size(PillInnerHeight)
                        .semantics {
                            role = Role.Button
                            contentDescription = moodDescription
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selectedMood != null) {
                            Text(
                                text = selectedMood.emoji,
                                fontSize = 18.sp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenTags,
                    shape = CircleShape,
                    color = tagContainerColor,
                    contentColor = tagContentColor,
                    modifier = Modifier
                        .height(PillInnerHeight)
                        .semantics {
                            role = Role.Button
                            contentDescription = tagLabel
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tagLabel,
                            style = LocalJournalFonts.current.chipLabel,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
