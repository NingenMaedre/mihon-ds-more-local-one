// Changed in the personal Mihon DS fork for local reading.
package mihon.core.archive

import android.content.Context
import android.os.ParcelFileDescriptor
import com.hippo.unifile.UniFile

internal fun UniFile.openFileDescriptor(context: Context, mode: String): ParcelFileDescriptor =
    context.contentResolver.openFileDescriptor(uri, mode) ?: error("Failed to open file descriptor: ${filePath ?: uri}")

fun UniFile.archiveReader(context: Context) = openFileDescriptor(context, "r").use { ArchiveReader(it) }

fun UniFile.epubReader(context: Context): EpubReader {
    val archive = archiveReader(context)
    return try {
        EpubReader(archive)
    } catch (error: Throwable) {
        runCatching { archive.close() }.exceptionOrNull()?.let(error::addSuppressed)
        throw error
    }
}
