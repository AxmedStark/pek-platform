package az.pekstudios.platform.pdf.process

import android.graphics.Color
import android.os.Looper
import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.pdf.FakePdf
import az.pekstudios.platform.pdf.FakePdfPage
import az.pekstudios.platform.pdf.PdfBinder
import az.pekstudios.platform.pdf.PdfLimits
import az.pekstudios.platform.pdf.forReading
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PageBinderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private var hasGivenUp = false

    /** A harmful file can keep the library busy forever. */
    @Test
    fun `a file that takes too long is given up, and the app hears about it`() {
        assertThat(findPagesIn(Duration.ofSeconds(31))).isEqualTo(DataError.File.TooLarge.toAnswer())
        assertThat(hasGivenUp).isTrue()
    }

    @Test
    fun `a file that is read in time is not given up later`() {
        assertThat(findPagesIn(Duration.ofSeconds(29))).isEqualTo(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(5))

        assertThat(hasGivenUp).isFalse()
    }

    /** The number that the answer starts with. */
    private fun findPagesIn(time: Duration): Int {
        val binder = PdfBinder(PdfLimits(), giveUp = { hasGivenUp = true }) {
            shadowOf(Looper.getMainLooper()).idleFor(time)
            FakePdf(listOf(FakePdfPage(Color.RED)))
        }
        val (answer, target) = ParcelFileDescriptor.createPipe()
        binder.findPages(folder.newFile().forReading(), target)
        return DataInputStream(ParcelFileDescriptor.AutoCloseInputStream(answer)).use { it.readInt() }
    }
}
