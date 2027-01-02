package com.chjulian.journal.feature.habits.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.resources.R as StringsR

internal enum class ActionPlanField {
    IDENTITY,
    CUE,
    MOTIVATION,
    FRICTION,
    REWARD,
}

internal data class ActionPlanFieldTemplate(
    val field: ActionPlanField,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val placeholderRes: Int,
    val icon: ImageVector,
    val suggestionResIds: List<Int>,
)

internal fun actionPlanTemplatesFor(direction: HabitDirection): List<ActionPlanFieldTemplate> =
    when (direction) {
        HabitDirection.BUILD -> listOf(
            ActionPlanFieldTemplate(
                field = ActionPlanField.IDENTITY,
                titleRes = StringsR.string.habits_plan_build_identity_title,
                subtitleRes = StringsR.string.habits_plan_build_identity_subtitle,
                placeholderRes = StringsR.string.habits_plan_build_identity_placeholder,
                icon = Icons.Rounded.Person,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_build_identity_s1,
                    StringsR.string.habits_plan_build_identity_s2,
                    StringsR.string.habits_plan_build_identity_s3,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.CUE,
                titleRes = StringsR.string.habits_plan_build_cue_title,
                subtitleRes = StringsR.string.habits_plan_build_cue_subtitle,
                placeholderRes = StringsR.string.habits_plan_build_cue_placeholder,
                icon = Icons.Rounded.LocationOn,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_build_cue_s1,
                    StringsR.string.habits_plan_build_cue_s2,
                    StringsR.string.habits_plan_build_cue_s3,
                    StringsR.string.habits_plan_build_cue_s4,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.MOTIVATION,
                titleRes = StringsR.string.habits_plan_build_motivation_title,
                subtitleRes = StringsR.string.habits_plan_build_motivation_subtitle,
                placeholderRes = StringsR.string.habits_plan_build_motivation_placeholder,
                icon = Icons.Rounded.Favorite,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_build_motivation_s1,
                    StringsR.string.habits_plan_build_motivation_s2,
                    StringsR.string.habits_plan_build_motivation_s3,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.FRICTION,
                titleRes = StringsR.string.habits_plan_build_friction_title,
                subtitleRes = StringsR.string.habits_plan_build_friction_subtitle,
                placeholderRes = StringsR.string.habits_plan_build_friction_placeholder,
                icon = Icons.Rounded.Bolt,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_build_friction_s1,
                    StringsR.string.habits_plan_build_friction_s2,
                    StringsR.string.habits_plan_build_friction_s3,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.REWARD,
                titleRes = StringsR.string.habits_plan_build_reward_title,
                subtitleRes = StringsR.string.habits_plan_build_reward_subtitle,
                placeholderRes = StringsR.string.habits_plan_build_reward_placeholder,
                icon = Icons.Rounded.Celebration,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_build_reward_s1,
                    StringsR.string.habits_plan_build_reward_s2,
                    StringsR.string.habits_plan_build_reward_s3,
                ),
            ),
        )

        HabitDirection.QUIT -> listOf(
            ActionPlanFieldTemplate(
                field = ActionPlanField.IDENTITY,
                titleRes = StringsR.string.habits_plan_quit_identity_title,
                subtitleRes = StringsR.string.habits_plan_quit_identity_subtitle,
                placeholderRes = StringsR.string.habits_plan_quit_identity_placeholder,
                icon = Icons.Rounded.Person,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_quit_identity_s1,
                    StringsR.string.habits_plan_quit_identity_s2,
                    StringsR.string.habits_plan_quit_identity_s3,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.CUE,
                titleRes = StringsR.string.habits_plan_quit_cue_title,
                subtitleRes = StringsR.string.habits_plan_quit_cue_subtitle,
                placeholderRes = StringsR.string.habits_plan_quit_cue_placeholder,
                icon = Icons.Rounded.VisibilityOff,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_quit_cue_s1,
                    StringsR.string.habits_plan_quit_cue_s2,
                    StringsR.string.habits_plan_quit_cue_s3,
                    StringsR.string.habits_plan_quit_cue_s4,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.MOTIVATION,
                titleRes = StringsR.string.habits_plan_quit_motivation_title,
                subtitleRes = StringsR.string.habits_plan_quit_motivation_subtitle,
                placeholderRes = StringsR.string.habits_plan_quit_motivation_placeholder,
                icon = Icons.Rounded.AutoAwesome,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_quit_motivation_s1,
                    StringsR.string.habits_plan_quit_motivation_s2,
                    StringsR.string.habits_plan_quit_motivation_s3,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.FRICTION,
                titleRes = StringsR.string.habits_plan_quit_friction_title,
                subtitleRes = StringsR.string.habits_plan_quit_friction_subtitle,
                placeholderRes = StringsR.string.habits_plan_quit_friction_placeholder,
                icon = Icons.Rounded.Block,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_quit_friction_s1,
                    StringsR.string.habits_plan_quit_friction_s2,
                    StringsR.string.habits_plan_quit_friction_s3,
                    StringsR.string.habits_plan_quit_friction_s4,
                ),
            ),
            ActionPlanFieldTemplate(
                field = ActionPlanField.REWARD,
                titleRes = StringsR.string.habits_plan_quit_reward_title,
                subtitleRes = StringsR.string.habits_plan_quit_reward_subtitle,
                placeholderRes = StringsR.string.habits_plan_quit_reward_placeholder,
                icon = Icons.Rounded.Handshake,
                suggestionResIds = listOf(
                    StringsR.string.habits_plan_quit_reward_s1,
                    StringsR.string.habits_plan_quit_reward_s2,
                    StringsR.string.habits_plan_quit_reward_s3,
                ),
            ),
        )
    }
