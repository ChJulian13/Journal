package com.chjulian.journal.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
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
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

class HabitsTodayGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localizedContext = WidgetLocaleHelper.wrap(context)
        val strings = HabitsWidgetStrings.from(localizedContext)
        val initialSnapshot = loadTodaySnapshot(context)

        provideContent {
            val size = LocalSize.current
            val prefs = currentState<Preferences>()
            val stored = HabitsWidgetJson.decodeOrNull(prefs[KEY_SNAPSHOT_JSON])
            val snapshot = if (stored != null && stored.epochDay == initialSnapshot.epochDay) {
                stored
            } else {
                initialSnapshot
            }
            val progressSummary = localizedContext.resources.getQuantityString(
                StringsR.plurals.widget_habits_progress_summary,
                snapshot.scheduledCount.coerceAtLeast(0),
                snapshot.completedCount,
                snapshot.scheduledCount,
            )

            GlanceTheme {
                when (HabitsWidgetLayoutMode.resolve(size.width, size.height)) {
                    HabitsWidgetLayoutMode.COMPACT_COOKIE -> CompactHabitsCookieWidget(
                        snapshot = snapshot,
                        strings = strings,
                        localizedContext = localizedContext,
                    )
                    HabitsWidgetLayoutMode.WIDE_SPLIT -> WideSplitHabitsWidget(
                        snapshot = snapshot,
                        strings = strings,
                        localizedContext = localizedContext,
                    )
                    HabitsWidgetLayoutMode.EXPANDED_CHECKLIST -> ExpandedHabitsChecklistWidget(
                        snapshot = snapshot,
                        progressSummary = progressSummary,
                        strings = strings,
                        localizedContext = localizedContext,
                    )
                }
            }
        }
    }

    private suspend fun loadTodaySnapshot(context: Context): HabitsWidgetSnapshot {
        return runCatching {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                HabitsWidgetEntryPoint::class.java,
            )
            val todayEpochDay = Instant.ofEpochMilli(entryPoint.clock().nowEpochMillis())
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toEpochDay()
            entryPoint.observeHabitsOverviewUseCase()(todayEpochDay).first().toWidgetSnapshot()
        }.getOrElse {
            HabitsWidgetSnapshot(epochDay = LocalDate.now().toEpochDay())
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
                localizedContext.getString(StringsR.string.widget_habits_fallback_open),
            )
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_SNAPSHOT_JSON = stringPreferencesKey("habits_widget_snapshot_json")
        val KEY_REVISION = intPreferencesKey("habits_widget_revision")
    }
}

private data class HabitsWidgetStrings(
    val title: String,
    val titleShort: String,
    val todayLabel: String,
    val allDone: String,
    val emptyTitle: String,
    val emptyAction: String,
    val cdAdd: String,
    val cdComplete: String,
    val cdIncrement: String,
    val plusOne: String,
) {
    companion object {
        fun from(context: Context): HabitsWidgetStrings = HabitsWidgetStrings(
            title = context.getString(StringsR.string.widget_habits_title),
            titleShort = context.getString(StringsR.string.widget_habits_title_short),
            todayLabel = context.getString(StringsR.string.widget_habits_today_label),
            allDone = context.getString(StringsR.string.widget_habits_all_done),
            emptyTitle = context.getString(StringsR.string.widget_habits_empty_title),
            emptyAction = context.getString(StringsR.string.widget_habits_empty_action),
            cdAdd = context.getString(StringsR.string.widget_habits_cd_add),
            cdComplete = context.getString(StringsR.string.widget_habits_cd_complete),
            cdIncrement = context.getString(StringsR.string.widget_habits_cd_increment),
            plusOne = context.getString(StringsR.string.widget_habits_action_plus_one),
        )
    }
}

