package ru.omgtu.ryabchenko.publications.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.omgtu.ryabchenko.publications.data.storage.FavoritesStore
import ru.omgtu.ryabchenko.publications.data.storage.KeyValueStore
import ru.omgtu.ryabchenko.publications.data.storage.readJson
import ru.omgtu.ryabchenko.publications.data.storage.storageOrNull
import ru.omgtu.ryabchenko.publications.domain.LoadException
import ru.omgtu.ryabchenko.publications.domain.Publication
import ru.omgtu.ryabchenko.publications.domain.PublicationData
import ru.omgtu.ryabchenko.publications.domain.PublicationRepository

class CachedPublicationRepository(
    private val network: PublicationRepository,
    private val store: KeyValueStore,
    private val favorites: FavoritesStore,
) : PublicationRepository {
    private val lock = Mutex()
    private val entries by lazy { LinkedHashMap(store.readJson<Map<String, String>>(CACHE_KEY).orEmpty()) }

    override suspend fun getPublications(page: Int, pageSize: Int) =
        load("page:$pageSize:$page", { network.getPublications(page, pageSize) })

    override suspend fun searchPublications(query: String) =
        load("search:$query", { network.searchPublications(query) })

    override suspend fun getPublication(id: String) =
        load("detail:$id", { network.getPublication(id) }, local = { favorites.find(id) })

    override suspend fun getRelated(publication: Publication) =
        load("related:${publication.id}", { network.getRelated(publication) })

    private suspend inline fun <reified T> load(
        key: String,
        networkCall: () -> Result<PublicationData<T>>,
        crossinline local: () -> T? = { null },
    ): Result<PublicationData<T>> {
        val result = networkCall()
        return withContext(Dispatchers.Default) {
            result.fold(
                onSuccess = { data ->
                    storageOrNull { save(key, Json.encodeToString(data.value)) }
                    result
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    if (error != LoadException.NoConnection && error != LoadException.Timeout) return@fold result
                    val saved = lock.withLock {
                        storageOrNull { entries[key]?.let { Json.decodeFromString<T>(it) } }
                    } ?: local()
                    if (saved == null) result else Result.success(PublicationData(saved, fromCache = true))
                },
            )
        }
    }

    private suspend fun save(key: String, value: String) = lock.withLock {
        if (value.length > MAX_CHARS) return@withLock
        entries.remove(key)
        entries[key] = value
        while (entries.size > MAX_ENTRIES || entries.values.sumOf { it.length } > MAX_CHARS) {
            entries.remove(entries.keys.first())
        }
        store.write(CACHE_KEY, Json.encodeToString(entries))
    }

    private companion object {
        const val CACHE_KEY = "cache"
        const val MAX_ENTRIES = 48
        const val MAX_CHARS = 600_000
    }
}
