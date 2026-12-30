package az.pekstudios.platform.testing

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Zips are made here, so that no real file has to be in a repo. */
fun zipOf(vararg files: Pair<String, ByteArray>, stored: Boolean = false): ByteArray {
    val bytes = ByteArrayOutputStream()
    ZipOutputStream(bytes).use { zip ->
        files.forEach { (name, content) ->
            zip.putNextEntry(if (stored) storedEntry(name, content) else ZipEntry(name))
            zip.write(content)
            zip.closeEntry()
        }
    }
    return bytes.toByteArray()
}

private fun storedEntry(name: String, content: ByteArray) = ZipEntry(name).apply {
    method = ZipEntry.STORED
    size = content.size.toLong()
    crc = CRC32().apply { update(content) }.value
}

/** Changes the entry number [index] in the list of files at the end of the zip. */
fun ByteArray.withListEntry(index: Int = 0, change: ByteBuffer.(start: Int) -> Unit): ByteArray {
    val copy = copyOf()
    val starts = (0..copy.size - SIGNATURE.size).filter { at ->
        SIGNATURE.indices.all { copy[at + it] == SIGNATURE[it] }
    }
    ByteBuffer.wrap(copy).order(ByteOrder.LITTLE_ENDIAN).change(starts[index])
    return copy
}

private val SIGNATURE = byteArrayOf(0x50, 0x4B, 0x01, 0x02)

const val FLAGS = 8
const val METHOD = 10
const val UNPACKED_SIZE = 24
const val HEADER_POSITION = 42
