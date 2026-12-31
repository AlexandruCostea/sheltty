package io.github.alexandrucostea.sheltty.ui.common

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import kotlinx.coroutines.launch

@Composable
fun <T> PagedScreen(
    items: List<T>,
    selectedIndex: Int,
    keyOf: (T) -> Any,
    titleOf: @Composable (T) -> String,
    countOf: ((T) -> Int)? = null,
    emptyTitle: String,
    emptyText: String,
    subtitle: String,
    chrome: ScreenChrome,
    onSelectPage: (T) -> Unit,
    onDone: () -> Unit,
    page: @Composable (item: T, active: Boolean) -> Unit
) {
    if (items.isEmpty()) {
        ScreenFrame(
            chrome = chrome,
            title = emptyTitle,
            footer = { DoneButton(onDone = onDone) }
        ) {
            EmptyMessage(emptyText, Modifier.weight(1f).fillMaxWidth())
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = selectedIndex.coerceAtLeast(0)) {
        items.size
    }

    LaunchedEffect(pagerState, items) {
        snapshotFlow { pagerState.settledPage }.collect { index ->
            items.getOrNull(index)?.let(onSelectPage)
        }
    }

    LaunchedEffect(selectedIndex, items) {
        if (selectedIndex >= 0 &&
            pagerState.currentPage != selectedIndex &&
            !pagerState.isScrollInProgress
        ) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    val activeIndex = pagerState.currentPage.coerceIn(0, items.lastIndex)

    ScreenFrame(
        chrome = chrome,
        title = titleOf(items[activeIndex]),
        subtitle = { MutedText(subtitle) },
        footer = { DoneButton(onDone = onDone) }
    ) {
        if (items.size > 1) {
            TabBar(
                items = items,
                activeIndex = activeIndex,
                keyOf = keyOf,
                titleOf = titleOf,
                countOf = countOf,
                onSelect = { index ->
                    scope.launch {
                        pagerState.showPage(index, context.contentResolver)
                    }
                }
            )
            Spacer(Modifier.height(LauncherTheme.spacing.md))
        }
        HorizontalPager(
            state = pagerState,
            key = { keyOf(items[it]) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { index ->
            page(items[index], index == activeIndex)
        }
    }
}

private suspend fun PagerState.showPage(index: Int, contentResolver: ContentResolver) {
    val animationsOff = Settings.Global.getFloat(
        contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
    if (animationsOff) {
        scrollToPage(index)
    } else {
        animateScrollToPage(index)
    }
}
