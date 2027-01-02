package com.chjulian.journal.feature.widget

import android.content.Context
import android.content.Intent

const val EXTRA_OPEN_NEW_ENTRY = "com.chjulian.journal.extra.OPEN_NEW_ENTRY"
const val EXTRA_OPEN_PROMPTS = "com.chjulian.journal.extra.OPEN_PROMPTS"
const val EXTRA_QUICK_MOOD_LEVEL = "com.chjulian.journal.extra.QUICK_MOOD_LEVEL"
const val EXTRA_QUICK_ACTION = "com.chjulian.journal.extra.QUICK_ACTION"
const val EXTRA_OPEN_HABITS_TAB = "com.chjulian.journal.extra.OPEN_HABITS_TAB"
const val EXTRA_OPEN_NEW_HABIT = "com.chjulian.journal.extra.OPEN_NEW_HABIT"
const val EXTRA_OPEN_HABIT_ID = "com.chjulian.journal.EXTRA_OPEN_HABIT_ID"

const val QUICK_ACTION_CHECKLIST = "CHECKLIST"
const val QUICK_ACTION_AUDIO = "AUDIO"
const val QUICK_ACTION_DRAWING = "DRAWING"
const val QUICK_ACTION_CAMERA = "CAMERA"

fun createLaunchIntent(
    context: Context,
    openNewEntry: Boolean = false,
    openPrompts: Boolean = false,
    moodLevel: Int? = null,
    quickAction: String? = null,
): Intent {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?: Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }

    return launchIntent.apply {
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )
        putExtra(EXTRA_OPEN_NEW_ENTRY, openNewEntry || quickAction != null)
        putExtra(EXTRA_OPEN_PROMPTS, openPrompts)
        if (moodLevel != null) {
            putExtra(EXTRA_QUICK_MOOD_LEVEL, moodLevel)
        }
        if (quickAction != null) {
            putExtra(EXTRA_QUICK_ACTION, quickAction)
        }
    }
}

fun createHabitsLaunchIntent(
    context: Context,
    openNewHabit: Boolean = false,
    habitId: String? = null,
): Intent {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?: Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }

    return launchIntent.apply {
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )
        when {
            !habitId.isNullOrBlank() -> putExtra(EXTRA_OPEN_HABIT_ID, habitId)
            openNewHabit -> putExtra(EXTRA_OPEN_NEW_HABIT, true)
            else -> putExtra(EXTRA_OPEN_HABITS_TAB, true)
        }
    }
}
