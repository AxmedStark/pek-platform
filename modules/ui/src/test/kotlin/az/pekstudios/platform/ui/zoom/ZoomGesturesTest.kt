package az.pekstudios.platform.ui.zoom

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Two pages to swipe, as a reader has them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ZoomGesturesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val pager = PagerState { 2 }
    private val zoom = ZoomState().apply { page = Size(200f, 300f) }
    private var taps = 0

    @Before
    fun showPages() = compose.setContent {
        HorizontalPager(pager, modifier = Modifier.fillMaxSize()) { index ->
            val ownZoom = if (index == 0) zoom else ZoomState()
            Box(Modifier.fillMaxSize().zoomGestures(ownZoom, onTap = { taps++ }).zoomedBy(ownZoom))
        }
    }

    @Test
    fun `one tap is passed on, two taps zoom in`() {
        compose.onRoot().performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(taps).isEqualTo(1)
        assertThat(zoom.scale).isEqualTo(1f)

        compose.onRoot().performTouchInput { doubleClick() }
        compose.mainClock.advanceTimeBy(1_000)
        assertThat(taps).isEqualTo(1)
        assertThat(zoom.scale).isEqualTo(2.5f)
    }

    @Test
    fun `two fingers zoom and turn no page`() {
        compose.onRoot().performTouchInput {
            pinch(
                start0 = center - Offset(50f, 0f),
                end0 = center - Offset(200f, 0f),
                start1 = center + Offset(50f, 0f),
                end1 = center + Offset(200f, 0f),
            )
        }
        compose.waitForIdle()

        assertThat(zoom.scale).isGreaterThan(2f)
        assertThat(pager.currentPage).isEqualTo(0)
    }

    @Test
    fun `a swipe turns the page`() {
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()

        assertThat(pager.currentPage).isEqualTo(1)
    }

    @Test
    fun `a swipe moves a page that is zoomed in, and at its edge the next one turns`() {
        compose.onRoot().performTouchInput { doubleClick() }

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertThat(pager.currentPage).isEqualTo(0)
        assertThat(zoom.offset.x).isLessThan(0f)

        repeat(2) {
            compose.onRoot().performTouchInput { swipeLeft() }
            compose.waitForIdle()
        }
        assertThat(pager.currentPage).isEqualTo(1)
    }
}
