package ru.omgtu.ryabchenko.publications

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import publicationscmp.shared.generated.resources.Res
import publicationscmp.shared.generated.resources.app_title
import publicationscmp.shared.generated.resources.back
import publicationscmp.shared.generated.resources.download_started
import publicationscmp.shared.generated.resources.export_failed
import publicationscmp.shared.generated.resources.export_saved
import publicationscmp.shared.generated.resources.language_switch
import publicationscmp.shared.generated.resources.storage_failed
import publicationscmp.shared.generated.resources.theme_toggle
import ru.omgtu.ryabchenko.publications.data.CachedPublicationRepository
import ru.omgtu.ryabchenko.publications.data.NetworkPublicationRepository
import ru.omgtu.ryabchenko.publications.data.network.PublicationApi
import ru.omgtu.ryabchenko.publications.data.network.publicationHttpClient
import ru.omgtu.ryabchenko.publications.data.storage.FavoritesStore
import ru.omgtu.ryabchenko.publications.data.storage.rememberKeyValueStore
import ru.omgtu.ryabchenko.publications.data.storage.storageOrNull
import ru.omgtu.ryabchenko.publications.domain.PublicationRepository
import ru.omgtu.ryabchenko.publications.platform.ExportResult
import ru.omgtu.ryabchenko.publications.platform.ProvideLanguage
import ru.omgtu.ryabchenko.publications.platform.rememberExporter
import ru.omgtu.ryabchenko.publications.ui.detail.PublicationDetailViewModelFactory
import ru.omgtu.ryabchenko.publications.ui.list.PublicationListViewModelFactory
import ru.omgtu.ryabchenko.publications.ui.navigation.AppNavDisplay
import ru.omgtu.ryabchenko.publications.ui.navigation.Navigator
import ru.omgtu.ryabchenko.publications.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val store = rememberKeyValueStore()
    var darkTheme by remember(store) { mutableStateOf(storageOrNull { store.read("theme") } == "dark") }
    var language by remember(store) {
        mutableStateOf(storageOrNull { store.read("language") }?.takeIf { it == "ru" || it == "en" })
    }
    var showFavorites by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<ExportResult?>(null) }
    val favorites = remember(store) { FavoritesStore(store) }
    val favoriteItems by favorites.items.collectAsStateWithLifecycle()
    val repository: PublicationRepository = remember(store, favorites) {
        CachedPublicationRepository(NetworkPublicationRepository(PublicationApi(publicationHttpClient())), store, favorites)
    }
    val navigator = remember { Navigator() }
    DisposableEffect(navigator) {
        val stop = navigator.observeBrowser()
        onDispose(stop)
    }
    val listViewModelFactory = remember { PublicationListViewModelFactory(navigator, repository) }
    val detailViewModelFactory = remember { PublicationDetailViewModelFactory(navigator, repository) }
    val backStack by navigator.navStack.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val export = rememberExporter()
    val snackbar = remember { SnackbarHostState() }
    val catalogScroll = rememberLazyListState()

    ProvideLanguage(language) {
        AppTheme(darkTheme) {
            val storageError = stringResource(Res.string.storage_failed)
            val exportMessage = when (val result = notice) {
                is ExportResult.Saved -> stringResource(Res.string.export_saved, result.path)
                ExportResult.DownloadStarted -> stringResource(Res.string.download_started)
                ExportResult.Failed -> stringResource(Res.string.export_failed)
                null -> null
            }
            androidx.compose.runtime.LaunchedEffect(exportMessage) {
                if (exportMessage != null) {
                    snackbar.showSnackbar(exportMessage)
                    notice = null
                }
            }
            val nextLanguage = if ((language ?: Locale.current.language) == "en") "ru" else "en"
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(Res.string.app_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        navigationIcon = {
                            if (backStack.size > 1) {
                                TextButton(onClick = navigator::back) {
                                    Text(stringResource(Res.string.back))
                                }
                            }
                        },
                        actions = {
                            TextButton(onClick = {
                                val next = !darkTheme
                                if (storageOrNull { store.write("theme", if (next) "dark" else "light") } != null) {
                                    darkTheme = next
                                } else {
                                    scope.launch { snackbar.showSnackbar(storageError) }
                                }
                            }) { Text(stringResource(Res.string.theme_toggle)) }
                            TextButton(onClick = {
                                if (storageOrNull { store.write("language", nextLanguage) } != null) {
                                    language = nextLanguage
                                } else {
                                    scope.launch { snackbar.showSnackbar(storageError) }
                                }
                            }) { Text(stringResource(Res.string.language_switch)) }
                        },
                    )
                },
            ) { insets ->
                AppNavDisplay(
                    navigator = navigator,
                    listViewModelFactory = listViewModelFactory,
                    detailViewModelFactory = detailViewModelFactory,
                    modifier = Modifier.padding(insets),
                    catalogScroll = catalogScroll,
                    favoriteItems = favoriteItems,
                    showFavorites = showFavorites,
                    onShowFavorites = { showFavorites = it },
                    onFavorite = { if (!favorites.toggle(it)) scope.launch { snackbar.showSnackbar(storageError) } },
                    onExport = {
                        if (!exporting && favoriteItems.isNotEmpty()) {
                            exporting = true
                            scope.launch {
                                try {
                                    notice = export(favoriteItems.joinToString("\n\n", postfix = "\n") { publication ->
                                        listOf(
                                            publication.mainTitle,
                                            publication.authors.joinToString(", "),
                                            publication.publicationDate,
                                            "OpenAIRE ID: ${publication.id}",
                                        ).filter { it.isNotBlank() }.joinToString("\n")
                                    })
                                } finally {
                                    exporting = false
                                }
                            }
                        }
                    },
                    isExporting = exporting,
                )
            }
        }
    }
}