@Composable
private fun CompactHabitsCookieWidget(
    snapshot: HabitsWidgetSnapshot,
    strings: HabitsWidgetStrings,
    localizedContext: Context,
) {
    val context = LocalContext.current
    val allDone = snapshot.scheduledCount > 0 && snapshot.completedCount >= snapshot.scheduledCount
    val nextPending = snapshot.items.firstOrNull { !it.isCompleted }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_habits_brand),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                modifier = GlanceModifier.size(16.dp),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = strings.titleShort,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.defaultWeight(),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(26.dp)
                    .cornerRadius(100.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .semantics { contentDescription = strings.cdAdd }
                    .clickable(actionStartActivity(createHabitsLaunchIntent(context, openNewHabit = true))),
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                    modifier = GlanceModifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .size(72.dp)
                .background(
                    imageProvider = ImageProvider(R.drawable.four_side_cookie_background),
                    colorFilter = ColorFilter.tint(
                        if (allDone) {
                            GlanceTheme.colors.tertiaryContainer
                        } else {
                            GlanceTheme.colors.primaryContainer
                        },
                    ),
                )
                .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${snapshot.completedCount}/${snapshot.scheduledCount}",
                    maxLines = 1,
                    style = TextStyle(
                        color = if (allDone) {
                            GlanceTheme.colors.onTertiaryContainer
                        } else {
                            GlanceTheme.colors.onPrimaryContainer
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                if (snapshot.topStreakDays > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_fire),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(
                                if (allDone) {
                                    GlanceTheme.colors.tertiary
                                } else {
                                    GlanceTheme.colors.primary
                                },
                            ),
                            modifier = GlanceModifier.size(11.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(2.dp))
                        Text(
                            text = "${snapshot.topStreakDays}",
                            maxLines = 1,
                            style = TextStyle(
                                color = if (allDone) {
                                    GlanceTheme.colors.onTertiaryContainer
                                } else {
                                    GlanceTheme.colors.onPrimaryContainer
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        when {
            nextPending != null -> {
                val actionType = if (nextPending.isQuantitative) {
                    ToggleHabitWidgetAction.ACTION_INCREMENT_QUANT
                } else {
                    ToggleHabitWidgetAction.ACTION_TOGGLE_BINARY
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .clickable(
                            actionRunCallback<ToggleHabitWidgetAction>(
                                actionParametersOf(
                                    ToggleHabitWidgetAction.KEY_HABIT_ID to nextPending.id,
                                    ToggleHabitWidgetAction.KEY_EPOCH_DAY to snapshot.epochDay,
                                    ToggleHabitWidgetAction.KEY_ACTION_TYPE to actionType,
                                ),
                            ),
                        ),
                ) {
                    Image(
                        provider = ImageProvider(
                            if (nextPending.isQuantitative) {
                                R.drawable.ic_widget_add
                            } else {
                                R.drawable.ic_widget_circle_outline
                            },
                        ),
                        contentDescription = strings.cdComplete,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                        modifier = GlanceModifier.size(14.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(5.dp))
                    Text(
                        text = nextPending.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
            allDone -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_sparkle),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onTertiaryContainer),
                        modifier = GlanceModifier.size(13.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(
                        text = strings.allDone,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onTertiaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
            else -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context, openNewHabit = true))),
                ) {
                    Text(
                        text = strings.emptyAction,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun WideSplitHabitsWidget(
    snapshot: HabitsWidgetSnapshot,
    strings: HabitsWidgetStrings,
    localizedContext: Context,
) {
    val context = LocalContext.current
    val allDone = snapshot.scheduledCount > 0 && snapshot.completedCount >= snapshot.scheduledCount

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .width(102.dp)
                .fillMaxHeight()
                .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(84.dp)
                    .background(
                        imageProvider = ImageProvider(R.drawable.four_side_cookie_background),
                        colorFilter = ColorFilter.tint(
                            if (allDone) {
                                GlanceTheme.colors.tertiaryContainer
                            } else {
                                GlanceTheme.colors.primaryContainer
                            },
                        ),
                    ),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${snapshot.completedCount}/${snapshot.scheduledCount}",
                        maxLines = 1,
                        style = TextStyle(
                            color = if (allDone) {
                                GlanceTheme.colors.onTertiaryContainer
                            } else {
                                GlanceTheme.colors.onPrimaryContainer
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = strings.todayLabel,
                        maxLines = 1,
                        style = TextStyle(
                            color = if (allDone) {
                                GlanceTheme.colors.onTertiaryContainer
                            } else {
                                GlanceTheme.colors.onPrimaryContainer
                            },
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
            if (snapshot.topStreakDays > 0) {
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier
                        .cornerRadius(100.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_fire),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        modifier = GlanceModifier.size(12.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Text(
                        text = "${snapshot.topStreakDays}d",
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.width(10.dp))

        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
                Text(
                    text = strings.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .size(28.dp)
                        .cornerRadius(100.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .semantics { contentDescription = strings.cdAdd }
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context, openNewHabit = true))),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_add),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                        modifier = GlanceModifier.size(16.dp),
                    )
                }
            }

            if (snapshot.items.isEmpty()) {
                EmptyHabitsWidgetContent(
                    strings = strings,
                    modifier = GlanceModifier.defaultWeight(),
                )
            } else {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .cornerRadius(16.dp),
                ) {
                    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                        items(
                            items = snapshot.items,
                            itemId = { item -> item.id.hashCode().toLong() },
                        ) { item ->
                            Column(modifier = GlanceModifier.fillMaxWidth()) {
                                HabitWidgetRow(
                                    item = item,
                                    epochDay = snapshot.epochDay,
                                    strings = strings,
                                    localizedContext = localizedContext,
                                    compact = true,
                                )
                                Spacer(modifier = GlanceModifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedHabitsChecklistWidget(
    snapshot: HabitsWidgetSnapshot,
    progressSummary: String,
    strings: HabitsWidgetStrings,
    localizedContext: Context,
) {
    val context = LocalContext.current
    val allDone = snapshot.scheduledCount > 0 && snapshot.completedCount >= snapshot.scheduledCount

    Scaffold(
        backgroundColor = GlanceTheme.colors.widgetBackground,
        horizontalPadding = 14.dp,
        modifier = GlanceModifier.padding(top = 12.dp, bottom = 12.dp),
        titleBar = null,
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_habits_brand),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        modifier = GlanceModifier.size(22.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = strings.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .size(36.dp)
                        .cornerRadius(100.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .semantics { contentDescription = strings.cdAdd }
                        .clickable(
                            actionStartActivity(
                                createHabitsLaunchIntent(context, openNewHabit = true),
                            ),
                        ),
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_add),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                        modifier = GlanceModifier.size(20.dp),
                    )
                }
            }

            if (snapshot.scheduledCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(16.dp)
                        .background(
                            if (allDone) {
                                GlanceTheme.colors.tertiaryContainer
                            } else {
                                GlanceTheme.colors.primaryContainer
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clickable(actionStartActivity(createHabitsLaunchIntent(context))),
                ) {
                    if (allDone) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_sparkle),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onTertiaryContainer),
                            modifier = GlanceModifier.size(16.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    Text(
                        text = if (allDone) strings.allDone else progressSummary,
                        maxLines = 1,
                        style = TextStyle(
                            color = if (allDone) {
                                GlanceTheme.colors.onTertiaryContainer
                            } else {
                                GlanceTheme.colors.onPrimaryContainer
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    if (snapshot.topStreakDays > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_fire),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(
                                    if (allDone) {
                                        GlanceTheme.colors.tertiary
                                    } else {
                                        GlanceTheme.colors.primary
                                    },
                                ),
                                modifier = GlanceModifier.size(14.dp),
                            )
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Text(
                                text = "${snapshot.topStreakDays}d",
                                maxLines = 1,
                                style = TextStyle(
                                    color = if (allDone) {
                                        GlanceTheme.colors.onTertiaryContainer
                                    } else {
                                        GlanceTheme.colors.onPrimaryContainer
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
            }

            if (snapshot.items.isEmpty()) {
                EmptyHabitsWidgetContent(
                    strings = strings,
                    modifier = GlanceModifier.defaultWeight(),
                )
            } else {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .cornerRadius(18.dp),
                ) {
                    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                        items(
                            items = snapshot.items,
                            itemId = { item -> item.id.hashCode().toLong() },
                        ) { item ->
                            Column(modifier = GlanceModifier.fillMaxWidth()) {
                                HabitWidgetRow(
                                    item = item,
                                    epochDay = snapshot.epochDay,
                                    strings = strings,
                                    localizedContext = localizedContext,
                                    compact = false,
                                )
                                Spacer(modifier = GlanceModifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitWidgetRow(
    item: HabitsWidgetItem,
    epochDay: Long,
    strings: HabitsWidgetStrings,
    localizedContext: Context,
    compact: Boolean,
) {
    val context = LocalContext.current
    val containerColor = when {
        item.isLimitExceeded -> GlanceTheme.colors.errorContainer
        item.isCompleted -> GlanceTheme.colors.surfaceVariant
        else -> GlanceTheme.colors.secondaryContainer
    }
    val contentColor = when {
        item.isLimitExceeded -> GlanceTheme.colors.onErrorContainer
        item.isCompleted -> GlanceTheme.colors.onSurfaceVariant
        else -> GlanceTheme.colors.onSecondaryContainer
    }
    val supporting = buildHabitSupportingLine(
        item = item,
        context = localizedContext,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(if (compact) 14.dp else 16.dp)
            .background(containerColor)
            .padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 6.dp else 9.dp,
            ),
    ) {
        if (!item.isQuantitative) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(if (compact) 26.dp else 30.dp)
                    .semantics { contentDescription = strings.cdComplete }
                    .clickable(
                        actionRunCallback<ToggleHabitWidgetAction>(
                            actionParametersOf(
                                ToggleHabitWidgetAction.KEY_HABIT_ID to item.id,
                                ToggleHabitWidgetAction.KEY_EPOCH_DAY to epochDay,
                                ToggleHabitWidgetAction.KEY_ACTION_TYPE to ToggleHabitWidgetAction.ACTION_TOGGLE_BINARY,
                            ),
                        ),
                    ),
            ) {
                Image(
                    provider = ImageProvider(
                        if (item.isCompleted) {
                            R.drawable.ic_widget_check_circle_filled
                        } else {
                            R.drawable.ic_widget_circle_outline
                        },
                    ),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        if (item.isCompleted) GlanceTheme.colors.primary else contentColor,
                    ),
                    modifier = GlanceModifier.size(if (compact) 20.dp else 22.dp),
                )
            }
            Spacer(modifier = GlanceModifier.width(if (compact) 6.dp else 8.dp))
        }

        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(createHabitsLaunchIntent(context, habitId = item.id))),
        ) {
            Text(
                text = item.name,
                maxLines = 1,
                style = TextStyle(
                    color = contentColor,
                    fontSize = if (compact) 12.sp else 14.sp,
                    fontWeight = if (item.isCompleted) FontWeight.Normal else FontWeight.Medium,
                ),
            )
            if (supporting.isNotBlank() && !compact) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.reminderMinutesOfDay != null) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_clock),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(contentColor),
                            modifier = GlanceModifier.size(11.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(3.dp))
                    }
                    Text(
                        text = supporting,
                        maxLines = 1,
                        style = TextStyle(
                            color = contentColor,
                            fontSize = 11.sp,
                        ),
                    )
                }
            } else if (compact && item.isQuantitative) {
                Text(
                    text = "${item.completedValue}/${item.targetCount}",
                    maxLines = 1,
                    style = TextStyle(
                        color = contentColor,
                        fontSize = 10.sp,
                    ),
                )
            }
        }

        if (item.isQuantitative) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .cornerRadius(100.dp)
                    .background(
                        if (item.isCompleted && !item.isQuit) {
                            GlanceTheme.colors.tertiaryContainer
                        } else {
                            GlanceTheme.colors.primaryContainer
                        },
                    )
                    .padding(horizontal = if (compact) 9.dp else 11.dp, vertical = if (compact) 4.dp else 5.dp)
                    .semantics { contentDescription = strings.cdIncrement }
                    .clickable(
                        actionRunCallback<ToggleHabitWidgetAction>(
                            actionParametersOf(
                                ToggleHabitWidgetAction.KEY_HABIT_ID to item.id,
                                ToggleHabitWidgetAction.KEY_EPOCH_DAY to epochDay,
                                ToggleHabitWidgetAction.KEY_ACTION_TYPE to ToggleHabitWidgetAction.ACTION_INCREMENT_QUANT,
                            ),
                        ),
                    ),
            ) {
                Text(
                    text = strings.plusOne,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (item.isCompleted && !item.isQuit) {
                            GlanceTheme.colors.onTertiaryContainer
                        } else {
                            GlanceTheme.colors.onPrimaryContainer
                        },
                        fontSize = if (compact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun EmptyHabitsWidgetContent(
    strings: HabitsWidgetStrings,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .cornerRadius(18.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(12.dp)
            .clickable(actionStartActivity(createHabitsLaunchIntent(context, openNewHabit = true))),
    ) {
        Text(
            text = strings.emptyTitle,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .cornerRadius(100.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = strings.emptyAction,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

private fun buildHabitSupportingLine(
    item: HabitsWidgetItem,
    context: Context,
): String {
    val parts = mutableListOf<String>()
    if (item.reminderMinutesOfDay != null) {
        val mins = item.reminderMinutesOfDay.coerceIn(0, 23 * 60 + 59)
        val instant = LocalDate.now()
            .atTime(LocalTime.of(mins / 60, mins % 60))
            .atZone(ZoneId.systemDefault())
            .toInstant()
        parts.add(DateFormat.getTimeFormat(context).format(Date.from(instant)))
    }
    if (item.isQuantitative) {
        val unitSuffix = if (item.unit.isNotBlank()) " ${item.unit}" else ""
        parts.add("${item.completedValue}/${item.targetCount}$unitSuffix")
    }
    if (item.currentStreakDays > 0) {
        parts.add("${item.currentStreakDays}d")
    }
    return parts.joinToString(" · ")
}
