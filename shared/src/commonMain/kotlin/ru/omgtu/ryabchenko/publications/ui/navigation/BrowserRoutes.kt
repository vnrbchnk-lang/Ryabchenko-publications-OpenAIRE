package ru.omgtu.ryabchenko.publications.ui.navigation

internal interface BrowserRoutes {
    fun selectedId(): String?
    fun push(id: String)
    fun back(): Boolean
    fun clearDetail()
    fun observe(onChange: () -> Unit): () -> Unit
}

internal expect fun browserRoutes(): BrowserRoutes?
