package az.pekstudios.platform.otherapps

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.robolectric.Robolectric

/** Stands for the file app of the phone, which lists the folders that the user chose. */
internal class TestFolderApp : ContentProvider() {

    private class Entry(val id: String, val name: String?, val type: String)

    private val folders = mutableMapOf<String, MutableList<Entry>>()

    /** These folders crash when they are opened. */
    val broken = mutableSetOf<String>()

    fun addFile(folder: String, name: String?, id: String = "$folder/$name") {
        folders.getOrPut(folder) { mutableListOf() } += Entry(id, name, "application/octet-stream")
    }

    fun addFolder(folder: String, name: String, id: String = "$folder/$name") {
        folders.getOrPut(folder) { mutableListOf() } += Entry(id, name, Document.MIME_TYPE_DIR)
        folders.putIfAbsent(id, mutableListOf())
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? {
        val folder = DocumentsContract.getDocumentId(uri)
        check(folder !in broken) { "broken" }
        val entries = folders[folder] ?: return null
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        return MatrixCursor(columns).apply { entries.forEach { addRow(arrayOf(it.id, it.name, it.type)) } }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0

    companion object {
        private const val AUTHORITY = "az.pekstudios.test.folders"

        fun start(): TestFolderApp = Robolectric.buildContentProvider(TestFolderApp::class.java).create(AUTHORITY).get()

        /** What Android's folder picker answers. */
        fun addressOf(folder: String): Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, folder)
    }
}
