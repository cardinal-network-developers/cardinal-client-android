package network.cardinal.client

import network.cardinal.client.wire.Args
import network.cardinal.client.wire.Asks
import network.cardinal.client.wire.Records
import network.cardinal.client.wire.Typed
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException

/**
 * The Cardinal folder for every app on the phone: the system's Files app and
 * any app's file picker show it, open what is in it, and save to it. A
 * document's id is its path in the one folder (`profiles.md`), with `/` for
 * the top. Everything goes through the service, as the window does.
 */
class CardinalDocuments : DocumentsProvider() {
    private lateinit var service: ServiceLink
    private val closing by lazy { Handler(HandlerThread("documents").apply { start() }.looper) }

    override fun onCreate(): Boolean {
        service = ServiceLink(CardinalService.socketPath(context!!))
        return true
    }

    private fun <R : Typed> ask(args: Args<R>): R = try {
        service.askNow(args)
    } catch (e: Exception) {
        throw FileNotFoundException(e.message ?: "Cardinal Contact is not running")
    }

    /** A folder's listing, typed: one of the service's no is no such document. */
    private fun listing(at: String): Records.Replies.Files = try {
        service.askNow(Asks.Files(path = at))
    } catch (e: Exception) {
        throw FileNotFoundException(e.message ?: "Cardinal Contact is not running")
    }

    private fun path(id: String) = id.trimStart('/')

    private fun id(path: String) = "/$path"

