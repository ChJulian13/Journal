package com.chjulian.journal.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JournalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    seedColor: Color? = null,
    pureBlackDark: Boolean = false,
    fontPreset: AppFontPreset = AppFontPreset.GOOGLE_SANS_FLEX,
    content: @Composable () -> Unit,
) {
    val baseColorScheme = when {
        seedColor != null -> remember(seedColor, darkTheme) {
            buildSeededColorScheme(seedColor = seedColor, darkTheme = darkTheme)
        }
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> JournalDarkColorScheme
        else -> JournalLightColorScheme
    }
    val colorScheme = if (darkTheme && pureBlackDark) {
        remember(baseColorScheme) { baseColorScheme.toPureBlackOled() }
    } else {
        baseColorScheme
    }
    val typography = remember(fontPreset) { resolveAppTypography(fontPreset) }
    val journalFonts = remember(fontPreset) { resolveAppJournalFonts(fontPreset) }

    // Status and navigation bar icon contrast is handled by ComponentActivity.enableEdgeToEdge()
    CompositionLocalProvider(LocalJournalFonts provides journalFonts) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = JournalShapes,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
