package az.pekstudios.platform.files

/** One file inside a zip, as the list at the end of the zip describes it. Nothing of it is certain. */
data class ZipItem(
    val name: String,
    val isLocked: Boolean,
    /** Unpacked. */
    val size: Long,
    internal val method: Int,
    internal val packedSize: Long,
    internal val headerPosition: Long,
)
