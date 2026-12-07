package eu.kanade.tachiyomi.ui.browse.local

import com.hippo.unifile.UniFile
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tachiyomi.source.local.io.Format

class LocalFormatTest {

    @Test
    fun `browser and reader agree on supported formats`() {
        val archives = listOf("zip", "cbz", "rar", "CBR", "7z", "cb7", "tar", "cbt")
        for (extension in archives) {
            val name = "Volume 1.$extension"
            assertTrue(Format.isSupportedName(name))
            assertInstanceOf(Format.Archive::class.java, Format.valueOf(file(name)))
        }
        assertTrue(Format.isSupportedName("Volume 1.PDF"))
        assertInstanceOf(Format.Pdf::class.java, Format.valueOf(file("Volume 1.PDF")))
        assertTrue(Format.isSupportedName("Volume 1.EpUb"))
        assertInstanceOf(Format.Epub::class.java, Format.valueOf(file("Volume 1.EpUb")))
    }

    @Test
    fun `image folders stay directories even when their names resemble archives`() {
        assertInstanceOf(Format.Directory::class.java, Format.valueOf(file("Pages.cbz", directory = true)))
    }

    @Test
    fun `unsupported files are rejected by browser and reader`() {
        for (name in listOf("note.txt", "poster.jpg", "book.pdf.tmp", "pdf.txt")) {
            assertFalse(Format.isSupportedName(name))
            assertThrows<Format.UnknownFormatException> { Format.valueOf(file(name)) }
        }
    }

    private fun file(displayName: String, directory: Boolean = false): UniFile = mockk {
        every { name } returns displayName
        every { isDirectory } returns directory
    }
}
