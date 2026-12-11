@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.omgtu.ryabchenko.publications.data.storage

import androidx.compose.runtime.Composable

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = BrowserStore

private object BrowserStore : KeyValueStore {
    override fun read(key: String) = readLocal("openaire:$key")
    override fun write(key: String, value: String) = writeLocal("openaire:$key", value)
}

private fun readLocal(key: String): String? = js("window.localStorage.getItem(key)")
private fun writeLocal(key: String, value: String): Unit = js("window.localStorage.setItem(key, value)")