    // The root is named as the folder is on a computer, `~/Cardinal Dev`
    // (the author, 2026-12-18), not by the app.
    override fun queryRoots(projection: Array<out String>?): Cursor {
        val c = MatrixCursor(projection ?: ROOT_COLUMNS)
        c.newRow()
            .add(Root.COLUMN_ROOT_ID, "cardinal")
            .add(Root.COLUMN_DOCUMENT_ID, "/")
            .add(Root.COLUMN_TITLE, FOLDER)
            .add(Root.COLUMN_SUMMARY, "Your files, and those you share")
            .add(Root.COLUMN_ICON, R.drawable.cardinal)
            .add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE or Root.FLAG_SUPPORTS_IS_CHILD)
        return c
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val c = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
        val at = path(documentId)
        if (at.isEmpty()) {
            c.newRow()
                .add(Document.COLUMN_DOCUMENT_ID, "/")
                .add(Document.COLUMN_DISPLAY_NAME, FOLDER)
                .add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
                .add(Document.COLUMN_FLAGS, Document.FLAG_DIR_SUPPORTS_CREATE)
            return c
        }
        val parent = at.substringBeforeLast('/', "")
        val listing = listing(parent)
        val entry = listing.files.firstOrNull { it.name == at.substringAfterLast('/') }
            ?: throw FileNotFoundException(at)
        row(c, parent, entry, listing.place)
        return c
    }

    override fun queryChildDocuments(parentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
        val c = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
        val at = path(parentId)
        val listing = listing(at)
        for (e in listing.files) row(c, at, e, listing.place)
        c.setNotificationUri(context!!.contentResolver, DocumentsContract.buildChildDocumentsUri(authority(context!!), parentId))
        return c
    }

    private fun row(c: MatrixCursor, folder: String, e: Records.File, place: Records.Place) {
        val name = e.name
        val isFolder = e.folder
        val ofPeople = e.category == true
        val someones = e.who != null
        // A folder of people holds nothing else, and people are renamed in
        // the app, where it says who they are.
        val inPeople = place.kind == "category"
        var flags = 0
        if (isFolder && !ofPeople) flags = flags or Document.FLAG_DIR_SUPPORTS_CREATE
        if (!ofPeople && !someones && !inPeople) {
            flags = flags or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
            if (!isFolder) flags = flags or Document.FLAG_SUPPORTS_WRITE
        }
        c.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, id(joined(folder, name)))
            .add(Document.COLUMN_DISPLAY_NAME, name)
            .add(Document.COLUMN_MIME_TYPE, if (isFolder) Document.MIME_TYPE_DIR else typeOf(name))
            .add(Document.COLUMN_SIZE, e.size)
            .add(Document.COLUMN_LAST_MODIFIED, e.time)
            .add(Document.COLUMN_FLAGS, flags)
    }

    private fun typeOf(name: String) =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
        val parent = path(parentDocumentId)
        val child = path(documentId)
        return parent.isEmpty() || child.startsWith("$parent/")
    }

    /**
     * A copy fetched for the app that opens it. Written, it is saved back as
     * a new version when the app closes it, and stays here if that fails.
     */
    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        val at = path(documentId)
        val dir = File(File(context!!.cacheDir, Copies.DOCUMENTS), System.nanoTime().toString()).apply { mkdirs() }
        val copy = File(dir, at.substringAfterLast('/'))
        val writing = mode.contains('w')
        val truncating = mode.contains('t') || (writing && !mode.contains('r'))
        if (!truncating) {
            ask(Asks.Save(path = at, to = copy.path))
        } else {
            copy.createNewFile()
        }
        val access = ParcelFileDescriptor.parseMode(mode)
        // The app reads on from what it has open: the name can go at once.
        if (!writing) return ParcelFileDescriptor.open(copy, access).also { dir.deleteRecursively() }
        val copies = Copies.of(context!!)
        copies.wrote(copy)
        Copies.open += copy.path
        return ParcelFileDescriptor.open(copy, access, closing) { failed ->
            try {
                if (failed != null) throw failed
                ask(Asks.Write(from = copy.path, path = at))
                dir.deleteRecursively()
            } catch (e: java.io.IOException) {
                if (copies.changed(copy)) {
                    android.util.Log.w("Cardinal", "a changed document was not saved back, and is left in ${dir.path}: ${e.message}")
                } else {
                    dir.deleteRecursively()
                }
            } finally {
                Copies.open -= copy.path
            }
            changed(at.substringBeforeLast('/', ""))
        }
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val folder = path(parentDocumentId)
        val taken = listing(folder).files.map { it.name }.toSet()
        val name = free(displayName.replace('/', '-'), taken)
        if (mimeType == Document.MIME_TYPE_DIR) {
            ask(Asks.Mkdir(path = joined(folder, name)))
        } else {
            val empty = File(File(context!!.cacheDir, "documents"), System.nanoTime().toString()).apply { mkdirs() }
            val blank = File(empty, name).apply { createNewFile() }
            try {
                ask(Asks.Write(from = blank.path, path = joined(folder, name)))
            } finally {
                empty.deleteRecursively()
            }
        }
        changed(folder)
        return id(joined(folder, name))
    }

    /** A name not taken in a folder: `name`, or `name (2)` and on. */
    private fun free(name: String, taken: Set<String>): String {
        if (name !in taken) return name
        val dot = name.lastIndexOf('.').takeIf { it > 0 }
        val (stem, ext) = if (dot != null) name.substring(0, dot) to name.substring(dot) else name to ""
        var n = 2
        while ("$stem ($n)$ext" in taken) n += 1
        return "$stem ($n)$ext"
    }

    override fun deleteDocument(documentId: String) {
        val at = path(documentId)
        ask(Asks.Remove(path = at))
        changed(at.substringBeforeLast('/', ""))
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val at = path(documentId)
        val folder = at.substringBeforeLast('/', "")
        val to = joined(folder, displayName.replace('/', '-'))
        ask(Asks.Move(from = at, to = to))
        changed(folder)
        return id(to)
    }

    private fun changed(folder: String) {
        context?.let { it.contentResolver.notifyChange(DocumentsContract.buildChildDocumentsUri(authority(it), id(folder)), null) }
    }

    companion object {
        /** The provider's authority: the app id's own (the manifest's `${'$'}{applicationId}.documents`). */
        fun authority(context: Context) = context.packageName + ".documents"

        /** The FileProvider's authority, for files handed to other apps to open. */
        fun filesAuthority(context: Context) = context.packageName + ".files"

        private val ROOT_COLUMNS = arrayOf(
            Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_SUMMARY,
            Root.COLUMN_ICON, Root.COLUMN_FLAGS,
        )
        private val DOCUMENT_COLUMNS = arrayOf(
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS,
        )
    }
}
