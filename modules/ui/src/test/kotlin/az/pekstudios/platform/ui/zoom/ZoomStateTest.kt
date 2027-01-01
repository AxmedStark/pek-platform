package az.pekstudios.platform.ui.zoom

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ZoomStateTest {

    /** The page fills the width, and leaves 100 free above and below it. */
    private val zoom = ZoomState().apply {
        screen = Size(400f, 800f)
        page = Size(200f, 300f)
    }
    private val middle = Offset(200f, 400f)

    @Test
    fun `a page is never smaller than the screen allows, and never larger than five times that`() {
        zoom.zoomBy(0.5f, middle)
        assertThat(zoom.scale).isEqualTo(1f)

        zoom.zoomBy(100f, middle)
        assertThat(zoom.scale).isEqualTo(5f)
    }

    @Test
    fun `what is under the fingers stays there`() {
        zoom.zoomBy(2f, Offset(300f, 500f))

        // 100 right of and below the middle, twice as far after zooming, moved back by 100.
        assertThat(zoom.offset).isEqualTo(Offset(-100f, -100f))
    }

    @Test
    fun `a page can't be moved past its edge`() {
        zoom.zoomBy(2f, middle)

        zoom.moveBy(Offset(1000f, 1000f))

        // 800 x 1200 on a screen of 400 x 800
        assertThat(zoom.offset).isEqualTo(Offset(200f, 200f))
    }

    /** At the edge the finger turns the page instead. */
    @Test
    fun `it knows whether there is more of the page to see`() {
        assertThat(zoom.canMove(Offset(50f, 0f))).isFalse()

        zoom.zoomBy(2f, middle)
        assertThat(zoom.canMove(Offset(50f, 0f))).isTrue()

        zoom.moveBy(Offset(200f, 0f))
        assertThat(zoom.canMove(Offset(50f, 5f))).isFalse()
        assertThat(zoom.canMove(Offset(-50f, 5f))).isTrue()
        assertThat(zoom.canMove(Offset(5f, 50f))).isTrue()
    }

    @Test
    fun `a page that fits in one direction stays in the middle there`() {
        zoom.zoomBy(1.2f, middle)

        zoom.moveBy(Offset(0f, 50f))

        assertThat(zoom.offset.y).isEqualTo(0f)
    }

    @Test
    fun `a double tap zooms in there, and the next one out again`() {
        zoom.toggle(Offset(200f, 500f))
        assertThat(zoom.scale).isEqualTo(2.5f)
        assertThat(zoom.offset).isEqualTo(Offset(0f, -150f))

        zoom.toggle(middle)
        assertThat(zoom.scale).isEqualTo(1f)
        assertThat(zoom.offset).isEqualTo(Offset.Zero)
    }

    @Test
    fun `without a picture there is nothing to zoom`() {
        val empty = ZoomState().apply { screen = Size(400f, 800f) }

        empty.toggle(middle)

        assertThat(empty.scale).isEqualTo(1f)
    }
}
