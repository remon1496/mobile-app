package io.music_assistant.client.ui.compose.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.music_assistant.client.nav.BottomBarDockShape
import io.music_assistant.client.nav.BottomBarFrame
import io.music_assistant.client.nav.LocalBottomBarFrame

@Composable
fun FloatingBar(
    expanded: Boolean = false,
    onExpand: (Boolean) -> Unit = {},
    content: @Composable (expanded: Boolean, contentPadding: PaddingValues) -> Unit,
) {
    val clip by animateDpAsState(if (expanded) 0.dp else 16.dp)
    val padding by animateDpAsState(if (expanded) 0.dp else 8.dp)
    // On the dock behind the floating bottom bar, the card keeps only one rim to the bar below it, the same as
    // the dock shows above and beside it. Elsewhere (wide layout, vertical bar) it keeps its full padding.
    val docked = LocalBottomBarFrame.current != null
    val bottomPadding by animateDpAsState(
        when {
            expanded -> 0.dp
            docked -> DockRim
            else -> 8.dp
        },
    )
    val paddingValues = PaddingValues(start = padding, top = padding, end = padding, bottom = bottomPadding)

    Surface(
        modifier = Modifier
            .testTag(FloatingBarSemantics.TAG)
            // Collapsed, the bar sits above the system navigation bar, and the content scrolls behind
            // it. A layout that pads the content for the bar already consumes the inset. Expanded,
            // the bar keeps its background under the system bar and insets its content below.
            .then(
                if (expanded) {
                    Modifier
                } else {
                    Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                },
            )
            .padding(paddingValues)
            .fillMaxWidth()
            .let {
                if (expanded) {
                    it.fillMaxHeight()
                } else {
                    it.wrapContentHeight().clickable(interactionSource = null, indication = null) { onExpand(true) }
                }
            },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(clip),
    ) {
        Column {
            val contentPadding = if (expanded) {
                val windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Bottom)
                windowInsets.asPaddingValues()
            } else {
                PaddingValues()
            }

            content(expanded, contentPadding)
        }
    }
}

@Composable
fun FloatingBarLayout(
    modifier: Modifier = Modifier,
    // The floating bottom bar below, or null. The content runs behind it, the floating bar sits above it, and one
    // dock surface lies behind both, so the player and the bar read as one element, like in the web frontend.
    bottomBar: BottomBarFrame? = null,
    floatingBar: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit = {},
) {
    val bottomBarHeight = bottomBar?.coveredHeight ?: 0.dp
    val dockColor = MaterialTheme.colorScheme.background.copy(alpha = DockAlpha)
    SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val floatingBarPlaceable =
            subcompose("floatingBar") { Box(modifier = Modifier.wrapContentHeight()) { floatingBar() } }
                .first()
                .measure(looseConstraints)

        val contentSubcompose = subcompose("content") {
            Box(modifier = Modifier.fillMaxSize()) {
                val coveredHeight = floatingBarPlaceable.height.toDp() + bottomBarHeight
                content(PaddingValues(bottom = coveredHeight))

                FloatingBarShadow(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .height(coveredHeight + WashFadeHeight),
                )
            }
        }
        val contentPlaceable = contentSubcompose.first().measure(looseConstraints)

        val layoutWidth = constraints.maxWidth
        val layoutHeight = constraints.maxHeight

        // The dock reaches from one rim above the player card (the card keeps 8 dp inside the floating bar) down
        // to the bottom of the bar card. Without a player it is just the bar card.
        val dockPlaceable = bottomBar?.let { frame ->
            val dockHeight = frame.height.roundToPx() +
                (floatingBarPlaceable.height - DockRim.roundToPx()).coerceAtLeast(0)
            val dockWidth = (layoutWidth - 2 * frame.sideMargin.roundToPx()).coerceAtLeast(0)
            subcompose("dock") { Box(Modifier.background(dockColor, BottomBarDockShape)) }
                .first()
                .measure(Constraints.fixed(dockWidth, dockHeight))
        }
        val dockX = bottomBar?.sideMargin?.roundToPx() ?: 0
        val dockBottom = layoutHeight - (bottomBar?.bottomMargin?.roundToPx() ?: 0)

        layout(layoutWidth, layoutHeight) {
            contentPlaceable.place(0, 0)
            dockPlaceable?.let { it.place(dockX, dockBottom - it.height) }
            floatingBarPlaceable.place(0, layoutHeight - bottomBarHeight.roundToPx() - floatingBarPlaceable.height)
        }
    }
}

/**
 * The wash behind the player and the bottom bar, after the scrim of the web frontend (`Footer.vue`). The web
 * blurs what scrolls under the bars. Compose has no cross-platform backdrop blur, so this tints with the
 * background colour instead, with the same ramp: full from the bottom to 35%, 55% at 65%, gone at the top.
 */
@Composable
private fun FloatingBarShadow(modifier: Modifier) {
    val wash = MaterialTheme.colorScheme.background.copy(alpha = WashAlpha)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.35f to wash.copy(alpha = WashAlpha * WashMidFraction),
                    0.65f to wash,
                    1f to wash,
                ),
            ),
    )
}

// Like the web scrim, the wash reaches a bit above the player, so it fades out above the bar, not across it.
private val WashFadeHeight = 20.dp

// The dock shows this far around the player card, and its tint is the one of the web bar: the background at 70%.
private val DockRim = 4.dp
private const val DockAlpha = 0.7f
private const val WashAlpha = 0.8f
private const val WashMidFraction = 0.55f

object FloatingBarSemantics {
    const val TAG = "FloatingBar"
}

@Preview
@Composable
private fun PreviewFloatingBarRow() {
    FloatingBarLayout(
        floatingBar = {
            FloatingBar { _, _ ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Left")
                    Text("Right")
                }
            }
        },
    )
}

@Preview
@Composable
private fun PreviewFloatingBarColumn() {
    FloatingBarLayout(
        floatingBar = {
            FloatingBar { _, _ ->
                Column {
                    Text("Top")
                    Text("Bottom")
                }
            }
        },
    )
}

@Preview
@Composable
private fun PreviewFloatingBarExpanded() {
    FloatingBarLayout(floatingBar = {
        FloatingBar(expanded = true) { _, _ ->
            Column {
                Text("Top")
                Text("Bottom")
            }
        }
    })
}
