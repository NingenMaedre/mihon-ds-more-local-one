// Changed in the personal Mihon DS fork for local reading.
package tachiyomi.source.local.io

import com.hippo.unifile.UniFile
import tachiyomi.core.common.storage.extension
import tachiyomi.source.local.io.Archive as ArchiveFormats

sealed interface Format {
    data class Directory(val file: UniFile) : Format
    data class Archive(val file: UniFile) : Format
    data class Epub(val file: UniFile) : Format
    data class Pdf(val file: UniFile) : Format

    class UnknownFormatException : Exception()

    companion object {

        fun isSupportedFile(file: UniFile) = isSupportedExtension(file.extension)

        fun isSupportedName(name: String) = isSupportedExtension(name.substringAfterLast('.', ""))

        private fun isSupportedExtension(extension: String?) = ArchiveFormats.isSupportedExtension(extension) ||
            extension.equals("epub", ignoreCase = true) ||
            extension.equals("pdf", ignoreCase = true)

        fun valueOf(file: UniFile) = when {
            file.isDirectory -> Directory(file)
            file.extension.equals("epub", true) -> Epub(file)
            file.extension.equals("pdf", ignoreCase = true) -> Pdf(file)
            ArchiveFormats.isSupported(file) -> Archive(file)
            else -> throw UnknownFormatException()
        }
    }
}
