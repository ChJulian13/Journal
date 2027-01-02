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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.resources.R as StringsR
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
    val locale = Locale.getDefault()
    val stepsLabel = if (stepsCount != null && stepsCount > 0) {
        pluralStringResource(
            StringsR.plurals.ds_context_steps,
            stepsCount,
            formatSteps(stepsCount, locale),
        )
    } else {
        null
    }
    val sleepLabel = if (sleepMinutes != null && sleepMinutes > 0) {
        formatSleepDuration(sleepMinutes)
    } else {
        null
    }
    val activeLabel = if (activeMinutes != null && activeMinutes > 0) {
        stringResource(StringsR.string.ds_context_active_minutes, activeMinutes)
    } else {
        null
    }

    val badges = remember(locationLabel, stepsLabel, sleepLabel, activeLabel) {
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
            if (stepsLabel != null) {
                add(
                    ContextBadgeItem(
                        id = "steps",
                        label = stepsLabel,
                        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    ),
                )
            }
            if (sleepLabel != null) {
                add(
                    ContextBadgeItem(
                        id = "sleep",
                        label = sleepLabel,
                        icon = Icons.Rounded.Bedtime,
                    ),
                )
            }
            if (activeLabel != null) {
                add(
                    ContextBadgeItem(
                        id = "active",
                        label = activeLabel,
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

private fun formatSteps(steps: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).format(steps)

@Composable
private fun formatSleepDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> stringResource(
            StringsR.string.ds_context_sleep_hours_minutes,
            hours,
            minutes,
        )
        hours > 0 -> stringResource(StringsR.string.ds_context_sleep_hours, hours)
        else -> stringResource(StringsR.string.ds_context_sleep_minutes, minutes)
    }
}
