package com.chjulian.journal

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.data.capsule.TimeCapsuleUnlockWorker
import com.chjulian.journal.data.reminder.HabitReminderWorker
import com.chjulian.journal.data.reminder.ReminderWorker
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.theme.AppFontPreset
import com.chjulian.journal.designsystem.theme.JournalTheme
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.feature.editor.navigation.EditorQuickStartAction
import com.chjulian.journal.feature.security.ui.LockScreen
import com.chjulian.journal.feature.settings.ui.OnboardingScreen
import com.chjulian.journal.feature.widget.EXTRA_OPEN_HABITS_TAB
import com.chjulian.journal.feature.widget.EXTRA_OPEN_NEW_ENTRY
import com.chjulian.journal.feature.widget.EXTRA_OPEN_NEW_HABIT
import com.chjulian.journal.feature.widget.EXTRA_OPEN_PROMPTS
import com.chjulian.journal.feature.widget.EXTRA_QUICK_ACTION
import com.chjulian.journal.feature.widget.EXTRA_QUICK_MOOD_LEVEL
import com.chjulian.journal.feature.widget.QUICK_ACTION_AUDIO
import com.chjulian.journal.feature.widget.QUICK_ACTION_CAMERA
import com.chjulian.journal.feature.widget.QUICK_ACTION_CHECKLIST
import com.chjulian.journal.feature.widget.QUICK_ACTION_DRAWING
import com.chjulian.journal.navigation.JournalNavShell
import dagger.hilt.android.AndroidEntryPoint

private enum class RootDestination {
    LOADING,
    ONBOARDING,
    LOCK,
    MAIN,
}

data class PendingEditorLaunch(
    val openPrompts: Boolean = false,
    val initialMoodLevel: Int? = null,
    val quickStartAction: EditorQuickStartAction? = null,
    val launchNonce: Long = 0L,
)

