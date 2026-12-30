package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import java.text.NumberFormat
import java.util.Locale

data class ContextBadgeItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun ContextBadgesRow(
    locationLabel: String?,
    stepsCount: Int?,
    sleepMinutes: Int?,
    activeMinutes: Int?,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    onLocationClick: (() -> Unit)? = null,
    onHealthClick: (() -> Unit)? = null,
) {
    val badges = remember(locationLabel, stepsCount, sleepMinutes, activeMinutes) {
        buildList {
            if (!locationLabel.isNullOrBlank()) {
                add(
                    ContextBadgeItem(
                        id = "location",
                        label = locationLabel.trim(),
                        icon = Icons.Rounded.LocationOn,
                    ),
                )
            }
            if (stepsCount != null && stepsCount > 0) {
                add(
                    ContextBadgeItem(
                        id = "steps",
                        label = "${formatSteps(stepsCount)} pasos",
                        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    ),
                )
            }
            if (sleepMinutes != null && sleepMinutes > 0) {
                add(
                    ContextBadgeItem(
                        id = "sleep",
                        label = formatSleepDuration(sleepMinutes),
                        icon = Icons.Rounded.Bedtime,
                    ),
                )
            }
            if (activeMinutes != null && activeMinutes > 0) {
                add(
                    ContextBadgeItem(
                        id = "active",
                        label = "$activeMinutes min",
                        icon = Icons.Rounded.Bolt,
                    ),
                )
            }
        }
    }

    if (badges.isEmpty()) return

    val chipLabelStyle = LocalJournalFonts.current.chipLabel

    val rowModifier = if (scrollable) {
        modifier.horizontalScroll(rememberScrollState())
    } else {
        modifier
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        badges.forEach { badge ->
            val onClick = if (badge.id == "location") onLocationClick else onHealthClick
            ContextBadgePill(
                item = badge,
                labelStyle = chipLabelStyle,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun ContextBadgePill(
    item: ContextBadgeItem,
    labelStyle: androidx.compose.ui.text.TextStyle,
    onClick: (() -> Unit)?,
) {
    AssistChip(
        onClick = onClick ?: {},
        label = {
            Text(
                text = item.label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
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

private fun formatSteps(steps: Int): String =
    NumberFormat.getIntegerInstance(Locale.US).format(steps)

private fun formatSleepDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}
