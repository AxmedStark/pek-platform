package az.pekstudios.platform.otherapps

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult

private const val MAX_FILES = 5_000
private const val MAX_FOLDERS = 1_000

/** A file in the folder of the user. [address] opens it. Never use the [name] as a path. */
data class FolderFile(val address: Uri, val name: String)

/**
 * The one folder that the user picked. Android remembers it together with the permission
 * to read it, so the two can never disagree. Its functions block, so call them off the main thread.
 */
class ChosenFolder(context: Context) {

    private class Entry(val id: String, val name: String, val isFolder: Boolean)

    private val resolver = context.contentResolver

    /** Takes the place of the folder before. [folder] comes from Android's folder picker. */
    fun choose(folder: Uri): PekResult<Unit> {
        askOtherApp { resolver.takePersistableUriPermission(folder, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            ?: return PekResult.Failure(DataError.File.Unavailable)
        forget(chosenFolders() - folder)
        return PekResult.Success(Unit)
    }

    /** The files stay, only the permission to read them ends. */
    fun remove() = forget(chosenFolders())

    /**
     * The files whose name [isWanted], also in the folders inside it, in no order.
     * Null when no folder is chosen. Files after the first 5,000 are left out.
     */
    fun files(isWanted: (name: String) -> Boolean): PekResult<List<FolderFile>?> {
        val folder = chosenFolders().firstOrNull() ?: return PekResult.Success(null)
        val files = filesIn(folder, isWanted)?.map { file ->
            FolderFile(DocumentsContract.buildDocumentUriUsingTree(folder, file.id), file.name)
        }
        return if (files != null) PekResult.Success(files) else PekResult.Failure(DataError.File.Unavailable)
    }

    private fun forget(folders: List<Uri>) = folders.forEach { folder ->
        askOtherApp { resolver.releasePersistableUriPermission(folder, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun chosenFolders(): List<Uri> = resolver.persistedUriPermissions
        .filter { it.isReadPermission && DocumentsContract.isTreeUri(it.uri) }
        .map { it.uri }

    /** One folder after the other. Null when the chosen one can't be read; a broken one inside it is skipped. */
    private fun filesIn(folder: Uri, isWanted: (String) -> Boolean): List<Entry>? {
        val root = DocumentsContract.getTreeDocumentId(folder)
        // By their ids, because a file can be in two folders.
        val files = linkedMapOf<String, Entry>()
        // A set, because a folder can contain itself.
        val folders = linkedSetOf(root)
        var next: String? = root
        var done = 0
        while (next != null && files.size < MAX_FILES) {
            val entries = entriesOf(folder, next)
            if (entries == null && next == root) return null
            entries.orEmpty().forEach { entry ->
                if (!entry.isFolder && isWanted(entry.name)) files[entry.id] = entry
                if (entry.isFolder && folders.size < MAX_FOLDERS) folders += entry.id
            }
            done++
            next = folders.elementAtOrNull(done)
        }
        return files.values.take(MAX_FILES)
    }

    private fun entriesOf(folder: Uri, id: String): List<Entry>? = askOtherApp {
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(folder, id), columns, null, null, null)
            ?.use { rows -> generateSequence { if (rows.moveToNext()) rows else null }.mapNotNull(::entryOf).toList() }
    }

    private fun entryOf(row: Cursor): Entry? {
        val id = row.getString(0)
        val name = row.getString(1)
        val isFolder = row.getString(2) == Document.MIME_TYPE_DIR
        return if (id != null && name != null) Entry(id, name, isFolder) else null
    }
}
