package com.chjulian.journal.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.chjulian.journal.resources.R as StringsR
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class JournalGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localizedContext = WidgetLocaleHelper.wrap(context)
        val strings = WidgetStrings.from(localizedContext)
        provideContent {
            val size = LocalSize.current
            GlanceTheme {
                AdaptiveJournalWidget(
                    width = size.width,
                    height = size.height,
                    strings = strings,
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        val localizedContext = WidgetLocaleHelper.wrap(context)
        val fallback = RemoteViews(context.packageName, R.layout.widget_error_fallback).apply {
            setTextViewText(
                R.id.widget_fallback_text,
                localizedContext.getString(StringsR.string.widget_fallback_open),
            )
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_STREAK_DAYS = intPreferencesKey("widget_streak_days")
        val KEY_ENTRIES_TODAY = intPreferencesKey("widget_entries_today")
        val KEY_PROMPT_TEXT = stringPreferencesKey("widget_prompt_text")
    }
}

private data class WidgetStrings(
    val newEntry: String,
    val openJournal: String,
    val actions: List<ResolvedQuickAction>,
) {
    companion object {
        fun from(context: Context): WidgetStrings = WidgetStrings(
            newEntry = context.getString(StringsR.string.widget_action_new_entry),
            openJournal = context.getString(StringsR.string.widget_action_open_journal),
            actions = QUICK_ACTIONS.map { action ->
                ResolvedQuickAction(
                    iconRes = action.iconRes,
                    contentDescription = context.getString(action.contentDescriptionRes),
                    quickAction = action.quickAction,
                )
            },
        )
    }
}

private data class ResolvedQuickAction(
    @DrawableRes val iconRes: Int,
    val contentDescription: String,
    val quickAction: String,
)

private enum class JournalWidgetLayoutMode {
    MINI_COOKIE,
    COMPACT_PILL,
    SLIM_TOOLBAR,
    TILED_TOOLBAR,
    EXPRESSIVE_COOKIE;

    companion object {
        fun resolve(width: Dp, height: Dp): JournalWidgetLayoutMode = when {
            width < 135.dp && height < 135.dp -> MINI_COOKIE
            width < 235.dp && height < 135.dp -> COMPACT_PILL
            width >= 235.dp && height < 96.dp -> SLIM_TOOLBAR
            width >= 235.dp && height >= 96.dp && width >= height * 1.45f -> TILED_TOOLBAR
            else -> EXPRESSIVE_COOKIE
        }
    }
}

private data class QuickWidgetAction(
    @DrawableRes val iconRes: Int,
    @StringRes val contentDescriptionRes: Int,
    val quickAction: String,
)

private val QUICK_ACTIONS = listOf(
    QuickWidgetAction(
        iconRes = R.drawable.ic_widget_checklist,
        contentDescriptionRes = StringsR.string.widget_action_new_list,
        quickAction = QUICK_ACTION_CHECKLIST,
    ),
    QuickWidgetAction(
        iconRes = R.drawable.ic_widget_mic,
        contentDescriptionRes = StringsR.string.widget_action_record_audio,
        quickAction = QUICK_ACTION_AUDIO,
    ),
    QuickWidgetAction(
        iconRes = R.drawable.ic_widget_draw,
        contentDescriptionRes = StringsR.string.widget_action_new_drawing,
        quickAction = QUICK_ACTION_DRAWING,
    ),
    QuickWidgetAction(
        iconRes = R.drawable.ic_widget_camera,
        contentDescriptionRes = StringsR.string.widget_action_take_photo,
        quickAction = QUICK_ACTION_CAMERA,
    ),
)

@Composable
private fun AdaptiveJournalWidget(
    width: Dp,
    height: Dp,
    strings: WidgetStrings,
) {
    when (JournalWidgetLayoutMode.resolve(width = width, height = height)) {
        JournalWidgetLayoutMode.MINI_COOKIE -> MiniCookieWidget(width = width, height = height, strings = strings)
        JournalWidgetLayoutMode.COMPACT_PILL -> CompactBrandPillWidget(height = height, strings = strings)
        JournalWidgetLayoutMode.SLIM_TOOLBAR -> SlimToolbarWidget(width = width, strings = strings)
        JournalWidgetLayoutMode.TILED_TOOLBAR -> TiledToolbarWidget(width = width, strings = strings)
        JournalWidgetLayoutMode.EXPRESSIVE_COOKIE -> ExpressiveCookieWidget(width = width, height = height, strings = strings)
    }
}

/**
 * 1x1 mini 4-sided cookie quick button to start a new entry.
 */
@Composable
private fun MiniCookieWidget(
    width: Dp,
    height: Dp,
    strings: WidgetStrings,
) {
    val context = LocalContext.current
    val cookieSize = width.coerceAtMost(height)
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .size(cookieSize)
                .appWidgetBackground()
                .background(
                    imageProvider = ImageProvider(R.drawable.four_side_cookie_background),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primaryContainer),
                )
                .semantics { contentDescription = strings.newEntry }
                .clickable(
                    actionStartActivity(
                        createLaunchIntent(
                            context = context,
                            openNewEntry = true,
                        ),
                    ),
                ),
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_add),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                modifier = GlanceModifier.size(28.dp),
            )
        }
    }
}

