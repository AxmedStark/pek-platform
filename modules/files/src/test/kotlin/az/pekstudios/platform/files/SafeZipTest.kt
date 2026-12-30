package az.pekstudios.platform.files

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.testing.FLAGS
import az.pekstudios.platform.testing.HEADER_POSITION
import az.pekstudios.platform.testing.METHOD
import az.pekstudios.platform.testing.UNPACKED_SIZE
import az.pekstudios.platform.testing.withListEntry
import az.pekstudios.platform.testing.zipOf
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class SafeZipTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `files are listed as the zip has them, and can be read`() {
        listOf(false, true).forEach { stored ->
            val zip = open(zipOf("b.txt" to bytes("two"), "a.txt" to bytes("one"), stored = stored))

            assertThat(zip.items.map { it.name }).containsExactly("b.txt", "a.txt").inOrder()
            assertThat(zip.items.map { it.size }).containsExactly(3L, 3L)
            assertThat(zip.items.map { zip.text(it) }).containsExactly("two", "one").inOrder()
        }
    }

    @Test
    fun `files can be read at the same time`() {
        val files = List(20) { number -> "$number" to ByteArray(200_000) { (it * (number + 1)).toByte() } }
        val zip = open(zipOf(*files.toTypedArray()))

        val threads = Executors.newFixedThreadPool(8)
        val read = threads.invokeAll(zip.items.map { Callable { zip.read(it, MAX) } }).map { it.get() }
        threads.shutdown()

        assertThat(read.zip(files).all { (bytes, file) -> bytes.contentEquals(file.second) }).isTrue()
    }

    @Test
    fun `a name in any alphabet is read, and one from an old program does not fail`() {
        val zip = zipOf("Şəkil/Глава.xhtml" to bytes("one"))
        assertThat(open(zip).items.single().name).isEqualTo("Şəkil/Глава.xhtml")

        val old = zipOf("ab" to bytes("one")).withListEntry { put(it + NAME, 0xE9.toByte()) }
        assertThat(open(old).items.single().name).isEqualTo("éb")
    }

    @Test
    fun `an empty zip has no files`() {
        assertThat(open(zipOf()).items).isEmpty()
    }

    @Test
    fun `a zip with a comment at its end opens`() {
        val zip = zipOf("a" to bytes("one"))
        val comment = bytes("Made by nobody")
        zip[zip.size - 2] = comment.size.toByte()

        assertThat(open(zip + comment).items).hasSize(1)
    }

    @Test
    fun `a file that is no zip says why`() {
        val whole = zipOf("a" to bytes("one"), "b" to bytes("two"))

        assertThat(errorOf(ByteArray(0))).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(bytes("Just a text"))).isEqualTo(DataError.File.Unsupported)
        assertThat(errorOf(whole.copyOf(whole.size / 2))).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun `a list of files with wrong numbers is damaged`() {
        val zip = zipOf("a" to bytes("one"))
        val listPosition = zip.size - END_SIZE + LIST_POSITION

        val outside = zip.copyOf().also { it[listPosition + 2] = 0x7F }
        val elsewhere = zip.copyOf().also { it[listPosition] = 0 }

        assertThat(errorOf(outside)).isEqualTo(DataError.File.Damaged)
        assertThat(errorOf(elsewhere)).isEqualTo(DataError.File.Damaged)
    }

    /** Zips over 4 GB write these highest numbers and put the real ones somewhere else. */
    @Test
    fun `a zip over 4 GB is too large`() {
        val zip = zipOf("a" to bytes("one"))
        val end = zip.size - END_SIZE
        val hugeCount = zip.copyOf().also { it.fill(-1, end + 8, end + 12) }
        val hugePosition = zip.copyOf().also { it.fill(-1, end + LIST_POSITION, end + LIST_POSITION + 4) }

        assertThat(errorOf(hugeCount)).isEqualTo(DataError.File.TooLarge)
        assertThat(errorOf(hugePosition)).isEqualTo(DataError.File.TooLarge)
    }

    @Test
    fun `a file over the limit is too large, the others are fine`() {
        val zip = open(zipOf("a" to ByteArray(1_001), "b" to bytes("two")))

        assertThat(readingFile { zip.read(zip.items[0], 1_000) }).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
        assertThat(zip.text(zip.items[1])).isEqualTo("two")
        assertThat(zip.read(zip.items[0], 1_001)).hasLength(1_001)
    }

    @Test
    fun `a file larger than any array is too large, also without a limit`() {
        val zip = zipOf("a" to bytes("one")).withListEntry { putInt(it + UNPACKED_SIZE, -1) }

        assertThat(firstOf(zip, Long.MAX_VALUE)).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
    }

    /** A zip can say 10 bytes and unpack to gigabytes. Reading has to stop at the size it promised. */
    @Test
    fun `a file of another size than the zip says is damaged`() {
        val larger = zipOf("a" to ByteArray(100_000)).withListEntry { putInt(it + UNPACKED_SIZE, 10) }
        val smaller = zipOf("a" to bytes("one")).withListEntry { putInt(it + UNPACKED_SIZE, 1_000) }
        val stored = zipOf("a" to bytes("one"), stored = true).withListEntry { putInt(it + UNPACKED_SIZE, 2) }

        listOf(larger, smaller, stored).forEach {
            assertThat(firstOf(it)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
        }
    }

    @Test
    fun `a file with a password is protected`() {
        val zip = zipOf("a" to bytes("one")).withListEntry { putShort(it + FLAGS, 1) }

        assertThat(firstOf(zip)).isEqualTo(PekResult.Failure(DataError.File.Protected))
    }

    @Test
    fun `a file with a rare compression is not supported`() {
        val zip = zipOf("a" to bytes("one")).withListEntry { putShort(it + METHOD, 14) }

        assertThat(firstOf(zip)).isEqualTo(PekResult.Failure(DataError.File.Unsupported))
    }

    @Test
    fun `a broken file does not affect the others`() {
        val zip = zipOf("a" to bytes("one"), "b" to bytes("two"))
        val noise = zip.copyOf().also { it.fill(-1, fromIndex = FIRST_FILE, toIndex = FIRST_FILE + 3) }
        val lost = zip.withListEntry { putInt(it + HEADER_POSITION, zip.size - 3) }
        val elsewhere = zip.withListEntry { putInt(it + HEADER_POSITION, 1) }

        listOf(noise, lost, elsewhere).forEach { bytes ->
            assertThat(firstOf(bytes)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
            open(bytes).let { assertThat(it.text(it.items[1])).isEqualTo("two") }
        }
    }

    @Test
    fun `a zip that is closed is unavailable`() {
        val zip = open(zipOf("a" to bytes("one")))
        zip.close()

        assertThat(readingFile { zip.read(zip.items[0], MAX) }).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a file that does not fit into the memory is too large`() {
        assertThat(readingFile { throw OutOfMemoryError() }).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
    }

    private fun bytes(text: String) = text.toByteArray()

    private fun SafeZip.text(item: ZipItem) = read(item, MAX).decodeToString()

    private fun open(bytes: ByteArray): SafeZip = result(bytes).let { checkNotNull(it.getOrNull()) { "$it" } }

    private fun errorOf(bytes: ByteArray): DataError? = (result(bytes) as? PekResult.Failure)?.error

    private fun firstOf(bytes: ByteArray, maxBytes: Long = MAX): PekResult<ByteArray> =
        open(bytes).let { zip -> readingFile { zip.read(zip.items[0], maxBytes) } }

    private fun result(bytes: ByteArray): PekResult<SafeZip> {
        val file = folder.newFile().apply { writeBytes(bytes) }
        return readingFile { SafeZip.open(FileChannel.open(file.toPath(), StandardOpenOption.READ)) }
    }

    private companion object {
        const val MAX = 1_000_000L

        /** Size of the last part of a zip, and where it says at which position the list of files starts. */
        const val END_SIZE = 22
        const val LIST_POSITION = 16

        /** Where the name starts in the list. */
        const val NAME = 46

        /** Behind the header (30 bytes) and the name "a" of the first file. */
        const val FIRST_FILE = 31
    }
}
