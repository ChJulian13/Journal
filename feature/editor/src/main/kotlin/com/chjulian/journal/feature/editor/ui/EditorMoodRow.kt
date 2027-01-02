package com.chjulian.journal.feature.editor.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveMoodSelector
import com.chjulian.journal.designsystem.component.MoodChoice
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.resources.R as StringsR

@Composable
fun EditorMoodRow(
    expanded: Boolean,
    selectedMood: Mood?,
    onSelectMood: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val moodChoices = remember(context) {
        Mood.entries.map { mood ->
            MoodChoice(
                level = mood.level,
                emoji = mood.emoji,
                label = context.getString(mood.labelRes()),
            )
        }
    }

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.editor_mood_prompt),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ExpressiveMoodSelector(
                moods = moodChoices,
                selectedLevel = selectedMood?.level,
                onSelectMood = onSelectMood,
            )
        }
    }
}
