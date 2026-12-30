package com.chjulian.journal.feature.profile.ui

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
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SpanishLocale: Locale = Locale.forLanguageTag("es")
private val MemberSinceFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", SpanishLocale)
private val ShortWeekFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d/M", SpanishLocale)

internal fun ProfileAvatarIconKey.toImageVector(): ImageVector =
    expressiveAvatarIconForKey(name)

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

internal fun resolveAvatarPhotoPath(filesDir: File, relativePath: String?): String? {
    if (relativePath.isNullOrBlank()) return null
    val candidate = File(relativePath)
    return if (candidate.isAbsolute) {
        candidate.absolutePath
    } else {
        File(filesDir, "media/$relativePath").absolutePath
    }
}

internal fun formatBytes(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        safeBytes >= gb -> String.format(SpanishLocale, "%.1f GB", safeBytes / gb)
        safeBytes >= mb -> String.format(SpanishLocale, "%.1f MB", safeBytes / mb)
        safeBytes >= kb -> String.format(SpanishLocale, "%.0f KB", safeBytes / kb)
        safeBytes == 0L -> "0 KB"
        else -> "1 KB"
    }
}

internal fun formatMemberSince(epochMs: Long?): String {
    if (epochMs == null) return "Comienza tu diario hoy"
    val date = Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
    val formatted = date.format(MemberSinceFormatter).replace(".", "")
    return "Escribiendo desde $formatted"
}

internal fun formatWeekShortLabel(weekStartEpochDay: Long): String =
    LocalDate.ofEpochDay(weekStartEpochDay).format(ShortWeekFormatter)
