package az.pekstudios.platform.otherapps

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** Stands for the file app of the phone, with one file. */
internal class TestFileApp : ContentProvider() {

    var content: ByteArray? = ByteArray(0)
    var name: String? = null
    var crash: RuntimeException? = null

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        crash?.let { throw it }
        val bytes = content ?: throw FileNotFoundException()
        val file = File.createTempFile("other", null).apply {
            deleteOnExit()
            writeBytes(bytes)
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? {
        crash?.let { throw it }
        val answer = name ?: return null
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(answer)) }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
}
