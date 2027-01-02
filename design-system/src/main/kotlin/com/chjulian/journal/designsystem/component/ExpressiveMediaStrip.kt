package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.CarouselItemDrawInfo
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chjulian.journal.resources.R as StringsR
import java.io.File

private val CarouselItemSpacing = 8.dp
private val CompactPreferredWidth = 186.dp
private val CompactCarouselHeight = 168.dp
private val SingleCompactHeight = 172.dp
private val HeroCarouselHeight = 240.dp

@Composable
fun ExpressiveMediaStrip(
    items: List<MediaItemUi>,
    mode: MediaStripMode,
    modifier: Modifier = Modifier,
    onClick: ((MediaItemUi) -> Unit)? = null,
    onRemove: ((String) -> Unit)? = null,
) {
    if (items.isEmpty()) return

    when {
        items.size == 1 -> SingleMediaCard(
            item = items[0],
            mode = mode,
            onClick = onClick,
            onRemove = onRemove,
            modifier = modifier,
        )

        mode == MediaStripMode.COMPACT -> MultiBrowseMediaCarousel(
            items = items,
            onClick = onClick,
            onRemove = onRemove,
            modifier = modifier,
        )

        else -> HeroMediaCarousel(
            items = items,
            onClick = onClick,
            onRemove = onRemove,
            modifier = modifier,
        )
    }
}

@Composable
private fun SingleMediaCard(
    item: MediaItemUi,
    mode: MediaStripMode,
    onClick: ((MediaItemUi) -> Unit)?,
    onRemove: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val sizeModifier = if (mode == MediaStripMode.COMPACT) {
        Modifier
            .fillMaxWidth()
            .height(SingleCompactHeight)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
    }

    MediaThumbnailCard(
        item = item,
        onClick = onClick,
        onRemove = onRemove,
        modifier = modifier
            .then(sizeModifier)
            .clip(MaterialTheme.shapes.extraLarge),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiBrowseMediaCarousel(
    items: List<MediaItemUi>,
    onClick: ((MediaItemUi) -> Unit)?,
    onRemove: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val state = rememberCarouselState { items.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = CompactPreferredWidth,
        itemSpacing = CarouselItemSpacing,
        flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(state = state),
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
    ) { index ->
        val item = items.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
        MediaThumbnailCard(
            item = item,
            onClick = onClick,
            onRemove = onRemove,
            overlayModifier = overlayFadeModifier(),
            modifier = Modifier
                .height(CompactCarouselHeight)
                .maskClip(MaterialTheme.shapes.extraLarge),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeroMediaCarousel(
    items: List<MediaItemUi>,
    onClick: ((MediaItemUi) -> Unit)?,
    onRemove: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val state = rememberCarouselState { items.size }
    HorizontalCenteredHeroCarousel(
        state = state,
        itemSpacing = CarouselItemSpacing,
        flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(state = state),
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
    ) { index ->
        val item = items.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
        MediaThumbnailCard(
            item = item,
            onClick = onClick,
            onRemove = onRemove,
            overlayModifier = overlayFadeModifier(),
            modifier = Modifier
                .height(HeroCarouselHeight)
                .maskClip(MaterialTheme.shapes.extraLarge),
        )
    }
}

private fun CarouselItemScope.overlayFadeModifier(): Modifier =
    Modifier.graphicsLayer {
        alpha = calculateOverlayAlpha(carouselItemDrawInfo)
    }

private fun calculateOverlayAlpha(drawInfo: CarouselItemDrawInfo): Float {
    val maxSize = drawInfo.maxSize
    if (maxSize <= 0f) return 1f
    val ratio = drawInfo.size / maxSize
    return ((ratio - 0.55f) / 0.35f).coerceIn(0f, 1f)
}

@Composable
private fun MediaThumbnailCard(
    item: MediaItemUi,
    onClick: ((MediaItemUi) -> Unit)?,
    onRemove: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    overlayModifier: Modifier = Modifier,
) {
    val modelFile = remember(item.thumbnailPath, item.path) {
        File(item.thumbnailPath ?: item.path)
    }
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(
                if (onClick != null) Modifier.clickable { onClick(item) } else Modifier,
            ),
    ) {
        AsyncImage(
            model = modelFile,
            contentDescription = stringResource(
                if (item.isVideo) {
                    StringsR.string.ds_media_video_thumbnail
                } else {
                    StringsR.string.ds_media_photo_attached
                },
            ),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (item.isVideo) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .then(overlayModifier)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(StringsR.string.ds_media_play_video),
                    tint = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        if (onRemove != null) {
            FilledTonalIconButton(
                onClick = { onRemove(item.id) },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.86f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .then(overlayModifier)
                    .size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(StringsR.string.ds_media_remove_file),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun ExpressiveMediaThumbnail(
    item: MediaItemUi,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    showVideoBadge: Boolean = true,
    extraCount: Int = 0,
) {
    val modelFile = remember(item.thumbnailPath, item.path) {
        File(item.thumbnailPath ?: item.path)
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        AsyncImage(
            model = modelFile,
            contentDescription = contentDescription ?: stringResource(
                if (item.isVideo) {
                    StringsR.string.ds_media_video_thumbnail
                } else {
                    StringsR.string.ds_media_photo_attached
                },
            ),
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        if (item.isVideo && showVideoBadge) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (extraCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.68f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "+$extraCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                )
            }
        }
    }
}
