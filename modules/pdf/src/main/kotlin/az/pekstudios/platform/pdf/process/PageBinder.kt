package az.pekstudios.platform.pdf.process

import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.files.readingFile
import java.io.Closeable
import java.io.DataOutputStream

/** Answers the app from inside the process that reads files. [F] is an open file of the kind that it can read. */
abstract class PageBinder<F : Closeable>(
    /** Ends the process, because the libraries cannot be stopped in any other way. */
    private val giveUp: () -> Unit,
    private val open: (ParcelFileDescriptor) -> F,
) : IPageService.Stub() {

    private val timer = Handler(Looper.getMainLooper())

    /** Where the pages are, in reading order. */
    protected abstract fun findPages(document: F): List<Int>

    /** Reads the page, and gives back what writes it into the answer. By then the file is closed again. */
    protected abstract fun readPage(document: F, position: Int, width: Int): DataOutputStream.() -> Unit

    final override fun findPages(file: ParcelFileDescriptor, answer: ParcelFileDescriptor) = answer(file, answer) {
        val positions = findPages(it)
        return@answer {
            writeInt(positions.size)
            positions.forEach(::writeInt)
        }
    }

    final override fun readPage(file: ParcelFileDescriptor, position: Int, width: Int, answer: ParcelFileDescriptor) =
        answer(file, answer) { readPage(it, position, width) }

    private fun answer(
        file: ParcelFileDescriptor,
        answer: ParcelFileDescriptor,
        read: (F) -> DataOutputStream.() -> Unit,
    ) {
        // The app may have stopped listening, because nobody waits for this page any more. That is fine.
        readingFile {
            DataOutputStream(ParcelFileDescriptor.AutoCloseOutputStream(answer).buffered()).use { stream ->
                val result = inTime(stream) {
                    readingFile { file.use { open(it).use(read) } }
                }
                when (result) {
                    is PekResult.Success -> result.data(stream)
                    is PekResult.Failure -> stream.writeInt(result.error.toAnswer())
                }
            }
        }
    }

    private fun <T> inTime(stream: DataOutputStream, block: () -> T): T {
        val end = Runnable {
            readingFile {
                stream.writeInt(DataError.File.TooLarge.toAnswer())
                stream.flush()
            }
            giveUp()
        }
        timer.postDelayed(end, MAX_MILLIS)
        return try {
            block()
        } finally {
            timer.removeCallbacks(end)
        }
    }

    private companion object {
        /** A page near the end of a large RAR can take some seconds, when all pages are packed as one block. */
        const val MAX_MILLIS = 30_000L
    }
}
