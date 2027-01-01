package az.pekstudios.platform.pdf

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

private const val RED = "1 0 0"
private const val GREEN = "0 1 0"
private const val BLUE = "0 0 1"

/** Android's own PDF code in its real process. Everything else is tested without a phone, in PdfFileTest. */
@RunWith(AndroidJUnit4::class)
class PdfServiceTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @get:Rule
    val folder = TemporaryFolder(app.filesDir)

    @Test
    fun everyPageBecomesAPicture() {
        open(pdfOf(TestPage(RED), TestPage(GREEN), TestPage(BLUE))).use { pdf ->
            assertThat(pdf.colors()).containsExactly(Color.RED, Color.GREEN, Color.BLUE).inOrder()
            // Back to the start of the file.
            assertThat(pdf.picture(0).lowerColor()).isEqualTo(Color.RED)
        }
    }

    /** As wide as a zoomed page on a large phone. */
    @Test
    fun aLargePageArrivesWhole() {
        val picture = open(pdfOf(TestPage(RED))).use { it.picture(0, width = 2_880) }

        assertThat(picture.width to picture.height).isEqualTo(2_880 to 4_320)
        listOf(0, 1_440, 2_879).forEach { x ->
            assertThat(picture.getPixel(x, 0)).isEqualTo(Color.WHITE)
            assertThat(picture.getPixel(x, 2_158)).isEqualTo(Color.WHITE)
            assertThat(picture.getPixel(x, 2_161)).isEqualTo(Color.RED)
            assertThat(picture.getPixel(x, 4_319)).isEqualTo(Color.RED)
        }
    }

    @Test
    fun aFileThatCannotBeReadSaysWhy() {
        assertThat(errorOf(pdfOf(TestPage(RED), isLocked = true))).isEqualTo(DataError.File.Protected)
        assertThat(errorOf("%PDF-1.4 and nothing else".toByteArray())).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun aBadPageDoesNotAffectTheOthers() {
        open(pdfOf(TestPage(RED), TestPage(GREEN, isMissing = true), TestPage(BLUE))).use { pdf ->
            assertThat(pdf.colors()).containsExactly(Color.RED, DataError.File.Damaged, Color.BLUE).inOrder()
        }
    }

    /** Android closes the files of streams that nobody uses any more. The file of an open PDF is none of them. */
    @Test
    fun theFileStaysOpenWhenAndroidFreesMemory() {
        open(pdfOf(TestPage(RED), TestPage(GREEN))).use { pdf ->
            Runtime.getRuntime().gc()
            System.runFinalization()

            assertThat(pdf.colors()).containsExactly(Color.RED, Color.GREEN).inOrder()
        }
    }

    @Test
    fun aCrashOfTheProcessDoesNotCloseTheFile() {
        open(pdfOf(TestPage(RED), TestPage(GREEN))).use { pdf ->
            assertThat(pdf.colors()).containsExactly(Color.RED, Color.GREEN).inOrder()

            val process = processId(":pdf")
            crash(process)

            assertThat(pdf.colors()).containsExactly(Color.RED, Color.GREEN).inOrder()
            assertThat(processId(":pdf")).isNotEqualTo(process)
        }
    }

    /** Android gives a process without permissions a user of its own, whose name has an "i". */
    @Test
    fun theProcessHasNoRights() {
        open(pdfOf(TestPage(RED))).use {
            assertThat(userOf(processId(":pdf"))).matches("u\\d+_i\\d+")
        }
    }

    private fun PdfFile.colors(): List<Any?> = List(pageCount) {
        when (val page = readPage(it, width = 100)) {
            is PekResult.Success -> page.data.lowerColor()
            is PekResult.Failure -> page.error
        }
    }

    private fun Bitmap.lowerColor() = getPixel(width / 2, height - 1)

    private fun PdfFile.picture(index: Int, width: Int = 100): Bitmap =
        readPage(index, width).let { checkNotNull(it.getOrNull()) { "$it" } }

    private fun open(pdf: ByteArray): PdfFile = openFile(pdf).let { checkNotNull(it.getOrNull()) { "$it" } }

    private fun errorOf(pdf: ByteArray): DataError? = (openFile(pdf) as? PekResult.Failure)?.error

    private fun openFile(pdf: ByteArray): PekResult<PdfFile> {
        val file = folder.newFile().apply { writeBytes(pdf) }
        return PdfFile.open(app, ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    }
}
