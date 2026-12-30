package az.pekstudios.platform.files

import az.pekstudios.platform.common.DataError
import java.io.EOFException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.CharacterCodingException

/**
 * Reads the list of files at the end of a zip. Android's own ZipFile does the same, but
 * only for a file with a path, and a file from the folder picker has none.
 *
 * Nothing in the list is trusted: positions and sizes are checked before they are used.
 */
internal fun FileChannel.readZipList(): List<ZipItem> {
    val end = findEnd()
    val count = end.unsignedShort(10)
    val listSize = end.unsignedInt(12)
    val listPosition = end.unsignedInt(16)
    // The highest numbers mean that the real ones don't fit: more than 65,534 files or 4 GB.
    if (count == 0xFFFF || listPosition == 0xFFFFFFFFL || listSize > MAX_LIST_BYTES) {
        throw FileProblem(DataError.File.TooLarge)
    }

    val list = readFully(listPosition, listSize.toInt())
    return List(count) { list.nextItem() }
}

/** Where the content of [item] starts. The header in front of it repeats the name, so its size is not fixed. */
internal fun FileChannel.contentPosition(item: ZipItem): Long {
    val header = readFully(item.headerPosition, HEADER_BYTES)
    if (header.getInt(0) != HEADER_SIGNATURE) throw FileProblem(DataError.File.Damaged)
    return item.headerPosition + HEADER_BYTES + header.unsignedShort(26) + header.unsignedShort(28)
}

/** Reads from a fixed position and leaves the channel as it is, so several threads can read at once. */
fun FileChannel.readFully(position: Long, size: Int): ByteBuffer {
    // Before the memory is taken: a broken file can ask for much more than it has.
    if (position + size > size()) throw EOFException()

    val buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
    while (buffer.hasRemaining()) {
        if (read(buffer, position + buffer.position()) < 0) throw EOFException()
    }
    buffer.flip()
    return buffer
}

/** The last part of a zip says where the list is. Only a comment of at most 65,535 bytes may follow it. */
private fun FileChannel.findEnd(): ByteBuffer {
    val tailSize = minOf(size(), END_BYTES + MAX_COMMENT_BYTES).toInt()
    val tail = readFully(size() - tailSize, tailSize)
    val start = (tailSize - END_BYTES.toInt() downTo 0).firstOrNull { tail.getInt(it) == END_SIGNATURE }
        ?: throw FileProblem(errorWithoutEnd())
    tail.position(start)
    return tail.slice().order(ByteOrder.LITTLE_ENDIAN)
}

private fun FileChannel.errorWithoutEnd(): DataError.File = when {
    size() == 0L -> DataError.File.Empty

    // It starts as a zip, so the rest of it is missing.
    size() >= Int.SIZE_BYTES && readFully(0, Int.SIZE_BYTES).getInt(0) == HEADER_SIGNATURE -> DataError.File.Damaged

    else -> DataError.File.Unsupported
}

private fun ByteBuffer.nextItem(): ZipItem {
    if (remaining() < ITEM_BYTES || getInt(position()) != ITEM_SIGNATURE) throw FileProblem(DataError.File.Damaged)
    val item = slice().order(ByteOrder.LITTLE_ENDIAN)
    val nameSize = item.unsignedShort(28)
    val itemSize = ITEM_BYTES + nameSize + item.unsignedShort(30) + item.unsignedShort(32)
    if (itemSize > remaining()) throw FileProblem(DataError.File.Damaged)

    val name = ByteArray(nameSize)
    item.position(ITEM_BYTES)
    item.get(name)
    position(position() + itemSize)

    return ZipItem(
        name = name.toName(),
        isLocked = item.unsignedShort(8) and 1 != 0,
        method = item.unsignedShort(10),
        packedSize = item.unsignedInt(20),
        size = item.unsignedInt(24),
        headerPosition = item.unsignedInt(42),
    )
}

/**
 * Many programs write UTF-8 and don't say so. A name that is something else, from an old
 * program, is read in an alphabet that never fails and keeps the order.
 */
private fun ByteArray.toName(): String = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(this)).toString()
} catch (_: CharacterCodingException) {
    String(this, Charsets.ISO_8859_1)
}

private fun ByteBuffer.unsignedShort(at: Int): Int = getShort(at).toInt() and 0xFFFF

private fun ByteBuffer.unsignedInt(at: Int): Long = getInt(at).toLong() and 0xFFFFFFFFL

private const val HEADER_SIGNATURE = 0x04034B50
private const val ITEM_SIGNATURE = 0x02014B50
private const val END_SIGNATURE = 0x06054B50

private const val HEADER_BYTES = 30
private const val ITEM_BYTES = 46
private const val END_BYTES = 22L
private const val MAX_COMMENT_BYTES = 0xFFFFL

/** Enough for 65,535 files with long names. */
private const val MAX_LIST_BYTES = 8L * 1024 * 1024
