package ru.omgtu.ryabchenko.publications.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import ru.omgtu.ryabchenko.publications.data.storage.FavoritesStore
import ru.omgtu.ryabchenko.publications.data.storage.FileKeyValueStore
import ru.omgtu.ryabchenko.publications.domain.LoadException
import ru.omgtu.ryabchenko.publications.domain.LoadPublicationsUseCase
import ru.omgtu.ryabchenko.publications.domain.Publication
import ru.omgtu.ryabchenko.publications.domain.PublicationData
import ru.omgtu.ryabchenko.publications.domain.PublicationRepository
import ru.omgtu.ryabchenko.publications.domain.PublicationType
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CachedPublicationRepositoryTest {
    @Test
    fun pagesDetailsSearchAndFavoritesSurviveRestart() = withStore { reopen ->
        val source = Network()
        val store = reopen()
        val favorites = FavoritesStore(store)
        val online = CachedPublicationRepository(source, store, favorites)
        assertFalse(online.getPublications(1, 1).getOrThrow().fromCache)
        online.getPublications(2, 1).getOrThrow()
        val detail = online.getPublication("page-2").getOrThrow().value
        online.getRelated(detail).getOrThrow()
        online.searchPublications("climate").getOrThrow()
        assertTrue(favorites.toggle(detail))

        source.error = LoadException.NoConnection
        val restoredStore = reopen()
        val restoredFavorites = FavoritesStore(restoredStore)
        val offline = CachedPublicationRepository(source, restoredStore, restoredFavorites)
        assertTrue(offline.getPublications(1, 1).getOrThrow().fromCache)
        assertEquals("page-2", offline.getPublications(2, 1).getOrThrow().value.single().id)
        assertEquals(detail, offline.getPublication(detail.id).getOrThrow().value)
        assertEquals("related-page-2", offline.getRelated(detail).getOrThrow().value.single().id)
        assertTrue(offline.searchPublications("climate").getOrThrow().fromCache)
        assertEquals(LoadException.NoConnection, offline.searchPublications("unseen").exceptionOrNull())
        assertEquals(listOf(detail), restoredFavorites.items.value)
    }

    @Test
    fun corruptCacheDoesNotHideOriginalErrorOrDeleteFavorites() = withStore { reopen ->
        val store = reopen()
        val publication = item("saved")
        assertTrue(FavoritesStore(store).toggle(publication))
        store.write("cache", "{broken")
        val restored = reopen()
        val repository = CachedPublicationRepository(
            Network().apply { error = LoadException.Timeout },
            restored,
            FavoritesStore(restored),
        )
        assertEquals(LoadException.Timeout, repository.getPublications(1, 20).exceptionOrNull())
        assertEquals(PublicationData(publication, fromCache = true), repository.getPublication("saved").getOrThrow())
    }

    @Test
    fun notFoundAndCancellationAreNotReplacedByCachedData() = withStore { reopen ->
        val source = Network()
        val store = reopen()
        val repository = CachedPublicationRepository(source, store, FavoritesStore(store))
        repository.getPublication("saved").getOrThrow()
        source.error = LoadException.NotFound
        assertEquals(LoadException.NotFound, repository.getPublication("saved").exceptionOrNull())
        source.error = CancellationException()
        assertFailsWith<CancellationException> { repository.getPublication("saved") }
    }

    @Test
    fun failedSecondPageCanBeRetriedWithoutSkippingIt() = withStore { reopen ->
        val source = Network()
        val store = reopen()
        val useCase = LoadPublicationsUseCase(CachedPublicationRepository(source, store, FavoritesStore(store)), 1)
        assertEquals("page-1", useCase.firstPage().getOrThrow().value.single().id)
        source.error = LoadException.Timeout
        assertEquals(LoadException.Timeout, useCase.loadNext().exceptionOrNull())
        assertTrue(useCase.hasMore)
        source.error = null
        assertEquals("page-2", useCase.loadNext().getOrThrow().value.single().id)
    }

    private fun withStore(block: suspend (() -> FileKeyValueStore) -> Unit) {
        val directory = Files.createTempDirectory("openaire-test")
        try {
            runBlocking { block { FileKeyValueStore(directory) } }
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    private class Network : PublicationRepository {
        var error: Throwable? = null

        override suspend fun getPublications(page: Int, pageSize: Int) = reply(listOf(item("page-$page")))
        override suspend fun searchPublications(query: String) = reply(listOf(item(query)))
        override suspend fun getPublication(id: String) = reply(item(id))
        override suspend fun getRelated(publication: Publication) = reply(listOf(item("related-${publication.id}")))

        private fun <T> reply(value: T): Result<PublicationData<T>> =
            error?.let { Result.failure(it) } ?: Result.success(PublicationData(value))
    }
}

private fun item(id: String) = Publication(
    id = id,
    mainTitle = "Publication $id",
    authors = listOf("Author"),
    publicationDate = "2026",
    description = "Abstract",
    subjects = listOf("climate"),
    type = PublicationType.Publication,
    publisher = "Publisher",
)
