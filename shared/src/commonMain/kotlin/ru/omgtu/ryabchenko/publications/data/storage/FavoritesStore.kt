package ru.omgtu.ryabchenko.publications.data.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import ru.omgtu.ryabchenko.publications.domain.Publication

class FavoritesStore(private val store: KeyValueStore) {
    private val saved = MutableStateFlow(store.readJson<List<Publication>>("favorites").orEmpty())
    val items = saved.asStateFlow()

    fun toggle(publication: Publication): Boolean {
        val current = saved.value
        val next = if (current.any { it.id == publication.id }) {
            current.filterNot { it.id == publication.id }
        } else {
            current + publication
        }
        storageOrNull { store.write("favorites", Json.encodeToString(next)) } ?: return false
        saved.value = next
        return true
    }

    fun find(id: String): Publication? = saved.value.firstOrNull { it.id == id }
}
