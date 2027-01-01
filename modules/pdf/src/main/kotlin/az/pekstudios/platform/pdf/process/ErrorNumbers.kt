package az.pekstudios.platform.pdf.process

import az.pekstudios.platform.common.DataError

/** Only numbers go from one process to the other. The negative ones are errors. */
private val ERRORS = listOf(
    DataError.File.Unavailable,
    DataError.File.Damaged,
    DataError.File.Protected,
    DataError.File.Empty,
    DataError.File.TooLarge,
    DataError.File.Unsupported,
)

internal fun DataError.toAnswer(): Int = -1 - ERRORS.indexOf(this).coerceAtLeast(0)

internal fun errorOf(answer: Int): DataError.File = ERRORS.getOrElse(-1 - answer) { DataError.File.Damaged }
