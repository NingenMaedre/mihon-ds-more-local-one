// Modified for the personal Mihon DS fork: keep native mappings alive while pages are in use.
package mihon.core.archive

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import java.io.Closeable
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

class ArchiveReader(pfd: ParcelFileDescriptor) : Closeable {
    private val size = pfd.statSize.also {
        if (it <= 0) throw IOException("Archive is empty or is not a seekable file")
    }
    private val address = Os.mmap(0, size, OsConstants.PROT_READ, OsConstants.MAP_PRIVATE, pfd.fileDescriptor, 0)
    private var closing = false
    private var openStreams = 0

    fun <T> useEntries(block: (Sequence<ArchiveEntry>) -> T): T {
        val archive = openArchive()
        try {
            return block(generateSequence { archive.getNextEntry() })
        } finally {
            closeArchive(archive)
        }
    }

    fun getInputStream(entryName: String): InputStream? {
        val archive = openArchive()
        var returned = false
        try {
            while (true) {
                val entry = archive.getNextEntry() ?: return null
                if (entry.name == entryName) {
                    return object : FilterInputStream(archive) {
                        private val closed = AtomicBoolean()
                        override fun close() {
                            if (closed.compareAndSet(false, true)) closeArchive(archive)
                        }
                    }.also { returned = true }
                }
            }
        } finally {
            if (!returned) closeArchive(archive)
        }
    }

    private fun openArchive(): ArchiveInputStream {
        synchronized(this) {
            if (closing) throw IOException("Archive reader is closed")
            openStreams++
        }
        return try {
            ArchiveInputStream(address, size)
        } catch (error: Throwable) {
            releaseStream()
            throw error
        }
    }

    private fun closeArchive(archive: ArchiveInputStream) {
        try {
            archive.close()
        } finally {
            releaseStream()
        }
    }

    @Synchronized
    private fun releaseStream() {
        openStreams--
        if (closing && openStreams == 0) Os.munmap(address, size)
    }

    @Synchronized
    override fun close() {
        if (closing) return
        closing = true
        if (openStreams == 0) Os.munmap(address, size)
    }
}