/**
 * 2x1 / 3x1 compact pill quick-action bar.
 */
@Composable
private fun CompactBrandPillWidget(
    height: Dp,
    strings: WidgetStrings,
) {
    val context = LocalContext.current
    val plusSize = if (height >= 88.dp) 48.dp else 40.dp
    val barHeight = if (height >= 88.dp) 68.dp else 56.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .height(barHeight)
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(100.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .padding(start = 16.dp, end = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .semantics { contentDescription = strings.openJournal }
                    .clickable(
                        actionStartActivity(
                            createLaunchIntent(
                                context = context,
                                openNewEntry = false,
                            ),
                        ),
                    ),
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_journal),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                    modifier = GlanceModifier.size(22.dp),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "Journal",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            RoundIconActionButton(
                iconRes = R.drawable.ic_widget_add,
                contentDescription = strings.newEntry,
                buttonSize = plusSize,
                iconSize = 22.dp,
                cornerRadius = 100.dp,
                backgroundColor = GlanceTheme.colors.onPrimaryContainer,
                iconColor = GlanceTheme.colors.primaryContainer,
                onClick = actionStartActivity(
                    createLaunchIntent(
                        context = context,
                        openNewEntry = true,
                    ),
                ),
            )
        }
    }
}

/**
 * 4x1 / 5x1 slim horizontal toolbar pill.
 */
