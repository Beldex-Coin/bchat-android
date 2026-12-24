package io.beldex.bchat.compose_utils

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Thin scrollbar (Figma "Rectangle 6364": 3x60dp, square, #444444) drawn over the right edge of a lazy list. */
fun Modifier.lazyListScrollbar(
    state: LazyListState,
    color: Color = Color(0xFF444444),
    width: Dp = 3.dp,
    thumbLength: Dp = 60.dp
): Modifier = drawWithContent {
    drawContent()
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    if (total == 0 || visible.isEmpty() || visible.size >= total && !state.canScrollForward && !state.canScrollBackward) return@drawWithContent
    val first = visible.first()
    val itemSize = (first.size + 1).toFloat()
    val scrolled = first.index + (-first.offset / itemSize)
    val maxScrolled = (total - visible.size + 1).coerceAtLeast(1)
    val fraction = if (!state.canScrollForward) 1f else (scrolled / maxScrolled).coerceIn(0f, 1f)
    val widthPx = width.toPx()
    val thumbHeight = thumbLength.toPx().coerceAtMost(size.height)
    drawRect(
        color = color,
        topLeft = Offset(size.width - widthPx, (size.height - thumbHeight) * fraction),
        size = Size(widthPx, thumbHeight)
    )
}
