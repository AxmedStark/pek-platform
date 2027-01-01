package az.pekstudios.platform.pdf

import android.graphics.Bitmap
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import az.pekstudios.platform.pdf.process.readCount
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer

internal const val BYTES_PER_PIXEL = 4

/** A picture is large, so it goes through the pipe in parts instead of being in the memory twice. */
private const val ROWS_AT_ONCE = 64

/** Width, height, and all pixels row by row. */
internal fun DataOutputStream.writePicture(picture: Bitmap) {
    writeInt(picture.width)
    writeInt(picture.height)
    picture.forEachPart { pixels, bytes, row, rows ->
        picture.getPixels(pixels, 0, picture.width, 0, row, picture.width, rows)
        bytes.asIntBuffer().put(pixels)
        write(bytes.array(), 0, rows * picture.width * BYTES_PER_PIXEL)
    }
}

internal fun DataInputStream.readPicture(limits: PdfLimits): Bitmap {
    val maxPixels = limits.pictureBytes / BYTES_PER_PIXEL
    val width = readCount(maxPixels)
    val height = readCount(maxPixels)
    if (width == 0 || height == 0) throw FileProblem(DataError.File.Damaged)
    if (width.toLong() * height > maxPixels) throw FileProblem(DataError.File.TooLarge)

    val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    // Paper has no holes, and Android draws such a picture faster.
    picture.setHasAlpha(false)
    picture.forEachPart { pixels, bytes, row, rows ->
        readFully(bytes.array(), 0, rows * width * BYTES_PER_PIXEL)
        bytes.asIntBuffer().get(pixels)
        picture.setPixels(pixels, 0, width, 0, row, width, rows)
    }
    return picture
}

private inline fun Bitmap.forEachPart(block: (pixels: IntArray, bytes: ByteBuffer, row: Int, rows: Int) -> Unit) {
    val pixels = IntArray(width * minOf(ROWS_AT_ONCE, height))
    val bytes = ByteBuffer.allocate(pixels.size * BYTES_PER_PIXEL)
    for (row in 0 until height step ROWS_AT_ONCE) block(pixels, bytes, row, minOf(ROWS_AT_ONCE, height - row))
}