@Composable
private fun SlimToolbarWidget(
    width: Dp,
    strings: WidgetStrings,
) {
    val context = LocalContext.current
    val visibleActions = if (width < 290.dp) strings.actions.take(3) else strings.actions

    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(100.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            RoundIconActionButton(
                iconRes = R.drawable.ic_widget_add,
                contentDescription = strings.newEntry,
                buttonSize = 44.dp,
                iconSize = 24.dp,
                cornerRadius = 16.dp,
                backgroundColor = GlanceTheme.colors.primary,
                iconColor = GlanceTheme.colors.onPrimary,
                onClick = actionStartActivity(
                    createLaunchIntent(
                        context = context,
                        openNewEntry = true,
                    ),
                ),
            )
            visibleActions.forEach { action ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .cornerRadius(100.dp)
                        .semantics { contentDescription = action.contentDescription }
                        .clickable(
                            actionStartActivity(
                                createLaunchIntent(
                                    context = context,
                                    openNewEntry = true,
                                    quickAction = action.quickAction,
                                ),
                            ),
                        ),
                ) {
                    Image(
                        provider = ImageProvider(action.iconRes),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        modifier = GlanceModifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * 4x2 / 5x2 tall tiled horizontal quick-action toolbar.
 */
@Composable
private fun TiledToolbarWidget(
    width: Dp,
    strings: WidgetStrings,
) {
    val context = LocalContext.current
    val visibleActions = if (width < 300.dp) strings.actions.take(3) else strings.actions

    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(28.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .padding(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .cornerRadius(100.dp)
                    .background(GlanceTheme.colors.primary)
                    .semantics { contentDescription = strings.newEntry }
                    .clickable(
                        actionStartActivity(
                            createLaunchIntent(
                                context = context,
                                openNewEntry = true,
                            ),
                        ),
                    ),
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
                    modifier = GlanceModifier.size(26.dp),
                )
            }
            visibleActions.forEach { action ->
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .cornerRadius(18.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .semantics { contentDescription = action.contentDescription }
                        .clickable(
                            actionStartActivity(
                                createLaunchIntent(
                                    context = context,
                                    openNewEntry = true,
                                    quickAction = action.quickAction,
                                ),
                            ),
                        ),
                ) {
                    Image(
                        provider = ImageProvider(action.iconRes),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                        modifier = GlanceModifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * 2x2 / 3x3 expressive 4-sided cookie flower quick-action layout.
 */
@Composable
private fun ExpressiveCookieWidget(
    width: Dp,
    height: Dp,
    strings: WidgetStrings,
) {
    val context = LocalContext.current
    val cookieSize = width.coerceAtMost(height)
    val centerBgSize = (cookieSize.value * 0.27f).dp.coerceIn(40.dp, 68.dp)
    val iconSize = (cookieSize.value * 0.135f).dp.coerceIn(20.dp, 32.dp)
    val centerTapSize = centerBgSize.coerceAtLeast(52.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .size(cookieSize)
                .appWidgetBackground()
                .background(
                    imageProvider = ImageProvider(R.drawable.four_side_cookie_background),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.widgetBackground),
                ),
        ) {
            // Layer 1: 2x2 grid of corner quick actions
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .defaultWeight(),
                ) {
                    CookieCornerButton(
                        action = strings.actions[0],
                        iconSize = iconSize,
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                    CookieCornerButton(
                        action = strings.actions[1],
                        iconSize = iconSize,
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                }
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .defaultWeight(),
                ) {
                    CookieCornerButton(
                        action = strings.actions[2],
                        iconSize = iconSize,
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                    CookieCornerButton(
                        action = strings.actions[3],
                        iconSize = iconSize,
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                }
            }

            // Layer 2: centered '+' button on top so center taps always win
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(centerTapSize)
                    .cornerRadius(16.dp)
                    .semantics { contentDescription = strings.newEntry }
                    .clickable(
                        actionStartActivity(
                            createLaunchIntent(
                                context = context,
                                openNewEntry = true,
                            ),
                        ),
                    ),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .size(centerBgSize)
                        .cornerRadius(16.dp)
                        .background(GlanceTheme.colors.primary),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_add),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
                        modifier = GlanceModifier.size(iconSize),
                    )
                }
            }
        }
    }
}

@Composable
private fun CookieCornerButton(
    action: ResolvedQuickAction,
    iconSize: Dp,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .size(48.dp)
                .cornerRadius(100.dp)
                .semantics { contentDescription = action.contentDescription }
                .clickable(
                    actionStartActivity(
                        createLaunchIntent(
                            context = context,
                            openNewEntry = true,
                            quickAction = action.quickAction,
                        ),
                    ),
                ),
        ) {
            Image(
                provider = ImageProvider(action.iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                modifier = GlanceModifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun RoundIconActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    buttonSize: Dp,
    iconSize: Dp,
    cornerRadius: Dp,
    backgroundColor: ColorProvider,
    iconColor: ColorProvider,
    onClick: Action,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .size(buttonSize)
            .cornerRadius(cornerRadius)
            .background(backgroundColor)
            .semantics { this.contentDescription = contentDescription }
            .clickable(onClick),
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconColor),
            modifier = GlanceModifier.size(iconSize),
        )
    }
}
