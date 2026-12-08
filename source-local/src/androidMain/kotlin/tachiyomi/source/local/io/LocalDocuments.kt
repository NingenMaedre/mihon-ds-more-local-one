// Added for the personal Mihon DS fork: access folders through Android's document provider.
package tachiyomi.source.local.io

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.hippo.unifile.UniFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

object LocalDocuments {

    fun rootDocument(tree: Uri): Uri {
        require(tree.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(tree))
        return DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    }

    fun requireReadGrant(context: Context, document: Uri) {
        require(document.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(document))
        val tree = DocumentsContract.buildTreeDocumentUri(
            requireNotNull(document.authority),
            DocumentsContract.getTreeDocumentId(document),
        )
        if (context.contentResolver.persistedUriPermissions.none { it.uri == tree && it.isReadPermission }) {
            throw SecurityException("Folder has no saved read permission")
        }
    }

    suspend fun listChildren(context: Context, document: Uri): List<Entry> {
        requireReadGrant(context, document)
        val folder = UniFile.fromUri(context, document)
        if (folder == null || !folder.isDirectory || !folder.canRead()) throw IOException("Folder unavailable")
        val parentId = DocumentsContract.getDocumentId(document)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(document, parentId)
        val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        val coroutine = currentCoroutineContext()
        val cursor = context.contentResolver.query(children, projection, null, null, null)
            ?: throw IOException("Folder listing unavailable")
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    coroutine.ensureActive()
                    val id = it.getString(0) ?: continue
                    val name = it.getString(1) ?: continue
                    val mime = it.getString(2).orEmpty()
                    if (id != parentId && !name.startsWith('.')) {
                        add(Entry(DocumentsContract.buildDocumentUriUsingTree(document, id), name, mime))
                    }
                }
            }
        }
    }

    data class Entry(val uri: Uri, val name: String, val mimeType: String) {
        val isDirectory get() = mimeType == Document.MIME_TYPE_DIR
    }
}
