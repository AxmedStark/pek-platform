package az.pekstudios.platform.ui.zoom

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize

/**
 * For the space around one page of a pager. Two fingers or a double tap zoom in, a single tap is an [onTap].
 * A screen reader does not tap, so give it its own action.
 */
@Composable
fun Modifier.zoomGestures(zoom: ZoomState, onTap: () -> Unit): Modifier {
    val currentOnTap by rememberUpdatedState(onTap)
    return this
        .onSizeChanged { zoom.screen = it.toSize() }
        .pointerInput(zoom) {
            detectTapGestures(onDoubleTap = { zoom.toggle(it) }, onTap = { currentOnTap() })
        }
        // It comes last, so that it sees a finger first. What it uses is no tap and turns no page.
        .pointerInput(zoom) { detectZoom(zoom) }
}

/** For the picture inside that space, which has to fill it. */
fun Modifier.zoomedBy(zoom: ZoomState): Modifier = graphicsLayer {
    scaleX = zoom.scale
    scaleY = zoom.scale
    translationX = zoom.offset.x
    translationY = zoom.offset.y
}

/**
 * Two fingers zoom, one finger moves a page that is zoomed in. A finger that
 * can't move the page any further is left to the pager, which turns the page.
 */
private suspend fun PointerInputScope.detectZoom(zoom: ZoomState) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false)
    var distance = Offset.Zero
    var isOurs = false
    do {
        val event = awaitPointerEvent()
        distance += event.calculatePan()
        val isDrag = distance.getDistance() > viewConfiguration.touchSlop
        val isAlone = event.changes.size == 1

        // Decided once: a finger that reaches the edge does not suddenly turn the page.
        val isForPager = !isOurs && isDrag && isAlone && !zoom.canMove(distance)
        val isTaken = isForPager || event.changes.any { it.isConsumed }
        isOurs = isOurs || (!isTaken && (isDrag || !isAlone))
        if (isOurs) zoom.follow(event)
    } while (!isTaken && event.changes.any { it.pressed })
}

private fun ZoomState.follow(event: PointerEvent) {
    val middle = event.calculateCentroid(useCurrent = false)
    if (middle != Offset.Unspecified) zoomBy(event.calculateZoom(), middle)
    moveBy(event.calculatePan())
    event.changes.forEach { it.consume() }
}
