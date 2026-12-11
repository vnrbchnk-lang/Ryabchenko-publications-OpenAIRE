package ru.omgtu.ryabchenko.publications.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import org.jetbrains.compose.resources.stringResource
import publicationscmp.shared.generated.resources.Res
import publicationscmp.shared.generated.resources.select_publication
import ru.omgtu.ryabchenko.publications.domain.Publication
import ru.omgtu.ryabchenko.publications.ui.detail.PublicationDetailScreen
import ru.omgtu.ryabchenko.publications.ui.detail.PublicationDetailState
import ru.omgtu.ryabchenko.publications.ui.detail.PublicationDetailViewModel
import ru.omgtu.ryabchenko.publications.ui.detail.PublicationDetailViewModelFactory
import ru.omgtu.ryabchenko.publications.ui.list.PublicationListScreen
import ru.omgtu.ryabchenko.publications.ui.list.PublicationListViewModel
import ru.omgtu.ryabchenko.publications.ui.list.PublicationListViewModelFactory
import ru.omgtu.ryabchenko.publications.ui.model.toCardUi

private const val TRANSITION_MS = 300

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun AppNavDisplay(
    navigator: Navigator,
    listViewModelFactory: PublicationListViewModelFactory,
    detailViewModelFactory: PublicationDetailViewModelFactory,
    modifier: Modifier = Modifier,
    catalogScroll: LazyListState,
    favoriteItems: List<Publication>,
    showFavorites: Boolean,
    onShowFavorites: (Boolean) -> Unit,
    onFavorite: (Publication) -> Unit,
    onExport: () -> Unit,
    isExporting: Boolean,
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()
    val listViewModel: PublicationListViewModel = viewModel(factory = listViewModelFactory)
    val listState by listViewModel.state.collectAsStateWithLifecycle()
    val strategy = rememberListDetailSceneStrategy<Route>()
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = navigator::back,
        sceneStrategies = listOf(strategy),
        entryProvider = entryProvider {
            entry<Route.List>(
                metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.select_publication))
                        }
                    }
                }),
            ) {
                PublicationListScreen(
                    state = listState,
                    onIntent = listViewModel::onIntent,
                    catalogScroll = catalogScroll,
                    favoriteItems = favoriteItems.map { it.toCardUi() },
                    showFavorites = showFavorites,
                    onShowFavorites = onShowFavorites,
                    onExport = onExport,
                    isExporting = isExporting,
                    selectedId = (backStack.lastOrNull() as? Route.Detail)?.id,
                )
            }
            entry<Route.Detail>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
                val viewModel: PublicationDetailViewModel = viewModel(
                    key = "detail-${route.id}",
                    factory = detailViewModelFactory,
                    extras = PublicationDetailViewModelFactory.extrasFor(route.id),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                PublicationDetailScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                    isFavorite = favoriteItems.any { it.id == route.id },
                    onFavorite = { (state as? PublicationDetailState.Loaded)?.publication?.let(onFavorite) },
                )
            }
        },
        transitionSpec = { slide(SlideDirection.Start) },
        popTransitionSpec = { slide(SlideDirection.End) },
        predictivePopTransitionSpec = { slide(SlideDirection.End) },
    )
}

private fun AnimatedContentTransitionScope<Scene<Route>>.slide(
    direction: SlideDirection,
): ContentTransform =
    (slideIntoContainer(direction, tween(TRANSITION_MS)) + fadeIn(tween(TRANSITION_MS)))
        .togetherWith(
            slideOutOfContainer(direction, tween(TRANSITION_MS)) + fadeOut(tween(TRANSITION_MS)),
        )
