package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun <T> TabBar(
    items: List<T>,
    activeIndex: Int,
    keyOf: (T) -> Any,
    titleOf: @Composable (T) -> String,
    countOf: ((T) -> Int)?,
    onSelect: (Int) -> Unit
) {
    val peekPx = with(LocalDensity.current) { LauncherTheme.spacing.xl.roundToPx() }
    val tabState = rememberLazyListState(
        initialFirstVisibleItemIndex = activeIndex,
        initialFirstVisibleItemScrollOffset = -peekPx
    )
    // Scrolls only as far as needed, so the other tabs stay where the eye left them.
    LaunchedEffect(activeIndex) { tabState.revealTab(activeIndex, peekPx) }
    LazyRow(
        state = tabState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.sm)
    ) {
        itemsIndexed(items, key = { _, item -> keyOf(item) }) { index, item ->
            Tab(
                title = titleOf(item),
                count = countOf?.invoke(item),
                selected = index == activeIndex,
                onClick = { onSelect(index) }
            )
        }
    }
}

@Composable
private fun Tab(title: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val label = buildAnnotatedString {
        if (selected) {
            withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.Bold)) {
                append(stringResource(R.string.active_marker))
                append(" ")
            }
        }
        withStyle(
            SpanStyle(
                color = if (selected) palette.foreground else palette.muted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        ) {
            append(title)
        }
        if (count != null) {
            withStyle(SpanStyle(color = if (selected) palette.foreground else palette.muted)) {
                append(" ($count)")
            }
        }
    }
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = LauncherDimens.touchTarget)
            .selectableFrame(selected)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = LauncherTheme.type.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private suspend fun LazyListState.revealTab(index: Int, peekPx: Int) {
    // The active tab grows (marker and bold), so read its size after it is laid out.
    withFrameNanos {}
    fun laidOutTab() = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    val tab = laidOutTab() ?: run {
        animateScrollToItem(index, -peekPx)
        laidOutTab() ?: return
    }
    val layout = layoutInfo
    // A long tab gives up some of the peek rather than lose its end.
    val width = layout.viewportEndOffset - layout.viewportStartOffset
    val peek = minOf(peekPx, (width - tab.size).coerceAtLeast(0))
    val pastStart = tab.offset - peek - layout.viewportStartOffset
    val pastEnd = tab.offset + tab.size + peek - layout.viewportEndOffset
    when {
        pastStart < 0 -> animateScrollBy(pastStart.toFloat())
        // A tab wider than the room left stops at its start.
        pastEnd > 0 -> animateScrollBy(minOf(pastEnd, pastStart).toFloat())
    }
}
