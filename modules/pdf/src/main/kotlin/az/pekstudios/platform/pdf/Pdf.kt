package az.pekstudios.platform.pdf

import android.graphics.Bitmap
import java.io.Closeable

/** An open PDF file. Only one page can be open at the same time. */
internal interface Pdf : Closeable {

    val pageCount: Int

    fun openPage(index: Int): PdfPage
}

/** A page has no pixels, only a shape. It can be drawn at any size. */
internal interface PdfPage : Closeable {

    val width: Int
    val height: Int

    /** Fills the whole picture. What the page leaves empty stays as it is. */
    fun drawOn(picture: Bitmap)
}
