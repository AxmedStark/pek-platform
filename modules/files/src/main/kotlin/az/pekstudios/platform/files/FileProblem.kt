package az.pekstudios.platform.files

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.io.EOFException
import java.io.IOException
import java.util.zip.ZipException

/** Carries a known problem out of the code that reads a file, up to the next [readingFile]. */
class FileProblem(val error: DataError.File) : IOException("$error")

inline fun <T> readingFile(block: () -> T): PekResult<T> = try {
    PekResult.Success(block())
} catch (e: IOException) {
    PekResult.Failure(e.toFileError())
} catch (_: OutOfMemoryError) {
    // One part asked for more than the phone has left. The app itself is fine.
    PekResult.Failure(DataError.File.TooLarge)
}

fun IOException.toFileError(): DataError.File = when (this) {
    is FileProblem -> error

    // The file ends too early, or its content cannot be unpacked.
    is EOFException, is ZipException -> DataError.File.Damaged

    // The storage is gone or refuses to read.
    else -> DataError.File.Unavailable
}
