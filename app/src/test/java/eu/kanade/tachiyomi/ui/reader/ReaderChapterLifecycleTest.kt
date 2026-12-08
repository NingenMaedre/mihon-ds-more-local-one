package eu.kanade.tachiyomi.ui.reader

import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.ui.reader.loader.PageLoader
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReaderChapterLifecycleTest {

    @Test
    fun `a loaded chapter without a viewer releases its loader on disposal`() {
        val chapter = ReaderChapter(mockk<Chapter>(relaxed = true))
        val loader = mockk<PageLoader>(relaxed = true)
        chapter.pageLoader = loader
        chapter.state = ReaderChapter.State.Loaded(emptyList())
        val generation = chapter.loadGeneration

        chapter.recycleIfUnreferenced()
        chapter.recycleIfUnreferenced()

        assertNull(chapter.pageLoader)
        assertSame(ReaderChapter.State.Wait, chapter.state)
        assertTrue(chapter.loadGeneration > generation)
        verify(exactly = 1) { loader.recycle() }
    }

    @Test
    fun `a chapter keeps its loader until both display references are gone`() {
        val chapter = ReaderChapter(mockk<Chapter>(relaxed = true))
        val loader = mockk<PageLoader>(relaxed = true)
        chapter.pageLoader = loader
        chapter.ref()
        chapter.ref()

        chapter.unref()
        chapter.recycleIfUnreferenced()
        assertSame(loader, chapter.pageLoader)
        verify(exactly = 0) { loader.recycle() }

        chapter.unref()
        verify(exactly = 1) { loader.recycle() }
    }
}
