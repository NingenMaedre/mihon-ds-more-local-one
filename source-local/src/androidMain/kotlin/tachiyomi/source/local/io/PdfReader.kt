// Modified for the personal Mihon DS fork: bounded rendering and reader lifetime management.
package tachiyomi.source.local.io

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import com.hippo.unifile.UniFile
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.roundToInt
import kotlin.math.sqrt

class PdfReader(context: Context, file: UniFile) : Closeable {

    private val renderer = run {
        val descriptor = context.contentResolver.openFileDescriptor(file.uri, "r")
            ?: throw IOException(context.stringResource(MR.strings.local_open_failed))
        try {
            PdfRenderer(descriptor)
        } catch (error: Throwable) {
            runCatching { descriptor.close() }.exceptionOrNull()?.let(error::addSuppressed)
            throw when (error) {
                is SecurityException -> IOException(context.stringResource(MR.strings.local_pdf_protected), error)
                is IOException, is IllegalArgumentException ->
                    IOException(context.stringResource(MR.strings.local_pdf_unreadable), error)
                else -> error
            }
        }
    }

    val pageCount: Int = renderer.pageCount

    private val lock = ReentrantLock()
    private val closing = AtomicBoolean()
    private var closed = false
    private var cachedIndex = -1
    private var cachedPage: ByteArray? = null

    fun openPage(index: Int): ByteArrayInputStream {
        return try {
            val bytes = lock.withLock {
                if (closing.get()) throw IOException("PDF reader is closed")
                cachedPage?.takeIf { cachedIndex == index } ?: render(index).also {
                    cachedPage = it.takeIf { bytes -> bytes.size <= MAX_CACHED_BYTES }
                    cachedIndex = index
                }
            }
            ByteArrayInputStream(bytes)
        } finally {
            if (closing.get()) closeWhenIdle()
        }
    }

    private fun render(index: Int): ByteArray {
        return renderer.openPage(index).use { page ->
            val pageWidth = page.width
            val pageHeight = page.height
            if (pageWidth <= 0 || pageHeight <= 0) throw IOException("Invalid PDF page dimensions")
            val scale = minOf(
                3.0,
                MAX_EDGE.toDouble() / maxOf(pageWidth, pageHeight),
                sqrt(MAX_PIXELS.toDouble() / (pageWidth.toLong() * pageHeight)),
            ).toFloat()
            val width = (pageWidth * scale).roundToInt().coerceAtLeast(1)
            val height = (pageHeight * scale).roundToInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(Color.WHITE)
                val matrix = Matrix().apply { setScale(scale, scale) }
                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val encodedPage = ByteArrayOutputStream()
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, encodedPage)) {
                    throw IOException("Unable to encode PDF page")
                }
                encodedPage.toByteArray()
            } finally {
                bitmap.recycle()
            }
        }
    }

    override fun close() {
        closing.set(true)
        closeWhenIdle()
    }

    // Recycling from the UI can request a close while the background renderer is busy.
    private fun closeWhenIdle() {
        if (!lock.tryLock()) return
        try {
            if (!closed) {
                closed = true
                cachedPage = null
                renderer.close()
            }
        } finally {
            lock.unlock()
        }
    }

    private companion object {
        const val MAX_EDGE = 2400
        const val MAX_PIXELS = 3_000_000
        const val MAX_CACHED_BYTES = 2 * 1024 * 1024
    }
}
