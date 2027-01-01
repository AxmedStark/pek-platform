package az.pekstudios.platform.ui.zoom

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.math.abs
import kotlin.math.min

private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/** How far one page is zoomed in, and which part of it is on the screen. */
@Stable
class ZoomState {

    /** 1 is the whole page. */
    var scale by mutableFloatStateOf(1f)
        private set

    /** From the middle of the screen to the middle of the page. */
    var offset by mutableStateOf(Offset.Zero)
        private set

    internal var screen = Size.Zero

    /** The size of the picture. Only its shape matters. Without a picture there is nothing to zoom. */
    var page = Size.Zero

    /** Zooms so that the point under the fingers stays where it is. */
    internal fun zoomBy(factor: Float, at: Offset) {
        if (page.isEmpty() || screen.isEmpty()) return
        val newScale = (scale * factor).coerceIn(1f, MAX_SCALE)
        val point = at - screen.center
        offset = point - (point - offset) * (newScale / scale)
        scale = newScale
        offset = keepOnScreen(offset)
    }

    internal fun moveBy(distance: Offset) {
        offset = keepOnScreen(offset + distance)
    }

    /** Whether there is more of the page in the direction in which the finger mostly goes. */
    internal fun canMove(distance: Offset): Boolean = if (abs(distance.x) > abs(distance.y)) {
        keepOnScreen(offset + distance).x != offset.x
    } else {
        keepOnScreen(offset + distance).y != offset.y
    }

    internal fun toggle(at: Offset) {
        if (scale > 1f) reset() else zoomBy(DOUBLE_TAP_SCALE, at)
    }

    fun reset() {
        scale = 1f
        offset = Offset.Zero
    }

    private fun keepOnScreen(offset: Offset): Offset {
        if (page.isEmpty() || screen.isEmpty()) return Offset.Zero
        val fitted = page * min(screen.width / page.width, screen.height / page.height)
        val maxX = ((fitted.width * scale - screen.width) / 2).coerceAtLeast(0f)
        val maxY = ((fitted.height * scale - screen.height) / 2).coerceAtLeast(0f)
        return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
    }
}
