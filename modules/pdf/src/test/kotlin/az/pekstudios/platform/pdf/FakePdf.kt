package az.pekstudios.platform.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/** Android's own PDF code works only on a real Android, so the tests on the computer use this one. */
internal class FakePdf(private val pages: List<FakePdfPage>) : Pdf {

    var isClosed = false
        private set

    override val pageCount: Int = pages.size

    override fun openPage(index: Int): PdfPage = pages[index]

    override fun close() {
        isClosed = true
    }
}

/** Its upper half has the [color], and its lower half stays empty. */
internal class FakePdfPage(
    private val color: Int,
    override val width: Int = 200,
    override val height: Int = 300,
    private val onDraw: () -> Unit = { },
) : PdfPage {

    var isClosed = false
        private set

    override fun drawOn(picture: Bitmap) {
        onDraw()
        val paint = Paint().also { it.color = color }
        Canvas(picture).drawRect(0f, 0f, picture.width.toFloat(), picture.height / 2f, paint)
    }

    override fun close() {
        isClosed = true
    }
}
