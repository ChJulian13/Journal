package com.chjulian.journal.feature.editor.ui

import android.content.Context
import androidx.annotation.StringRes
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.resources.R as StringsR

@StringRes
internal fun Mood.labelRes(): Int = when (this) {
    Mood.VERY_BAD -> StringsR.string.editor_mood_very_bad
    Mood.BAD -> StringsR.string.editor_mood_bad
    Mood.NEUTRAL -> StringsR.string.editor_mood_neutral
    Mood.GOOD -> StringsR.string.editor_mood_good
    Mood.GREAT -> StringsR.string.editor_mood_great
}

@StringRes
internal fun EntryFontStyle.labelRes(): Int = when (this) {
    EntryFontStyle.SANS -> StringsR.string.editor_font_sans
    EntryFontStyle.SERIF -> StringsR.string.editor_font_serif
    EntryFontStyle.ROUNDED -> StringsR.string.editor_font_rounded
    EntryFontStyle.CONDENSED -> StringsR.string.editor_font_condensed
    EntryFontStyle.MONO -> StringsR.string.editor_font_mono
    EntryFontStyle.CURSIVE -> StringsR.string.editor_font_cursive
}

@StringRes
internal fun EntryColorTheme.labelRes(): Int = when (this) {
    EntryColorTheme.DEFAULT -> StringsR.string.editor_color_default
    EntryColorTheme.ROSE -> StringsR.string.editor_color_rose
    EntryColorTheme.LAVENDER -> StringsR.string.editor_color_lavender
    EntryColorTheme.SKY -> StringsR.string.editor_color_sky
    EntryColorTheme.MINT -> StringsR.string.editor_color_mint
    EntryColorTheme.SAGE -> StringsR.string.editor_color_sage
    EntryColorTheme.AMBER -> StringsR.string.editor_color_amber
    EntryColorTheme.PEACH -> StringsR.string.editor_color_peach
}

@StringRes
internal fun EntryLayoutStyle.labelRes(): Int = when (this) {
    EntryLayoutStyle.STANDARD -> StringsR.string.editor_layout_standard
    EntryLayoutStyle.CENTERED -> StringsR.string.editor_layout_centered
    EntryLayoutStyle.MEDIA_FIRST -> StringsR.string.editor_layout_media_first
}

@StringRes
internal fun EntryBackgroundStyle.labelRes(): Int = when (this) {
    EntryBackgroundStyle.NONE -> StringsR.string.editor_bg_none
    EntryBackgroundStyle.SUNSET_ARCHES -> StringsR.string.editor_bg_sunset_arches
    EntryBackgroundStyle.BOTANICAL -> StringsR.string.editor_bg_botanical
    EntryBackgroundStyle.STARRY_NIGHT -> StringsR.string.editor_bg_starry_night
    EntryBackgroundStyle.WAVES -> StringsR.string.editor_bg_waves
    EntryBackgroundStyle.EXPRESSIVE_SHAPES -> StringsR.string.editor_bg_expressive_shapes
    EntryBackgroundStyle.NOTEBOOK_LINED -> StringsR.string.editor_bg_notebook_lined
    EntryBackgroundStyle.DOT_GRID -> StringsR.string.editor_bg_dot_grid
    EntryBackgroundStyle.MOUNTAINS -> StringsR.string.editor_bg_mountains
    EntryBackgroundStyle.RAIN -> StringsR.string.editor_bg_rain
    EntryBackgroundStyle.SAKURA -> StringsR.string.editor_bg_sakura
    EntryBackgroundStyle.CLOUDS -> StringsR.string.editor_bg_clouds
    EntryBackgroundStyle.SUNBURST -> StringsR.string.editor_bg_sunburst
    EntryBackgroundStyle.AURORA -> StringsR.string.editor_bg_aurora
    EntryBackgroundStyle.GEOMETRIC_GRID -> StringsR.string.editor_bg_geometric_grid
    EntryBackgroundStyle.PAPER_CORNERS -> StringsR.string.editor_bg_paper_corners
    EntryBackgroundStyle.LOVE_HEARTS -> StringsR.string.editor_bg_love_hearts
    EntryBackgroundStyle.LOVE_COUPLE_MW -> StringsR.string.editor_bg_love_couple_mw
    EntryBackgroundStyle.LOVE_COUPLE_WW -> StringsR.string.editor_bg_love_couple_ww
    EntryBackgroundStyle.LOVE_COUPLE_MM -> StringsR.string.editor_bg_love_couple_mm
    EntryBackgroundStyle.LOVE_PRIDE -> StringsR.string.editor_bg_love_pride
}

@StringRes
internal fun PromptCategory.labelRes(): Int = when (this) {
    PromptCategory.GRATITUDE -> StringsR.string.editor_prompt_cat_gratitude
    PromptCategory.MINDFULNESS -> StringsR.string.editor_prompt_cat_mindfulness
    PromptCategory.REFLECTION -> StringsR.string.editor_prompt_cat_reflection
    PromptCategory.GOALS -> StringsR.string.editor_prompt_cat_goals
    PromptCategory.MEMORIES -> StringsR.string.editor_prompt_cat_memories
    PromptCategory.ENERGY -> StringsR.string.editor_prompt_cat_energy
    PromptCategory.TEMPLATE -> StringsR.string.editor_prompt_cat_template
}

