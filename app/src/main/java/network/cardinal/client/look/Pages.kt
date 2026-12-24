package network.cardinal.client.look

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

/** Pages somebody hands over, each made a picture of its own: upright, and with nothing in it that a camera wrote. */
class Pages(private val context: Context) {
    /** Why some are not there. */
    class Not(why: String) : Exception(why)

    /** Makes each page a file and hands it on; answers the PDF they are all of, if it is one. */
    fun of(all: List<Uri>, most: Int, page: (File) -> Unit): File? {
        var many = 0
        fun add(b: Bitmap) {
            if (++many > most) throw Not("That is more than can be brought in at once. The first pages are there, and the rest is not.")
            page(kept(b))
        }
        var pdf: File? = null
        for (uri in all) {
            val file = File.createTempFile("given", null, context.cacheDir)
            try {
                val from = context.contentResolver.openInputStream(uri) ?: throw Not("It cannot be opened.")
                from.use { i -> file.outputStream().use { i.copyTo(it) } }
                val head = ByteArray(1024)
                val n = file.inputStream().use { it.read(head) }
                if (n > 0 && "%PDF" in String(head, 0, n, Charsets.ISO_8859_1)) {
                    pdf(file, ::add)
                    if (all.size == 1) pdf = file
                } else add(photo(file))
            } finally {
                if (pdf != file) file.delete()
            }
        }
        return pdf
    }

    private fun pdf(file: File, add: (Bitmap) -> Unit) {
        val open = try {
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        } catch (_: SecurityException) {
            throw Not("This PDF is locked with a password. Save it without one first.")
        } catch (_: Exception) {
            throw Not("This PDF cannot be opened. It may be damaged.")
        }
        open.use { all ->
            for (i in 0 until all.pageCount) all.openPage(i).use { p ->
                val part = LONG / maxOf(p.width, p.height).toFloat()
                val b = Bitmap.createBitmap((p.width * part).toInt().coerceAtLeast(1), (p.height * part).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                // paper, where the PDF has none of its own
                b.eraseColor(android.graphics.Color.WHITE)
                p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                add(b)
            }
        }
    }

    /** A photo, turned as its camera said, with its longer side no longer than this. */
    fun photo(file: File, long: Float = LONG): Bitmap = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, info, _ ->
            val part = long / maxOf(info.size.width, info.size.height).toFloat()
            if (part < 1) d.setTargetSize((info.size.width * part).toInt().coerceAtLeast(1), (info.size.height * part).toInt().coerceAtLeast(1))
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (_: Exception) {
        throw Not("One of them is neither a PDF nor a picture this phone can open.")
    }

    /** Made anew: what is kept is what is seen, and nothing beside it. */
    private fun kept(b: Bitmap): File {
        val f = File.createTempFile("page", ".jpg", context.cacheDir)
        f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        b.recycle()
        return f
    }

    /** A picture out of an archive, made anew where it is, or taken away. */
    fun anew(file: File) {
        val made = runCatching { kept(photo(file)) }.getOrNull()
        if (made == null || !made.renameTo(file)) {
            made?.delete()
            file.delete()
        }
    }

    /**
     * A picture chosen for a thing, made ready where it is. What a camera wrote
     * beside it is taken out as it is put in its space (`opens::Do::Put`), which
     * takes these kinds as they are; of any other, such as a HEIC, a JPEG is
     * made, or where something shows through it, a PNG.
     */
    fun chosen(file: File) {
        val says = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, says)
        if (says.outMimeType in AS_THEY_ARE) return
        val b = photo(file, LONG_CHOSEN)
        val kind = if (b.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        file.outputStream().use { b.compress(kind, 92, it) }
        b.recycle()
    }

    companion object {
        /** Whether it is one by its bytes, whatever it was said to be. */
        fun isPicture(file: File): Boolean {
            val says = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, says)
            return says.outMimeType != null
        }

        private val AS_THEY_ARE = setOf("image/jpeg", "image/png", "image/webp", "image/gif")

        /** The longer side of one that has to be drawn again. */
        private const val LONG_CHOSEN = 4096f

        /** So long is the longer side: small print is read when it is made larger. */
        private const val LONG = 2400f
    }
}
