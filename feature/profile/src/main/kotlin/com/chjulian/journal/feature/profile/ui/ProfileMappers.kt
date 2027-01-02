package com.chjulian.journal.feature.profile.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.chjulian.journal.designsystem.component.ExpressiveAvatarKind
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.expressiveAvatarIconForKey
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.MilestoneType
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.resources.R as StringsR
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun ProfileAvatarIconKey.toImageVector(): ImageVector =
    expressiveAvatarIconForKey(name)

@StringRes
internal fun ProfileAvatarIconKey.labelRes(): Int = when (this) {
    ProfileAvatarIconKey.SPA -> StringsR.string.profile_icon_spa
    ProfileAvatarIconKey.AUTO_AWESOME -> StringsR.string.profile_icon_sparkle
    ProfileAvatarIconKey.NIGHTS_STAY -> StringsR.string.profile_icon_moon
    ProfileAvatarIconKey.WB_SUNNY -> StringsR.string.profile_icon_sun
    ProfileAvatarIconKey.AUTO_STORIES -> StringsR.string.profile_icon_journal
    ProfileAvatarIconKey.BRUSH -> StringsR.string.profile_icon_art
    ProfileAvatarIconKey.LOCAL_CAFE -> StringsR.string.profile_icon_coffee
    ProfileAvatarIconKey.HEADPHONES -> StringsR.string.profile_icon_music
    ProfileAvatarIconKey.FAVORITE -> StringsR.string.profile_icon_heart
    ProfileAvatarIconKey.PSYCHOLOGY -> StringsR.string.profile_icon_mind
    ProfileAvatarIconKey.LOCAL_FIRE_DEPARTMENT -> StringsR.string.profile_icon_energy
    ProfileAvatarIconKey.TERRAIN -> StringsR.string.profile_icon_mountain
}

internal fun AvatarMode.toExpressiveKind(): ExpressiveAvatarKind = when (this) {
    AvatarMode.INITIALS -> ExpressiveAvatarKind.INITIALS
    AvatarMode.ICON -> ExpressiveAvatarKind.ICON
    AvatarMode.PHOTO -> ExpressiveAvatarKind.PHOTO
}

internal fun ProfileAvatarShape.toExpressiveShapeToken(): ExpressiveShapeToken = when (this) {
    ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
    ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
    ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
    ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
    ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
    ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
    ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
    ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
}

@StringRes
internal fun ProfileAvatarShape.labelRes(): Int = when (this) {
    ProfileAvatarShape.COOKIE_9 -> StringsR.string.profile_shape_cookie
    ProfileAvatarShape.CLOVER_4 -> StringsR.string.profile_shape_clover
    ProfileAvatarShape.SUNNY -> StringsR.string.profile_shape_sunny
    ProfileAvatarShape.FLOWER -> StringsR.string.profile_shape_flower
    ProfileAvatarShape.SOFT_BURST -> StringsR.string.profile_shape_soft_burst
    ProfileAvatarShape.ARCH -> StringsR.string.profile_shape_arch
    ProfileAvatarShape.CIRCLE -> StringsR.string.profile_shape_circle
    ProfileAvatarShape.HEART -> StringsR.string.profile_shape_heart
}

@StringRes
internal fun UserGoal.labelRes(): Int = when (this) {
    UserGoal.GRATITUDE -> StringsR.string.profile_goal_gratitude
    UserGoal.MINDFULNESS -> StringsR.string.profile_goal_mindfulness
    UserGoal.SELF_REFLECTION -> StringsR.string.profile_goal_self_reflection
    UserGoal.GOALS -> StringsR.string.profile_goal_goals
    UserGoal.MEMORIES -> StringsR.string.profile_goal_memories
}

