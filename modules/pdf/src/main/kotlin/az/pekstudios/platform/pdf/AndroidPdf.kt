package az.pekstudios.platform.pdf

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import java.io.IOException

/** A PDF file, read by Android itself. Use it only inside [PdfService]. */
internal class AndroidPdf(file: ParcelFileDescriptor) : Pdf {

    private val renderer = try {
        PdfRenderer(file)
    } catch (_: SecurityException) {
        throw FileProblem(DataError.File.Protected)
    } catch (_: IOException) {
        // The app has just read the start of the file, so the storage is there.
        throw FileProblem(DataError.File.Damaged)
    }

    override val pageCount: Int = renderer.pageCount

    override fun openPage(index: Int): PdfPage = try {
        AndroidPdfPage(renderer.openPage(index))
    } catch (_: IllegalStateException) {
        throw FileProblem(DataError.File.Damaged)
    }

    override fun close() = renderer.close()
}

private class AndroidPdfPage(private val page: PdfRenderer.Page) : PdfPage {

    override val width: Int = page.width
    override val height: Int = page.height

    override fun drawOn(picture: Bitmap) = page.render(picture, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

    override fun close() = page.close()
}
