package com.chjulian.journal.feature.profile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveMilestoneBadge
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.domain.model.ProfileMilestone
import com.chjulian.journal.resources.R as StringsR

private val MilestoneCardShape = RoundedCornerShape(24.dp)

@Composable
internal fun ProfileMilestonesStrip(
    milestones: List<ProfileMilestone>,
    modifier: Modifier = Modifier,
) {
    if (milestones.isEmpty()) return
    val unlockedCount = remember(milestones) { milestones.count { it.unlocked } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedListSectionHeader(title = stringResource(StringsR.string.profile_milestones_title))
            Text(
                text = stringResource(
                    StringsR.string.profile_milestones_unlocked_summary,
                    unlockedCount,
                    milestones.size,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp),
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = milestones,
                key = { it.type.name },
                contentType = { "milestone_card" },
            ) { milestone ->
                MilestoneCard(milestone = milestone)
            }
        }
    }
}

@Composable
private fun MilestoneCard(milestone: ProfileMilestone) {
    val (shapeToken, icon) = remember(milestone.type) { milestone.type.toBadgeVisual() }
    val statusText = if (milestone.unlocked) {
        stringResource(StringsR.string.profile_milestone_completed)
    } else {
        stringResource(
            StringsR.string.profile_counter,
            milestone.progressCurrent,
            milestone.progressTarget,
        )
    }

    Surface(
        shape = MilestoneCardShape,
        color = if (milestone.unlocked) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = if (milestone.unlocked) 2.dp else 0.dp,
        modifier = Modifier.width(146.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveMilestoneBadge(
                shapeToken = shapeToken,
                icon = icon,
                unlocked = milestone.unlocked,
                size = 54.dp,
                unlockedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                unlockedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            Text(
                text = stringResource(milestone.type.titleRes()),
                style = MaterialTheme.typography.titleSmall,
                color = if (milestone.unlocked) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(milestone.type.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Surface(
                shape = CircleShape,
                color = if (milestone.unlocked) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (milestone.unlocked) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
