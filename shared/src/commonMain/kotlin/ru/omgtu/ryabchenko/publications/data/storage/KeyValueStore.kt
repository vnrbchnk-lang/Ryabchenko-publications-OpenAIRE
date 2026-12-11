package ru.omgtu.ryabchenko.publications.data.storage

import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

interface KeyValueStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

@Composable
expect fun rememberKeyValueStore(): KeyValueStore

internal inline fun <T> storageOrNull(block: () -> T): T? = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    null
}

internal inline fun <reified T> KeyValueStore.readJson(key: String): T? =
    storageOrNull { read(key)?.let { Json.decodeFromString<T>(it) } }
