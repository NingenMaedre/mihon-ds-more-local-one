package tachiyomi.source.local.io

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import com.hippo.unifile.UniFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException
import kotlin.math.roundToInt

class PdfReader(context: Context, file: UniFile) : Closeable {

    private val renderer = run {
        val descriptor = context.contentResolver.openFileDescriptor(file.uri, "r")
            ?: throw IOException("Unable to open PDF")
        try {
            PdfRenderer(descriptor)
        } catch (error: Throwable) {
            descriptor.close()
            throw error
        }
    }

    val pageCount: Int = renderer.pageCount

    // The primary display and its companion can request pages at the same time.
    @Synchronized
    fun openPage(index: Int): ByteArrayInputStream {
        return renderer.openPage(index).use { page ->
            val scale = minOf(3f, 2400f / maxOf(page.width, page.height))
            val width = (page.width * scale).roundToInt().coerceAtLeast(1)
            val height = (page.height * scale).roundToInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val encodedPage = ByteArrayOutputStream()
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, encodedPage))
                ByteArrayInputStream(encodedPage.toByteArray())
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Synchronized
    override fun close() {
        renderer.close()
    }
}
