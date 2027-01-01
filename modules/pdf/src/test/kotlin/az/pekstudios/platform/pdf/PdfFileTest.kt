package az.pekstudios.platform.pdf

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Color
import android.os.DeadObjectException
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.files.FileProblem
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PdfFileTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val pdfs = mutableListOf<FakePdf>()

    private lateinit var file: ParcelFileDescriptor

    @Before
    fun answerAtOnce() {
        shadowOf(app).setBindServiceCallsOnServiceConnectedDirectly(true)
    }

    @Test
    fun `every page becomes a picture, in the order of the file`() {
        val pdf = open(FakePdfPage(Color.RED), FakePdfPage(Color.GREEN), FakePdfPage(Color.BLUE))

        val colors = List(pdf.pageCount) { pdf.picture(it).getPixel(10, 10) }

        assertThat(colors).containsExactly(Color.RED, Color.GREEN, Color.BLUE).inOrder()
    }

    /** The picture travels in parts, and every one of them has to come to its place. */
    @Test
    fun `the whole picture arrives, and paper is white`() {
        val picture = open(FakePdfPage(Color.RED)).picture(0, width = 201)
        val pixels = IntArray(201 * 301)
        picture.getPixels(pixels, 0, 201, 0, 0, 201, 301)

        val rows = pixels.toList().chunked(201).map { it.toSet().single() }

        assertThat(rows.take(150)).containsExactlyElementsIn(List(150) { Color.RED })
        assertThat(rows.takeLast(150)).containsExactlyElementsIn(List(150) { Color.WHITE })
        assertThat(picture.hasAlpha()).isFalse()
    }

    @Test
    fun `a page is drawn as wide as it is needed`() {
        val pdf = open(FakePdfPage(Color.RED, width = 200, height = 300))

        assertThat(pdf.sizeOf(0, width = 1_000)).isEqualTo(1_000 to 1_500)
        assertThat(pdf.sizeOf(0, width = 50)).isEqualTo(50 to 75)
        assertThat(pdf.sizeOf(0, width = 0)).isEqualTo(1 to 1)
    }

    @Test
    fun `no page takes more memory than allowed`() {
        val limits = PdfLimits(pictureBytes = 40_000)
        val pdf = open(
            FakePdfPage(Color.RED, width = 200, height = 200),
            FakePdfPage(Color.RED, width = 100, height = 400),
            FakePdfPage(Color.RED, width = 1, height = Int.MAX_VALUE),
            FakePdfPage(Color.RED, width = Int.MAX_VALUE, height = 1),
            limits = limits,
        )

        assertThat(pdf.sizeOf(0, width = Int.MAX_VALUE)).isEqualTo(100 to 100)
        assertThat(pdf.sizeOf(1, width = 100)).isEqualTo(50 to 200)
        assertThat(pdf.sizeOf(2, width = 100)).isEqualTo(1 to 10_000)
        assertThat(pdf.sizeOf(3, width = Int.MAX_VALUE)).isEqualTo(10_000 to 1)
    }

    @Test
    fun `a file that cannot be shown says why, and is closed`() {
        assertThat(errorOf()).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(FakePdfPage(Color.RED), FakePdfPage(Color.RED), limits = PdfLimits(pages = 1)))
            .isEqualTo(DataError.File.TooLarge)
        answerWith(PdfBinder(PdfLimits(), giveUp = { }) { throw FileProblem(DataError.File.Protected) })
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Protected))

        assertThat(file.fileDescriptor.valid()).isFalse()
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    @Test
    fun `a bad page says why and does not affect the others`() {
        val pdf = open(
            FakePdfPage(Color.RED, width = 0),
            FakePdfPage(Color.RED, height = -1),
            FakePdfPage(Color.RED, onDraw = { throw FileProblem(DataError.File.Damaged) }),
            FakePdfPage(Color.GREEN),
        )

        repeat(3) { index ->
            assertThat(pdf.readPage(index, width = 100)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
        }
        assertThat(pdf.picture(3).getPixel(10, 10)).isEqualTo(Color.GREEN)
    }

    /** Android ends the process when a file is closed before its page. */
    @Test
    fun `pages and files are closed after use, also bad ones`() {
        val good = FakePdfPage(Color.RED)
        val bad = FakePdfPage(Color.RED, onDraw = { throw FileProblem(DataError.File.Damaged) })
        val pdf = open(good, bad)
        repeat(2) { pdf.readPage(it, width = 100) }

        assertThat(good.isClosed).isTrue()
        assertThat(bad.isClosed).isTrue()
        assertThat(pdfs).hasSize(3)
        assertThat(pdfs.all { it.isClosed }).isTrue()
    }

    @Test
    fun `closing closes the file and lets the process go`() {
        val pdf = open(FakePdfPage(Color.RED))
        assertThat(file.fileDescriptor.valid()).isTrue()

        pdf.close()

        assertThat(file.fileDescriptor.valid()).isFalse()
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    @Test
    fun `a file that crashes the process is damaged`() {
        answerWith(TestService(find = { throw DeadObjectException() }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        answerWith(TestService(find = { writeInt(2) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    /** Android ends processes when it needs memory, and a bad page crashes the process for the next one too. */
    @Test
    fun `a page gets a new process when the old one is gone`() {
        val pdf = open(TestService(read = { throw DeadObjectException() }))
        val old = shadowOf(app).boundServiceConnections.single()
        answerWith(binderOf(FakePdfPage(Color.RED), limits = PdfLimits()))

        assertThat(pdf.picture(0).getPixel(10, 10)).isEqualTo(Color.RED)
        assertThat(shadowOf(app).boundServiceConnections).hasSize(1)
        assertThat(shadowOf(app).boundServiceConnections).doesNotContain(old)
    }

    @Test
    fun `a closed file does not start the process again`() {
        val pdf = open(TestService(read = { throw DeadObjectException() }))
        pdf.close()

        assertThat(pdf.readPage(0, width = 100)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    @Test
    fun `without the process the file is unavailable`() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, PdfService::class.java))

        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    /** A harmful file could take over the process, so its answers are checked as well. */
    @Test
    fun `answers that ask for too much are refused`() {
        answerWith(TestService(find = { writeInt(Int.MAX_VALUE) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.TooLarge))

        answerWith(TestService(find = { writeInt(0) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        answerWith(TestService(find = { writeInt(-1_000) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    @Test
    fun `pictures that nobody could show are refused`() {
        assertThat(errorOfPicture(width = Int.MAX_VALUE, height = 1)).isEqualTo(DataError.File.TooLarge)
        assertThat(errorOfPicture(width = 1, height = Int.MAX_VALUE)).isEqualTo(DataError.File.TooLarge)
        // This many pixels are more than any number, so the result would be small again.
        assertThat(errorOfPicture(width = 65_536, height = 65_536)).isEqualTo(DataError.File.TooLarge)
        assertThat(errorOfPicture(width = 0, height = 10)).isEqualTo(DataError.File.Damaged)
        assertThat(errorOfPicture(width = 10, height = 0)).isEqualTo(DataError.File.Damaged)
        // The pixels are missing.
        assertThat(errorOfPicture(width = 10, height = 10)).isEqualTo(DataError.File.Damaged)
    }

    private fun errorOfPicture(width: Int, height: Int): DataError? {
        val service = TestService(
            read = {
                writeInt(width)
                writeInt(height)
            },
        )
        return (open(service).readPage(0, width = 100) as? PekResult.Failure)?.error
    }

    private fun PdfFile.picture(index: Int, width: Int = 100): Bitmap =
        readPage(index, width).let { checkNotNull(it.getOrNull()) { "$it" } }

    private fun PdfFile.sizeOf(index: Int, width: Int): Pair<Int, Int> =
        picture(index, width).let { it.width to it.height }

    private fun open(vararg pages: FakePdfPage, limits: PdfLimits = PdfLimits()): PdfFile =
        open(binderOf(*pages, limits = limits), limits)

    private fun open(service: IBinder, limits: PdfLimits = PdfLimits()): PdfFile {
        answerWith(service)
        return openFile(limits).let { checkNotNull(it.getOrNull()) { "$it" } }
    }

    private fun errorOf(vararg pages: FakePdfPage, limits: PdfLimits = PdfLimits()): DataError? {
        answerWith(binderOf(*pages, limits = limits))
        return (openFile(limits) as? PekResult.Failure)?.error
    }

    private fun openFile(limits: PdfLimits = PdfLimits()): PekResult<PdfFile> {
        file = folder.newFile().apply { writeText("%PDF-1.7") }.forReading()
        return PdfFile.open(app, file, limits)
    }

    private fun binderOf(vararg pages: FakePdfPage, limits: PdfLimits) =
        PdfBinder(limits, giveUp = { }) { FakePdf(pages.toList()).also(pdfs::add) }

    private fun answerWith(service: IBinder) =
        shadowOf(app).setComponentNameAndServiceForBindService(ComponentName(app, PdfService::class.java), service)
}
