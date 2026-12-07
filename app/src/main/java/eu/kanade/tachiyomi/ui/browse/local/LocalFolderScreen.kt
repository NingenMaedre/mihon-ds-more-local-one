package eu.kanade.tachiyomi.ui.browse.local

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.hippo.unifile.UniFile
import eu.kanade.domain.chapter.interactor.SyncChaptersWithSource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.lang.compareToCaseInsensitiveNaturalOrder
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.domain.manga.model.toDomainManga
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.chapter.interactor.GetChapterByUrlAndMangaId
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.Format
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

data class LocalFolderScreen(val location: String, val title: String) : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        var attempt by remember { mutableIntStateOf(0) }
        var opening by remember { mutableStateOf(false) }
        val state by produceState<FolderContents?>(null, attempt) {
            value = null
            value = withIOContext {
                try {
                    listFolder(context)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    logcat(LogPriority.WARN, error) { "Unable to list local folder" }
                    null
                }
            } ?: FolderContents.Unavailable
        }

        val read: (UniFile) -> Unit = { file ->
            if (!opening) {
                opening = true
                scope.launch {
                    try {
                        context.startActivity(withIOContext { readerIntent(context, file) })
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        logcat(LogPriority.WARN, error) { "Unable to open local content" }
                        context.toast(MR.strings.local_open_failed)
                    } finally {
                        opening = false
                    }
                }
            }
        }

        Scaffold(
            topBar = { AppBar(title = title, navigateUp = navigator::pop) },
        ) { padding ->
            when (val contents = state) {
                null -> LoadingScreen(Modifier.padding(padding))
                FolderContents.Unavailable -> Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(MR.strings.local_folder_unavailable))
                    TextButton(onClick = { attempt++ }) {
                        Text(stringResource(MR.strings.action_retry))
                    }
                }
                is FolderContents.Available -> LazyColumn(contentPadding = padding) {
                    if (contents.hasImages) {
                        item {
                            ListItem(
                                headlineContent = { Text(stringResource(MR.strings.local_read_folder_images)) },
                                leadingContent = { Icon(Icons.Outlined.Description, contentDescription = null) },
                                modifier = Modifier.clickable(enabled = !opening) { read(contents.folder) },
                            )
                        }
                    }
                    items(contents.entries, key = { it.file.uri.toString() }) { entry ->
                        ListItem(
                            headlineContent = { Text(entry.name) },
                            leadingContent = {
                                Icon(
                                    if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                                    contentDescription = null,
                                )
                            },
                            modifier = Modifier.clickable(enabled = !opening) {
                                if (entry.isDirectory) {
                                    navigator.push(LocalFolderScreen(entry.file.uri.toString(), entry.name))
                                } else {
                                    read(entry.file)
                                }
                            },
                        )
                    }
                    if (contents.entries.isEmpty() && !contents.hasImages) {
                        item {
                            Text(
                                text = stringResource(MR.strings.local_folder_empty),
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun listFolder(context: Context): FolderContents.Available {
        val folder = checkNotNull(UniFile.fromUri(context, location.toUri()))
        check(folder.isDirectory && folder.canRead())
        val files = checkNotNull(folder.listFiles()).filterNot { it.name.orEmpty().startsWith('.') }
        val entries = files.mapNotNull { file ->
            val isDirectory = file.isDirectory
            file.name?.takeIf { isDirectory || Format.isSupportedFile(file) }?.let { name ->
                FolderEntry(file, name, isDirectory)
            }
        }.sortedWith(
            compareByDescending<FolderEntry> { it.isDirectory }.thenComparator { first, second ->
                first.name.compareToCaseInsensitiveNaturalOrder(second.name)
            },
        )
        val hasImages = files.any { file ->
            file.isFile && (ImageUtil.isImage(file.name?.lowercase()) || file.type?.startsWith("image/") == true)
        }
        return FolderContents.Available(folder, entries, hasImages)
    }

    private sealed interface FolderContents {
        data object Unavailable : FolderContents
        data class Available(val folder: UniFile, val entries: List<FolderEntry>, val hasImages: Boolean) :
            FolderContents
    }

    private data class FolderEntry(val file: UniFile, val name: String, val isDirectory: Boolean)
}

private suspend fun readerIntent(context: Context, file: UniFile): Intent {
    val sourceManager = Injekt.get<SourceManager>()
    sourceManager.isInitialized.first { it }
    val source = sourceManager.get(LocalSource.ID) as LocalSource
    val entry = source.getStandaloneManga(file)
    val manga = Injekt.get<NetworkToLocalManga>()(entry.toDomainManga(source.id))
    val getChapter = Injekt.get<GetChapterByUrlAndMangaId>()
    val chapter = getChapter.await(entry.url, manga.id) ?: run {
        val chapters = source.getChapterList(entry)
        Injekt.get<SyncChaptersWithSource>().await(chapters, manga, source)
        checkNotNull(getChapter.await(entry.url, manga.id))
    }
    return ReaderActivity.newIntent(context, manga.id, chapter.id)
}
