package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import java.io.File

private val WhitespaceRegex = Regex("\\s+")

enum class ExpressiveShapeToken {
    COOKIE_9,
    CLOVER_4,
    SUNNY,
    FLOWER,
    SOFT_BURST,
    ARCH,
    CIRCLE,
    HEART,
    VERY_SUNNY,
    GEM,
    PUFFY,
    COOKIE_6,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveShapeToken.toMaterialShape(): Shape = when (this) {
    ExpressiveShapeToken.COOKIE_9 -> MaterialShapes.Cookie9Sided.toShape()
    ExpressiveShapeToken.CLOVER_4 -> MaterialShapes.Clover4Leaf.toShape()
    ExpressiveShapeToken.SUNNY -> MaterialShapes.Sunny.toShape()
    ExpressiveShapeToken.FLOWER -> MaterialShapes.Flower.toShape()
    ExpressiveShapeToken.SOFT_BURST -> MaterialShapes.SoftBurst.toShape()
    ExpressiveShapeToken.ARCH -> MaterialShapes.Arch.toShape()
    ExpressiveShapeToken.CIRCLE -> MaterialShapes.Circle.toShape()
    ExpressiveShapeToken.HEART -> MaterialShapes.Heart.toShape()
    ExpressiveShapeToken.VERY_SUNNY -> MaterialShapes.VerySunny.toShape()
    ExpressiveShapeToken.GEM -> MaterialShapes.Gem.toShape()
    ExpressiveShapeToken.PUFFY -> MaterialShapes.Puffy.toShape()
    ExpressiveShapeToken.COOKIE_6 -> MaterialShapes.Cookie6Sided.toShape()
}

enum class ExpressiveAvatarKind {
    INITIALS,
    ICON,
    PHOTO,
}

fun expressiveAvatarIconForKey(key: String): ImageVector = when (key) {
    "AUTO_AWESOME" -> Icons.Rounded.AutoAwesome
    "NIGHTS_STAY" -> Icons.Rounded.NightsStay
    "WB_SUNNY" -> Icons.Rounded.WbSunny
    "AUTO_STORIES" -> Icons.Rounded.AutoStories
    "BRUSH" -> Icons.Rounded.Brush
    "LOCAL_CAFE" -> Icons.Rounded.LocalCafe
    "HEADPHONES" -> Icons.Rounded.Headphones
    "FAVORITE" -> Icons.Rounded.Favorite
    "PSYCHOLOGY" -> Icons.Rounded.Psychology
    "LOCAL_FIRE_DEPARTMENT" -> Icons.Rounded.LocalFireDepartment
    "TERRAIN" -> Icons.Rounded.Terrain
    else -> Icons.Rounded.Spa
}

fun resolveAvatarInitials(displayName: String): String {
    val trimmed = displayName.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed
        .split(WhitespaceRegex)
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString(separator = "") { part -> part.first().uppercase() }
}

@Composable
fun ExpressiveAvatar(
    kind: ExpressiveAvatarKind,
    displayName: String,
    photoPath: String?,
    shapeToken: ExpressiveShapeToken,
    size: Dp,
    modifier: Modifier = Modifier,
    avatarIcon: ImageVector = Icons.Rounded.Spa,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val shape = shapeToken.toMaterialShape()
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                kind == ExpressiveAvatarKind.PHOTO && !photoPath.isNullOrBlank() -> {
                    val photoFile = remember(photoPath) { File(photoPath) }
                    AsyncImage(
                        model = photoFile,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                kind == ExpressiveAvatarKind.ICON -> {
                    Icon(
                        imageVector = avatarIcon,
                        contentDescription = null,
                        modifier = Modifier.size(size * 0.54f),
                    )
                }

                else -> {
                    val initials = remember(displayName) { resolveAvatarInitials(displayName) }
                    if (initials.isBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(size * 0.56f),
                        )
                    } else {
                        Text(
                            text = initials,
                            fontFamily = LocalJournalFonts.current.topBarBrand.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.36f).sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveMilestoneBadge(
    shapeToken: ExpressiveShapeToken,
    icon: ImageVector,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    unlockedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    unlockedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier.size(size),
        shape = shapeToken.toMaterialShape(),
        color = if (unlocked) {
            unlockedContainerColor
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (unlocked) {
            unlockedContentColor
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}
