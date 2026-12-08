// Modified for the personal Mihon DS fork: invalidate background loads on chapter recycling.
package eu.kanade.tachiyomi.ui.reader.model

import eu.kanade.domain.chapter.model.toDbChapter
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.ui.reader.loader.PageLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import tachiyomi.core.common.util.system.logcat

data class ReaderChapter(val chapter: Chapter) {

    val stateFlow = MutableStateFlow<State>(State.Wait)
    var state: State
        get() = stateFlow.value
        set(value) {
            stateFlow.value = value
        }

    val pages: List<ReaderPage>?
        get() = (state as? State.Loaded)?.pages

    var pageLoader: PageLoader? = null

    var requestedPage: Int = 0
    var requestedPageFromResume: Boolean = true

    internal val loadMutex = Mutex()
    internal var loadGeneration = 0
        private set
    private var references = 0

    constructor(chapter: tachiyomi.domain.chapter.model.Chapter) : this(chapter.toDbChapter())

    @Synchronized
    fun ref() {
        references++
    }

    @Synchronized
    fun unref() {
        references--
        recycleIfUnreferenced()
    }

    @Synchronized
    internal fun recycleIfUnreferenced() {
        if (references != 0) return
        loadGeneration++
        val loader = pageLoader
        pageLoader = null
        state = State.Wait
        if (loader != null) {
            logcat { "Recycling chapter ${chapter.name}" }
            loader.recycle()
        }
    }

    sealed interface State {
        data object Wait : State
        data object Loading : State
        data class Error(val error: Throwable) : State
        data class Loaded(val pages: List<ReaderPage>) : State
    }
}
