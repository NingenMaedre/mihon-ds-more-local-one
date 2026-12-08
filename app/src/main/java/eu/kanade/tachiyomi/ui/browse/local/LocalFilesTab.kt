// Changed in the personal Mihon DS fork for local reading.
package eu.kanade.tachiyomi.ui.browse.local

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.hippo.unifile.UniFile
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceScreen
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import tachiyomi.core.common.storage.displayablePath
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.storage.service.StoragePreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.LocalDocuments
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun localFilesTab(): TabContent {
    val context = LocalContext.current
    val navigator = LocalNavigator.currentOrThrow
    val folderPreference = remember { Injekt.get<StoragePreferences>().localFolders() }
    val locations by folderPreference.collectAsState()
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withIOContext {
                        LocalDocuments.rootDocument(uri)
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    folderPreference.set(folderPreference.get() + uri.toString())
                } catch (_: SecurityException) {
                    context.toast(MR.strings.file_picker_uri_permission_unsupported)
                } catch (_: IllegalArgumentException) {
                    context.toast(MR.strings.local_folder_unavailable)
                }
            }
        }
    }

    return TabContent(
        titleRes = MR.strings.local_files,
        content = { padding, _ ->
            val folders by produceState<List<LocalFolder>>(emptyList(), locations) {
                value = withIOContext {
                    locations.map { location ->
                        val uri = location.toUri()
                        val folder = try {
                            LocalDocuments.requireReadGrant(context, uri)
                            UniFile.fromUri(context, LocalDocuments.rootDocument(uri))
                        } catch (_: SecurityException) {
                            null
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                        LocalFolder(
                            location,
                            folder?.name ?: uri.lastPathSegment.orEmpty(),
                            folder?.displayablePath,
                        )
                    }.sortedBy { it.name.lowercase() }
                }
            }

            LazyColumn(contentPadding = padding) {
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(MR.strings.local_add_folder)) },
                        supportingContent = { Text(stringResource(MR.strings.local_add_folder_summary)) },
                        leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        modifier = Modifier.clickable { picker.launch(null) },
                    )
                }
                items(folders, key = { it.location }) { folder ->
                    ListItem(
                        headlineContent = { Text(folder.name) },
                        supportingContent = folder.path?.let { path -> { Text(path) } },
                        leadingContent = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        trailingContent = {
                            // Keep the grant so that entries opened from History can still be read.
                            IconButton(onClick = { folderPreference.set(folderPreference.get() - folder.location) }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(MR.strings.local_remove_folder),
                                )
                            }
                        },
                        modifier = Modifier.clickable {
                            navigator.push(LocalFolderScreen(folder.location, folder.name))
                        },
                    )
                }
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(MR.strings.local_source)) },
                        supportingContent = { Text(stringResource(MR.strings.local_source_folder_summary)) },
                        leadingContent = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        modifier = Modifier.clickable { navigator.push(BrowseSourceScreen(LocalSource.ID, null)) },
                    )
                }
            }
        },
    )
}

private data class LocalFolder(val location: String, val name: String, val path: String?)
