// Changed in the personal Mihon DS fork for local reading.
package eu.kanade.tachiyomi.ui.reader.loader

import android.content.Context
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.download.DownloadProvider
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.withLock
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.StubSource
import tachiyomi.i18n.MR
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.Format
import tachiyomi.source.local.io.PdfReader

/**
 * Loader used to retrieve the [PageLoader] for a given chapter.
 */
class ChapterLoader(
    private val context: Context,
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
    private val manga: Manga,
    private val source: Source,
) {

    /**
     * Assigns the chapter's page loader and loads the its pages. Returns immediately if the chapter
     * is already loaded.
     */
    suspend fun loadChapter(chapter: ReaderChapter) = chapter.loadMutex.withLock {
        val generation = synchronized(chapter) {
            if (chapter.state is ReaderChapter.State.Loaded && chapter.pageLoader != null) return@withLock
            chapter.state = ReaderChapter.State.Loading
            chapter.loadGeneration
        }

        try {
            withIOContext {
                logcat { "Loading pages for ${chapter.chapter.name}" }
                val loader = getPageLoader(chapter)
                var kept = false
                try {
                    val pages = loader.getPages().onEach { it.chapter = chapter }
                    if (pages.isEmpty()) {
                        throw Exception(context.stringResource(MR.strings.page_list_empty_error))
                    }
                    ensureActive()
                    synchronized(chapter) {
                        if (generation != chapter.loadGeneration) throw CancellationException("Chapter was recycled")
                        if (!chapter.chapter.read) {
                            chapter.requestedPage = chapter.chapter.last_page_read.coerceIn(0, pages.lastIndex)
                        }
                        chapter.pageLoader = loader
                        chapter.state = ReaderChapter.State.Loaded(pages)
                        kept = true
                    }
                } finally {
                    if (!kept) loader.recycle()
                }
            }
        } catch (error: Throwable) {
            synchronized(chapter) {
                if (generation == chapter.loadGeneration && chapter.state == ReaderChapter.State.Loading) {
                    chapter.state = if (error is CancellationException) {
                        ReaderChapter.State.Wait
                    } else {
                        ReaderChapter.State.Error(error)
                    }
                }
            }
            throw error
        }
    }

    /**
     * Returns the page loader to use for this [chapter].
     */
    private fun getPageLoader(chapter: ReaderChapter): PageLoader {
        val dbChapter = chapter.chapter
        val isDownloaded = source !is LocalSource && downloadManager.isChapterDownloaded(
            dbChapter.name,
            dbChapter.scanlator,
            dbChapter.url,
            manga.title,
            manga.source,
            skipCache = true,
        )
        return when {
            isDownloaded -> DownloadPageLoader(
                chapter,
                manga,
                source,
                downloadManager,
                downloadProvider,
            )
            source is LocalSource -> source.getFormat(chapter.chapter).let { format ->
                when (format) {
                    is Format.Directory -> DirectoryPageLoader(format.file)
                    is Format.Archive -> ArchivePageLoader(format.file.archiveReader(context))
                    is Format.Epub -> EpubPageLoader(format.file.epubReader(context))
                    is Format.Pdf -> PdfPageLoader(PdfReader(context, format.file))
                }
            }
            source is HttpSource -> HttpPageLoader(chapter, source)
            source is StubSource -> error(context.stringResource(MR.strings.source_not_installed, source.toString()))
            else -> error(context.stringResource(MR.strings.loader_not_implemented_error))
        }
    }
}
