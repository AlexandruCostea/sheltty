package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetPage
import io.github.alexandrucostea.sheltty.state.widgets.clampedPageOf
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.SingleLineText
import io.github.alexandrucostea.sheltty.ui.common.SquareButton
import io.github.alexandrucostea.sheltty.ui.common.StackAtLargeFont
import io.github.alexandrucostea.sheltty.ui.common.isLargeFont
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

class PageState<T>(val page: WidgetPage<T>, val onChangeOffset: (Int) -> Unit)

@Composable
fun <T> rememberPageState(items: List<T>, rows: Int, vararg offsetResetKeys: Any?): PageState<T> {
    var offset by rememberSaveable(*offsetResetKeys) { mutableIntStateOf(0) }
    val page = clampedPageOf(items, offset, rows)
    LaunchedEffect(page.startIndex) { offset = page.startIndex }
    return PageState(page) { offset = it }
}

@Composable
fun WidgetPager(state: PageState<*>) {
    val page = state.page
    if (!page.hasPages) return
    val spacing = LauncherTheme.spacing
    val first = page.startIndex + 1
    val last = page.endIndex
    val label = if (first == last) {
        stringResource(R.string.widget_page_single, first, page.total)
    } else {
        stringResource(R.string.widget_page_range, first, last, page.total)
    }
    val labelText: @Composable (Modifier) -> Unit = { textModifier ->
        SingleLineText(
            text = label,
            style = LauncherTheme.type.label,
            color = LauncherTheme.palette.muted,
            modifier = textModifier
        )
    }
    val buttons: @Composable () -> Unit = {
        PageButton(R.string.widget_page_top_glyph, R.string.widget_page_top, page.canStepUp) {
            state.onChangeOffset(0)
        }
        PageButton(R.string.move_up_glyph, R.string.widget_page_up, page.canStepUp) {
            state.onChangeOffset(page.stepUpOffset())
        }
        PageButton(R.string.move_down_glyph, R.string.widget_page_down, page.canStepDown) {
            state.onChangeOffset(page.stepDownOffset())
        }
        PageButton(
            R.string.widget_page_bottom_glyph,
            R.string.widget_page_bottom,
            page.canStepDown
        ) {
            state.onChangeOffset(page.lastPageOffset())
        }
    }
    val largeFont = isLargeFont()
    val inlineMinWidth = LauncherDimens.touchTarget * 5 + spacing.xs * 3 + spacing.sm + spacing.lg
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = spacing.sm)) {
        StackAtLargeFont(
            modifier = Modifier.fillMaxWidth(),
            stacked = largeFont || maxWidth < inlineMinWidth,
            rowSpacing = spacing.xs
        ) { stacked, rowWeight ->
            labelText(if (stacked) rowWeight else rowWeight.padding(end = spacing.xs))
            if (stacked) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) { buttons() }
            } else {
                buttons()
            }
        }
    }
}

@Composable
private fun PageButton(glyph: Int, description: Int, enabled: Boolean, onClick: () -> Unit) {
    SquareButton(
        glyph = stringResource(glyph),
        description = stringResource(description),
        enabled = enabled,
        color = LauncherTheme.palette.accent,
        onClick = onClick
    )
}
