package io.music_assistant.client.nav

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where the floating bottom bar sits, so the content can draw one surface (the dock) behind the bar and
 * its own floating content, like the web frontend draws one surface behind its player and its bar.
 */
data class BottomBarFrame(
    /** Height of the bar card. */
    val height: Dp,
    /** Space between the bar card and the bottom edge. */
    val bottomMargin: Dp,
    /** Space between the bar card and each side edge. */
    val sideMargin: Dp,
) {
    /** Height that the bar covers, from the bottom edge. */
    val coveredHeight: Dp get() = height + bottomMargin
}

/** The frame of the floating bottom bar while it shows, else null (wide layout, vertical bar, expanded player). */
val LocalBottomBarFrame = staticCompositionLocalOf<BottomBarFrame?> { null }

/**
 * The shape of the dock and of the bar card. The top follows the 16 dp corners of the player card one rim
 * inside it; the bottom is rounder, so it does not fight the curve of the screen corner (web: 20/20/32/32).
 */
val BottomBarDockShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 32.dp, bottomStart = 32.dp)