internal fun MilestoneType.toBadgeVisual(): Pair<ExpressiveShapeToken, ImageVector> = when (this) {
    MilestoneType.FIRST_ENTRY -> ExpressiveShapeToken.COOKIE_9 to Icons.Rounded.EditNote
    MilestoneType.WEEKLY_GOAL_MET -> ExpressiveShapeToken.SUNNY to Icons.Rounded.CalendarMonth
    MilestoneType.STREAK_7 -> ExpressiveShapeToken.SOFT_BURST to Icons.Rounded.LocalFireDepartment
    MilestoneType.ENTRIES_10 -> ExpressiveShapeToken.CLOVER_4 to Icons.Rounded.AutoStories
    MilestoneType.FIRST_DRAWING -> ExpressiveShapeToken.FLOWER to Icons.Rounded.Brush
    MilestoneType.MEDIA_10 -> ExpressiveShapeToken.GEM to Icons.Rounded.PhotoLibrary
    MilestoneType.ENTRIES_50 -> ExpressiveShapeToken.VERY_SUNNY to Icons.Rounded.LibraryBooks
    MilestoneType.WORDS_5000 -> ExpressiveShapeToken.PUFFY to Icons.Rounded.AutoAwesome
}

@StringRes
internal fun MilestoneType.titleRes(): Int = when (this) {
    MilestoneType.FIRST_ENTRY -> StringsR.string.profile_milestone_first_entry_title
    MilestoneType.WEEKLY_GOAL_MET -> StringsR.string.profile_milestone_weekly_goal_title
    MilestoneType.STREAK_7 -> StringsR.string.profile_milestone_streak_7_title
    MilestoneType.ENTRIES_10 -> StringsR.string.profile_milestone_entries_10_title
    MilestoneType.FIRST_DRAWING -> StringsR.string.profile_milestone_first_drawing_title
    MilestoneType.MEDIA_10 -> StringsR.string.profile_milestone_media_10_title
    MilestoneType.ENTRIES_50 -> StringsR.string.profile_milestone_entries_50_title
    MilestoneType.WORDS_5000 -> StringsR.string.profile_milestone_words_5000_title
}

@StringRes
internal fun MilestoneType.descriptionRes(): Int = when (this) {
    MilestoneType.FIRST_ENTRY -> StringsR.string.profile_milestone_first_entry_desc
    MilestoneType.WEEKLY_GOAL_MET -> StringsR.string.profile_milestone_weekly_goal_desc
    MilestoneType.STREAK_7 -> StringsR.string.profile_milestone_streak_7_desc
    MilestoneType.ENTRIES_10 -> StringsR.string.profile_milestone_entries_10_desc
    MilestoneType.FIRST_DRAWING -> StringsR.string.profile_milestone_first_drawing_desc
    MilestoneType.MEDIA_10 -> StringsR.string.profile_milestone_media_10_desc
    MilestoneType.ENTRIES_50 -> StringsR.string.profile_milestone_entries_50_desc
    MilestoneType.WORDS_5000 -> StringsR.string.profile_milestone_words_5000_desc
}

internal fun resolveAvatarPhotoPath(filesDir: File, relativePath: String?): String? {
    if (relativePath.isNullOrBlank()) return null
    val candidate = File(relativePath)
    return if (candidate.isAbsolute) {
        candidate.absolutePath
    } else {
        File(filesDir, "media/$relativePath").absolutePath
    }
}

internal fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        safeBytes >= gb -> String.format(locale, "%.1f GB", safeBytes / gb)
        safeBytes >= mb -> String.format(locale, "%.1f MB", safeBytes / mb)
        safeBytes >= kb -> String.format(locale, "%.0f KB", safeBytes / kb)
        safeBytes == 0L -> "0 KB"
        else -> "1 KB"
    }
}

internal fun formatMemberSinceDate(epochMs: Long, locale: Locale = Locale.getDefault()): String {
    val date = Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
    val pattern = DateFormat.getBestDateTimePattern(locale, "MMMyyyy")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale)).replace(".", "")
}

internal fun formatWeekShortLabel(weekStartEpochDay: Long, locale: Locale = Locale.getDefault()): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, "dM")
    return LocalDate.ofEpochDay(weekStartEpochDay).format(DateTimeFormatter.ofPattern(pattern, locale))
}
