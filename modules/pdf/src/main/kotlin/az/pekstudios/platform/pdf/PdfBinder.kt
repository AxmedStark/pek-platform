package az.pekstudios.platform.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import az.pekstudios.platform.pdf.process.PageBinder
import java.io.DataOutputStream
import kotlin.math.sqrt

/** Draws the pages and answers with the pictures. */
internal class PdfBinder(private val limits: PdfLimits, giveUp: () -> Unit, open: (ParcelFileDescriptor) -> Pdf) :
    PageBinder<Pdf>(giveUp, open) {

    override fun findPages(document: Pdf): List<Int> {
        val count = document.pageCount
        if (count <= 0) throw FileProblem(DataError.File.Empty)
        if (count > limits.pages) throw FileProblem(DataError.File.TooLarge)
        return List(count) { it }
    }

    override fun readPage(document: Pdf, position: Int, width: Int): DataOutputStream.() -> Unit {
        val picture = document.openPage(position).use { page ->
            page.emptyPicture(width).also {
                // A PDF does not say which color the paper has.
                it.eraseColor(Color.WHITE)
                page.drawOn(it)
            }
        }
        return { writePicture(picture) }
    }

    /** As wide as asked for, or as wide as the memory allows, in the shape of the page. */
    private fun PdfPage.emptyPicture(wanted: Int): Bitmap {
        if (width <= 0 || height <= 0) throw FileProblem(DataError.File.Damaged)
        val maxPixels = limits.pictureBytes / BYTES_PER_PIXEL
        val widest = sqrt(maxPixels.toDouble() * width / height).toLong().coerceIn(1, maxPixels)
        val pictureWidth = wanted.toLong().coerceIn(1, widest)
        val pictureHeight = (pictureWidth * height / width).coerceIn(1, maxPixels / pictureWidth)
        return Bitmap.createBitmap(pictureWidth.toInt(), pictureHeight.toInt(), Bitmap.Config.ARGB_8888)
    }
}