/**
 * Extends AppCompatActivity (subclass of FragmentActivity) so both BiometricPrompt
 * and AndroidX per-app language preferences work cleanly across API 29-37.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private var pendingEditorLaunch by mutableStateOf<PendingEditorLaunch?>(null)
    private var pendingOpenCapsules by mutableStateOf(false)
    private var pendingOpenHabitId by mutableStateOf<String?>(null)
    private var pendingOpenHabitsTab by mutableStateOf(false)
    private var pendingOpenNewHabit by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        handleIncomingIntent(intent)
        setContent {
            val state by mainViewModel.appState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDarkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(resolvedDarkTheme) {
                val barStyle = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            LaunchedEffect(state.flagSecureEnabled) {
                if (state.flagSecureEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            JournalTheme(
                darkTheme = resolvedDarkTheme,
                dynamicColor = state.colorScheme == AppColorScheme.DYNAMIC,
                seedColor = state.colorScheme.seedColorArgb?.let { Color(it) },
                pureBlackDark = state.pureBlackDark,
                fontPreset = state.appFontFamily.toFontPreset(),
            ) {
                val motionScheme = MaterialTheme.motionScheme
                val rootDestination = when {
                    !state.isReady -> RootDestination.LOADING
                    !state.onboardingCompleted -> RootDestination.ONBOARDING
                    state.isLocked -> RootDestination.LOCK
                    else -> RootDestination.MAIN
                }
                AnimatedContent(
                    targetState = rootDestination,
                    transitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                            fadeOut(motionScheme.defaultEffectsSpec())
                    },
                    label = "root_destination_transition",
                ) { destination ->
                    when (destination) {
                        RootDestination.LOADING -> Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            ExpressiveLoadingState()
                        }
                        RootDestination.ONBOARDING -> OnboardingScreen(onFinished = {})
                        RootDestination.LOCK -> LockScreen(onUnlocked = mainViewModel::onUnlocked)
                        RootDestination.MAIN -> JournalNavShell(
                            pendingEditorLaunch = pendingEditorLaunch,
                            onEditorLaunchConsumed = { pendingEditorLaunch = null },
                            pendingOpenCapsules = pendingOpenCapsules,
                            onOpenCapsulesConsumed = { pendingOpenCapsules = false },
                            pendingOpenHabitId = pendingOpenHabitId,
                            onOpenHabitConsumed = { pendingOpenHabitId = null },
                            pendingOpenHabitsTab = pendingOpenHabitsTab,
                            onOpenHabitsTabConsumed = { pendingOpenHabitsTab = false },
                            pendingOpenNewHabit = pendingOpenNewHabit,
                            onOpenNewHabitConsumed = { pendingOpenNewHabit = false },
                            startOnNewEntry = state.startDestination == AppStartDestination.NEW_ENTRY,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val reminderPrompts = intent.getBooleanExtra(ReminderWorker.EXTRA_OPEN_EDITOR_PROMPTS, false)
        val widgetPrompts = intent.getBooleanExtra(EXTRA_OPEN_PROMPTS, false)
        val widgetNewEntry = intent.getBooleanExtra(EXTRA_OPEN_NEW_ENTRY, false)
        val rawMood = intent.getIntExtra(EXTRA_QUICK_MOOD_LEVEL, -1)
        val validMood = rawMood.takeIf { it in 1..5 }
        val quickStartAction = when (intent.getStringExtra(EXTRA_QUICK_ACTION)) {
            QUICK_ACTION_CHECKLIST -> EditorQuickStartAction.CHECKLIST
            QUICK_ACTION_AUDIO -> EditorQuickStartAction.AUDIO
            QUICK_ACTION_DRAWING -> EditorQuickStartAction.DRAWING
            QUICK_ACTION_CAMERA -> EditorQuickStartAction.CAMERA
            else -> null
        }

        if (reminderPrompts || widgetPrompts || widgetNewEntry || validMood != null || quickStartAction != null) {
            pendingEditorLaunch = PendingEditorLaunch(
                openPrompts = reminderPrompts || widgetPrompts,
                initialMoodLevel = validMood,
                quickStartAction = quickStartAction,
                launchNonce = System.nanoTime(),
            )
            intent.removeExtra(ReminderWorker.EXTRA_OPEN_EDITOR_PROMPTS)
            intent.removeExtra(EXTRA_OPEN_PROMPTS)
            intent.removeExtra(EXTRA_OPEN_NEW_ENTRY)
            intent.removeExtra(EXTRA_QUICK_MOOD_LEVEL)
            intent.removeExtra(EXTRA_QUICK_ACTION)
        }

        if (intent.getBooleanExtra(TimeCapsuleUnlockWorker.EXTRA_OPEN_MEMORIES_CAPSULES, false)) {
            pendingOpenCapsules = true
            intent.removeExtra(TimeCapsuleUnlockWorker.EXTRA_OPEN_MEMORIES_CAPSULES)
        }

        intent.getStringExtra(HabitReminderWorker.EXTRA_OPEN_HABIT_ID)
            ?.takeIf { it.isNotBlank() }
            ?.let { habitId ->
                pendingOpenHabitId = habitId
                intent.removeExtra(HabitReminderWorker.EXTRA_OPEN_HABIT_ID)
            }

        if (intent.getBooleanExtra(EXTRA_OPEN_HABITS_TAB, false)) {
            pendingOpenHabitsTab = true
            intent.removeExtra(EXTRA_OPEN_HABITS_TAB)
        }

        if (intent.getBooleanExtra(EXTRA_OPEN_NEW_HABIT, false)) {
            pendingOpenNewHabit = true
            intent.removeExtra(EXTRA_OPEN_NEW_HABIT)
        }
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.onAppStart()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            mainViewModel.onAppStop()
        }
    }
}

private fun AppFontFamily.toFontPreset(): AppFontPreset = when (this) {
    AppFontFamily.GOOGLE_SANS_FLEX -> AppFontPreset.GOOGLE_SANS_FLEX
    AppFontFamily.INTER -> AppFontPreset.INTER
    AppFontFamily.PLUS_JAKARTA_SANS -> AppFontPreset.PLUS_JAKARTA_SANS
    AppFontFamily.OUTFIT -> AppFontPreset.OUTFIT
    AppFontFamily.QUICKSAND -> AppFontPreset.QUICKSAND
    AppFontFamily.SPACE_GROTESK -> AppFontPreset.SPACE_GROTESK
    AppFontFamily.LORA -> AppFontPreset.LORA
    AppFontFamily.MERRIWEATHER -> AppFontPreset.MERRIWEATHER
    AppFontFamily.PLAYFAIR_DISPLAY -> AppFontPreset.PLAYFAIR_DISPLAY
    AppFontFamily.BITTER -> AppFontPreset.BITTER
    AppFontFamily.CAVEAT -> AppFontPreset.CAVEAT
    AppFontFamily.JETBRAINS_MONO -> AppFontPreset.JETBRAINS_MONO
}
