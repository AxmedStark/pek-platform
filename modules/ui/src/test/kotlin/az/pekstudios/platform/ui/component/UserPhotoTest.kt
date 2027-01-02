package az.pekstudios.platform.ui.component

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserPhotoTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a photo can be tapped`() {
        var taps = 0
        compose.setContent { UserPhoto(null, 100.dp, "Change photo", onClick = { taps++ }) }

        compose.onNodeWithContentDescription("Change photo").assertHasClickAction().performClick()

        assertThat(taps).isEqualTo(1)
    }

    /** A screen reader would offer a tap that does nothing. */
    @Test
    fun `a photo that is only shown is no button`() {
        compose.setContent { UserPhoto(null, 100.dp, "Photo", onClick = null) }

        compose.onNodeWithContentDescription("Photo").assertHasNoClickAction()
    }
}
