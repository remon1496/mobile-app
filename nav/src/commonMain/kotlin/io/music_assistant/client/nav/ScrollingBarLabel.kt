package io.music_assistant.client.nav

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * A one-line label of the bottom bar that scrolls when it is too long, for example a long player name.
 *
 * A label that fits is centered and never moves. A label that does not fit rests at its start with an
 * ellipsis and no fade. From time to time it scrolls to its end and back. Only while it moves do the
 * edges that hide text fade, so a label at rest is always sharp.
 */
@Composable
internal fun ScrollingBarLabel(text: String, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val speedPxPerSecond = with(LocalDensity.current) { SCROLL_SPEED_PER_SECOND.toPx() }
    var moving by remember(text) { mutableStateOf(false) }

    LaunchedEffect(text, scroll.maxValue, speedPxPerSecond) {
        moving = false
        scroll.scrollTo(0)
        val distance = scroll.maxValue
        if (distance == 0) return@LaunchedEffect
        val duration = (distance * MILLIS_PER_SECOND / speedPxPerSecond).toInt().coerceAtLeast(MIN_SCROLL_MILLIS)
        while (true) {
            delay(REST_MILLIS)
            moving = true
            scroll.animateScrollTo(distance, tween(durationMillis = duration, easing = LinearEasing))
            delay(END_PAUSE_MILLIS)
            scroll.animateScrollTo(0, tween(durationMillis = duration, easing = LinearEasing))
            moving = false
        }
    }

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // The scrolling copy also measures the label: maxValue is how far the text overflows.
        Text(
            text,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .graphicsLayer { alpha = if (moving || scroll.maxValue == 0) 1f else 0f }
                .then(if (moving) Modifier.scrollFadingEdges(scroll) else Modifier)
                .horizontalScroll(scroll, enabled = false),
        )
        if (!moving && scroll.maxValue > 0) {
            Text(
                text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                // The scrolling copy carries the text for accessibility and tests.
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            )
        }
    }
}

/** Fades an edge only while text is hidden behind it, in proportion to how much is hidden. */
private fun Modifier.scrollFadingEdges(scroll: ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = FADE_EDGE.toPx().coerceAtMost(size.width / 2f)
        val start = (scroll.value / edge).coerceIn(0f, 1f) * edge
        val end = ((scroll.maxValue - scroll.value) / edge).coerceIn(0f, 1f) * edge
        if (start > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(0f to Color.Transparent, (start / size.width) to Color.Black),
                blendMode = BlendMode.DstIn,
            )
        }
        if (end > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(((size.width - end) / size.width) to Color.Black, 1f to Color.Transparent),
                blendMode = BlendMode.DstIn,
            )
        }
    }

private val FADE_EDGE = 8.dp
private val SCROLL_SPEED_PER_SECOND = 30.dp
private const val MILLIS_PER_SECOND = 1000f
private const val MIN_SCROLL_MILLIS = 600
private const val REST_MILLIS = 3000L
private const val END_PAUSE_MILLIS = 1200L
