package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object SegmentedListDefaults {
    val ItemSpacing: Dp = 2.dp
    val SectionSpacing: Dp = 14.dp

    private val OuterCorner = CornerSize(16.dp)
    private val InnerCorner = CornerSize(4.dp)

    val SingleItemShape: RoundedCornerShape = RoundedCornerShape(16.dp)
    val CardShape: RoundedCornerShape = SingleItemShape

    private val TopItemShape: RoundedCornerShape = RoundedCornerShape(
        topStart = OuterCorner,
        topEnd = OuterCorner,
        bottomStart = InnerCorner,
        bottomEnd = InnerCorner,
    )
    private val MiddleItemShape: RoundedCornerShape = RoundedCornerShape(4.dp)
    private val BottomItemShape: RoundedCornerShape = RoundedCornerShape(
        topStart = InnerCorner,
        topEnd = InnerCorner,
        bottomStart = OuterCorner,
        bottomEnd = OuterCorner,
    )
    private val HoveredItemShape: RoundedCornerShape = RoundedCornerShape(28.dp)
    private val PressedItemShape: RoundedCornerShape = RoundedCornerShape(32.dp)

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun itemShapes(
        index: Int,
        count: Int,
        selectedShape: CornerBasedShape = PressedItemShape,
    ): ListItemShapes {
        val itemShape = when {
            count <= 1 -> SingleItemShape
            index == 0 -> TopItemShape
            index >= count - 1 -> BottomItemShape
            else -> MiddleItemShape
        }
        return ListItemDefaults.shapes(
            shape = itemShape,
            selectedShape = selectedShape,
            pressedShape = PressedItemShape,
            focusedShape = SingleItemShape,
            hoveredShape = HoveredItemShape,
            draggedShape = PressedItemShape,
        )
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun itemColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        disabledContainerColor: Color = containerColor.copy(alpha = 0.6f),
    ): ListItemColors = ListItemDefaults.segmentedColors(
        containerColor = containerColor,
        disabledContainerColor = disabledContainerColor,
    )
}

@Composable
fun SegmentedListSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
    )
}

fun <T> LazyListScope.segmentedListItems(
    items: List<T>,
    key: ((index: Int, item: T) -> Any)? = null,
    contentType: (index: Int, item: T) -> Any? = { _, _ -> "segmented_list_item" },
    sectionTitle: String? = null,
    sectionKey: String? = null,
    itemContent: @Composable LazyItemScope.(index: Int, count: Int, item: T) -> Unit,
) {
    if (items.isEmpty()) return
    if (sectionTitle != null) {
        item(
            key = sectionKey ?: "header_$sectionTitle",
            contentType = "segmented_section_header",
        ) {
            SegmentedListSectionHeader(title = sectionTitle)
        }
    }
    itemsIndexed(
        items = items,
        key = key,
        contentType = contentType,
    ) { index, item ->
        itemContent(index, items.size, item)
    }
}

@Composable
fun <T> SegmentedList(
    items: List<T>,
    modifier: Modifier = Modifier,
    title: String? = null,
    itemContent: @Composable (index: Int, count: Int, item: T) -> Unit,
) {
    if (items.isEmpty()) return
    Column(modifier = modifier) {
        if (title != null) {
            SegmentedListSectionHeader(title = title)
        }
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            items.forEachIndexed { index, item ->
                itemContent(index, items.size, item)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedListRow(
    index: Int,
    count: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    colors: ListItemColors = SegmentedListDefaults.itemColors(),
) {
    val resolvedLeading: (@Composable () -> Unit)? = leadingContent ?: leadingIcon?.let { icon ->
        {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        }
    }

    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = SegmentedListDefaults.itemShapes(index = index, count = count),
        modifier = modifier,
        enabled = enabled,
        leadingContent = resolvedLeading,
        supportingContent = subtitle?.let { text ->
            {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = trailingContent,
        colors = colors,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
