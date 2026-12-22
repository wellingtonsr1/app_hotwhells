package br.com.diecastcollector.feature.transfer

import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import org.robolectric.Shadows

/**
 * Provedor SAF de teste do backup automático (A-07).
 *
 * Guarda os documentos numa pasta temporária e atende as chamadas que o worker usa:
 * criar documento, apagar documento, listar filhos e abrir o fluxo de escrita. Os métodos
 * `call` sobrescritos evitam a checagem de permissão por pacote chamador, que não existe
 * no ambiente Robolectric.
 */
class FakeDocumentsProvider : DocumentsProvider() {

    private data class Doc(
        val id: String,
        val name: String,
        val file: File,
        val parentId: String?,
    )

    companion object {
        const val AUTHORITY = "br.com.diecastcollector.test.documents"
        const val ROOT_ID = "primary:Backups"
        private const val MIME_ZIP = "application/zip"
        private const val MIME_DIR = DocumentsContract.Document.MIME_TYPE_DIR

        private lateinit var rootDir: File
        private val docs = linkedMapOf<String, Doc>()
        private var nextId = 1

        fun install(root: File) {
            rootDir = root
            docs.clear()
            nextId = 1
            docs[ROOT_ID] = Doc(ROOT_ID, root.name, root, null)
        }

        fun treeUri(): Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, ROOT_ID)

        fun addFile(name: String, content: String = ""): String {
            val id = "doc-${nextId++}"
            val file = File(rootDir, "$id-$name").apply {
                parentFile?.mkdirs()
                writeText(content)
            }
            docs[id] = Doc(id, name, file, ROOT_ID)
            return id
        }

        fun names(): List<String> = docs.values
            .filter { it.id != ROOT_ID }
            .map { it.name }

        fun fileOf(name: String): File? = docs.values
            .firstOrNull { it.name == name }
            ?.file
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        return when (method) {
            "android:createDocument" -> {
                val parentUri = extras?.getParcelable<Uri>("uri")
                val parentId = parentUri?.let { DocumentsContract.getDocumentId(it) } ?: ROOT_ID
                val mimeType = extras?.getString("mime_type")
                val displayName = extras?.getString("_display_name") ?: "sem-nome"
                val id = createDocument(parentId, mimeType, displayName)
                Bundle().apply {
                    putParcelable(
                        "uri",
                        DocumentsContract.buildDocumentUriUsingTree(treeUri(), id),
                    )
                }
            }
            "android:deleteDocument" -> {
                val uri = extras?.getParcelable<Uri>("uri")
                val id = uri?.let { DocumentsContract.getDocumentId(it) }
                if (id != null) deleteDocument(id)
                Bundle()
            }
            else -> super.call(method, arg, extras)
        }
    }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_TITLE,
        )
        return MatrixCursor(columns.toList().toTypedArray())
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val doc = docs[documentId] ?: throw FileNotFoundException(documentId)
        return cursorFor(listOf(doc), projection)
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val children = docs.values.filter { it.parentId == parentDocumentId }
        return cursorFor(children, projection)
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String?,
        displayName: String,
    ): String {
        val id = "doc-${nextId++}"
        val file = File(rootDir, "$id-$displayName").apply { createNewFile() }
        docs[id] = Doc(id, displayName, file, parentDocumentId)
        // O ShadowContentResolver abre o fluxo por um registro próprio; aponta para o arquivo
        // real criado aqui, para o teste conferir o conteúdo gravado pelo worker.
        context?.let { providerContext ->
            Shadows.shadowOf(providerContext.contentResolver).registerOutputStreamSupplier(
                DocumentsContract.buildDocumentUriUsingTree(treeUri(), id),
            ) { FileOutputStream(file) }
        }
        return id
    }

    override fun deleteDocument(documentId: String) {
        val doc = docs.remove(documentId) ?: return
        if (doc.id != ROOT_ID) doc.file.delete()
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val doc = docs[documentId] ?: throw FileNotFoundException(documentId)
        return ParcelFileDescriptor.open(doc.file, ParcelFileDescriptor.parseMode(mode))
    }

    private fun cursorFor(docs: List<Doc>, projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val cursor = MatrixCursor(columns.toList().toTypedArray())
        docs.forEach { doc ->
            cursor.addRow(
                columns.map { column ->
                    when (column) {
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID -> doc.id
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME -> doc.name
                        DocumentsContract.Document.COLUMN_MIME_TYPE ->
                            if (doc.parentId == null) MIME_DIR else MIME_ZIP
                        DocumentsContract.Document.COLUMN_SIZE -> doc.file.length()
                        else -> null
                    }
                },
            )
        }
        return cursor
    }
}
