package az.pekstudios.platform.pdf

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.onFailure
import az.pekstudios.platform.files.readingFile
import az.pekstudios.platform.pdf.process.PagesInProcess
import java.io.Closeable

/**
 * An open PDF. Another process draws its pages, see [PdfService]. They come one after the other, and nothing is
 * copied. Opening and reading block, so call them off the main thread.
 */
class PdfFile private constructor(private val pages: PagesInProcess, private val limits: PdfLimits) :
    Closeable by pages {

    val pageCount: Int = pages.count

    /**
     * The picture is as wide as [width], in the shape of the page. It is only narrower when it would take too
     * much memory.
     */
    fun readPage(index: Int, width: Int): PekResult<Bitmap> = readingFile {
        pages.read(index, width) { readPicture(limits) }
    }

    companion object {
        /** Takes over [file]: it is closed together with the PDF, or right away when opening fails. */
        fun open(context: Context, file: ParcelFileDescriptor): PekResult<PdfFile> = open(context, file, PdfLimits())

        internal fun open(context: Context, file: ParcelFileDescriptor, limits: PdfLimits): PekResult<PdfFile> =
            readingFile {
                PdfFile(PagesInProcess.find(context, PdfService::class.java, file, limits.pages), limits)
            }.onFailure { file.close() }
    }
}
