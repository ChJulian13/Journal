package com.chjulian.journal.feature.editor.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EditorHeaderMeta(
    createdAtEpochMs: Long,
    centered: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val fonts = LocalJournalFonts.current
    val locale = Locale.getDefault()
    val formattedDate = remember(createdAtEpochMs, locale) {
        if (createdAtEpochMs <= 0L) {
            ""
        } else {
            val pattern = DateFormat.getBestDateTimePattern(locale, "EEEMMMdyyyy")
            val formatter = SimpleDateFormat(pattern, locale)
            formatter.format(Date(createdAtEpochMs))
                .replace(".", "")
                .replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase(locale) else char.toString()
                }
        }
    }

    if (formattedDate.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarToday,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(end = 6.dp)
                .size(16.dp),
        )
        Text(
            text = formattedDate,
            style = fonts.editorialDate,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
