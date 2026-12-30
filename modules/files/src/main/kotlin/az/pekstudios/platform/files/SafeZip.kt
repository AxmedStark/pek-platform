package az.pekstudios.platform.files

import az.pekstudios.platform.common.DataError
import java.io.Closeable
import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/**
 * A zip that anybody could have made. Nothing is unpacked to the storage, and a file inside
 * never takes more memory than the caller allows.
 *
 * Several files can be read at the same time. Everything here throws [java.io.IOException],
 * so call it inside [readingFile].
 */
class SafeZip private constructor(private val channel: FileChannel, val items: List<ZipItem>) : Closeable {

    fun read(item: ZipItem, maxBytes: Long): ByteArray {
        val problem = when {
            item.isLocked -> DataError.File.Protected
            item.size > minOf(maxBytes, Int.MAX_VALUE.toLong()) -> DataError.File.TooLarge
            else -> null
        }
        if (problem != null) throw FileProblem(problem)

        return when (item.method) {
            STORED -> readStored(item)
            DEFLATED -> readDeflated(item)
            else -> throw FileProblem(DataError.File.Unsupported)
        }
    }

    override fun close() = channel.close()

    private fun readStored(item: ZipItem): ByteArray {
        if (item.packedSize != item.size) throw FileProblem(DataError.File.Damaged)
        return channel.readFully(channel.contentPosition(item), item.size.toInt()).array()
    }

    private fun readDeflated(item: ZipItem): ByteArray {
        val packed = ChannelSlice(channel, channel.contentPosition(item), item.packedSize)
        val inflater = Inflater(true)
        try {
            val unpacked = DataInputStream(InflaterInputStream(packed, inflater, BUFFER_BYTES))
            val bytes = ByteArray(item.size.toInt())
            unpacked.readFully(bytes)
            // More than the zip promised. It may go on for gigabytes.
            if (unpacked.read() != -1) throw FileProblem(DataError.File.Damaged)
            return bytes
        } finally {
            inflater.end()
        }
    }

    companion object {
        private const val STORED = 0
        private const val DEFLATED = 8
        private const val BUFFER_BYTES = 64 * 1024

        /** The zip closes [channel]. When opening fails, the caller still has to. */
        fun open(channel: FileChannel): SafeZip = SafeZip(channel, channel.readZipList())
    }
}

/** The bytes of one file, read from the zip without moving the position that other threads use. */
private class ChannelSlice(private val channel: FileChannel, private var position: Long, size: Long) : InputStream() {

    private val end = position + size

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        val wanted = minOf(length.toLong(), end - position).toInt()
        val count = if (wanted > 0) channel.read(ByteBuffer.wrap(target, offset, wanted), position) else -1
        if (count > 0) position += count
        return count
    }
}
