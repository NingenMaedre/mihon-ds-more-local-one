// Changed in the personal Mihon DS fork for local reading.
package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import tachiyomi.source.local.io.PdfReader

internal class PdfPageLoader(private val reader: PdfReader) : PageLoader() {

    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> = List(reader.pageCount) { index ->
        ReaderPage(index).apply {
            stream = { reader.openPage(index) }
            status = Page.State.Ready
        }
    }

    override fun recycle() {
        if (isRecycled) return
        super.recycle()
        reader.close()
    }
}