internal fun WritingPrompt.resolveLocalized(context: Context): WritingPrompt {
    val localizedTitle = when (id) {
        "grat_1" -> context.getString(StringsR.string.editor_prompt_grat_1_title)
        "grat_2" -> context.getString(StringsR.string.editor_prompt_grat_2_title)
        "grat_3" -> context.getString(StringsR.string.editor_prompt_grat_3_title)
        "grat_4" -> context.getString(StringsR.string.editor_prompt_grat_4_title)
        "mind_1" -> context.getString(StringsR.string.editor_prompt_mind_1_title)
        "mind_2" -> context.getString(StringsR.string.editor_prompt_mind_2_title)
        "mind_3" -> context.getString(StringsR.string.editor_prompt_mind_3_title)
        "mind_4" -> context.getString(StringsR.string.editor_prompt_mind_4_title)
        "refl_1" -> context.getString(StringsR.string.editor_prompt_refl_1_title)
        "refl_2" -> context.getString(StringsR.string.editor_prompt_refl_2_title)
        "refl_3" -> context.getString(StringsR.string.editor_prompt_refl_3_title)
        "refl_4" -> context.getString(StringsR.string.editor_prompt_refl_4_title)
        "goal_1" -> context.getString(StringsR.string.editor_prompt_goal_1_title)
        "goal_2" -> context.getString(StringsR.string.editor_prompt_goal_2_title)
        "goal_3" -> context.getString(StringsR.string.editor_prompt_goal_3_title)
        "goal_4" -> context.getString(StringsR.string.editor_prompt_goal_4_title)
        "mem_1" -> context.getString(StringsR.string.editor_prompt_mem_1_title)
        "mem_2" -> context.getString(StringsR.string.editor_prompt_mem_2_title)
        "mem_3" -> context.getString(StringsR.string.editor_prompt_mem_3_title)
        "mem_4" -> context.getString(StringsR.string.editor_prompt_mem_4_title)
        "ener_1" -> context.getString(StringsR.string.editor_prompt_ener_1_title)
        "ener_2" -> context.getString(StringsR.string.editor_prompt_ener_2_title)
        "ener_3" -> context.getString(StringsR.string.editor_prompt_ener_3_title)
        "ener_4" -> context.getString(StringsR.string.editor_prompt_ener_4_title)
        "tpl_morning" -> context.getString(StringsR.string.editor_prompt_tpl_morning_title)
        "tpl_evening" -> context.getString(StringsR.string.editor_prompt_tpl_evening_title)
        "tpl_gratitude" -> context.getString(StringsR.string.editor_prompt_tpl_gratitude_title)
        "tpl_weekly" -> context.getString(StringsR.string.editor_prompt_tpl_weekly_title)
        else -> title
    }
    val localizedText = when (id) {
        "grat_1" -> context.getString(StringsR.string.editor_prompt_grat_1_text)
        "grat_2" -> context.getString(StringsR.string.editor_prompt_grat_2_text)
        "grat_3" -> context.getString(StringsR.string.editor_prompt_grat_3_text)
        "grat_4" -> context.getString(StringsR.string.editor_prompt_grat_4_text)
        "mind_1" -> context.getString(StringsR.string.editor_prompt_mind_1_text)
        "mind_2" -> context.getString(StringsR.string.editor_prompt_mind_2_text)
        "mind_3" -> context.getString(StringsR.string.editor_prompt_mind_3_text)
        "mind_4" -> context.getString(StringsR.string.editor_prompt_mind_4_text)
        "refl_1" -> context.getString(StringsR.string.editor_prompt_refl_1_text)
        "refl_2" -> context.getString(StringsR.string.editor_prompt_refl_2_text)
        "refl_3" -> context.getString(StringsR.string.editor_prompt_refl_3_text)
        "refl_4" -> context.getString(StringsR.string.editor_prompt_refl_4_text)
        "goal_1" -> context.getString(StringsR.string.editor_prompt_goal_1_text)
        "goal_2" -> context.getString(StringsR.string.editor_prompt_goal_2_text)
        "goal_3" -> context.getString(StringsR.string.editor_prompt_goal_3_text)
        "goal_4" -> context.getString(StringsR.string.editor_prompt_goal_4_text)
        "mem_1" -> context.getString(StringsR.string.editor_prompt_mem_1_text)
        "mem_2" -> context.getString(StringsR.string.editor_prompt_mem_2_text)
        "mem_3" -> context.getString(StringsR.string.editor_prompt_mem_3_text)
        "mem_4" -> context.getString(StringsR.string.editor_prompt_mem_4_text)
        "ener_1" -> context.getString(StringsR.string.editor_prompt_ener_1_text)
        "ener_2" -> context.getString(StringsR.string.editor_prompt_ener_2_text)
        "ener_3" -> context.getString(StringsR.string.editor_prompt_ener_3_text)
        "ener_4" -> context.getString(StringsR.string.editor_prompt_ener_4_text)
        "tpl_morning" -> buildString {
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_morning_h1)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_morning_h2)).append("\n1. \n2. \n3. \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_morning_h3)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_morning_h4)).append("\n- ")
        }
        "tpl_evening" -> buildString {
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_evening_h1)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_evening_h2)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_evening_h3)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_evening_h4)).append("\n- ")
        }
        "tpl_gratitude" -> buildString {
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_gratitude_h1)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_gratitude_h2)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_gratitude_h3)).append("\n- ")
        }
        "tpl_weekly" -> buildString {
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_weekly_h1)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_weekly_h2)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_weekly_h3)).append("\n- \n\n")
            append("## ").append(context.getString(StringsR.string.editor_prompt_tpl_weekly_h4)).append("\n- ")
        }
        else -> text
    }
    return copy(title = localizedTitle, text = localizedText)
}
