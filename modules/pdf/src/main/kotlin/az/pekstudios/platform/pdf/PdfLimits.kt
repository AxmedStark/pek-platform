package az.pekstudios.platform.pdf

/** What a PDF may ask of the phone. Files come from anywhere, and real ones stay far below these numbers. */
internal data class PdfLimits(
    val pages: Int = 5_000,
    /** One page as it is drawn. Android refuses to draw more than 100 MB. */
    val pictureBytes: Long = 64L * 1024 * 1024,
)
