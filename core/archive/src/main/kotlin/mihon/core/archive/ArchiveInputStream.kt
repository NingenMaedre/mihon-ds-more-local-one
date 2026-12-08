// Modified for the personal Mihon DS fork: synchronize native reads and honor buffer ranges.
package mihon.core.archive

import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import me.zhanghai.android.libarchive.ArchiveException
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import mihon.core.archive.ArchiveEntry as MihonArchiveEntry

internal class ArchiveInputStream(buffer: Long, size: Long) : InputStream() {
    private val lock = Any()

    private var isClosed = false

    private val archive = Archive.readNew()

    init {
        try {
            Archive.setCharset(archive, Charsets.UTF_8.name().toByteArray())
            Archive.readSupportFilterAll(archive)
            Archive.readSupportFormatAll(archive)
            Archive.readOpenMemoryUnsafe(archive, buffer, size)
        } catch (e: ArchiveException) {
            close()
            throw e
        }
    }

    private val oneByteBuffer = ByteBuffer.allocateDirect(1)

    override fun read(): Int = synchronized(lock) {
        oneByteBuffer.clear()
        readData(oneByteBuffer)
        oneByteBuffer.flip()
        if (oneByteBuffer.hasRemaining()) oneByteBuffer.get().toUByte().toInt() else -1
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int = synchronized(lock) {
        val buffer = ByteBuffer.wrap(b, off, len).slice()
        if (len == 0) return@synchronized 0
        readData(buffer)
        buffer.position().takeIf { it > 0 } ?: -1
    }

    private fun readData(buffer: ByteBuffer) {
        if (isClosed) throw IOException("Archive stream is closed")
        Archive.readData(archive, buffer)
    }

    override fun close() {
        synchronized(lock) {
            if (isClosed) return
            isClosed = true
            Archive.readFree(archive)
        }
    }

    fun getNextEntry(): MihonArchiveEntry? = synchronized(lock) {
        if (isClosed) throw IOException("Archive stream is closed")
        Archive.readNextHeader(archive).takeUnless { it == 0L }?.let { entry ->
            val name =
                ArchiveEntry.pathnameUtf8(entry) ?: ArchiveEntry.pathname(entry)?.decodeToString()
                    ?: return@synchronized null
            val isFile = ArchiveEntry.filetype(entry) == ArchiveEntry.AE_IFREG
            MihonArchiveEntry(name, isFile)
        }
    }
}
