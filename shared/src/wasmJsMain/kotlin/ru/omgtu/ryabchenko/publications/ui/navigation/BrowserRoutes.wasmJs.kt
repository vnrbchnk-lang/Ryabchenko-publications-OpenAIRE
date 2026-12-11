@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.omgtu.ryabchenko.publications.ui.navigation

import kotlin.js.JsAny

internal actual fun browserRoutes(): BrowserRoutes? = WebRoutes

private object WebRoutes : BrowserRoutes {
    override fun selectedId() = readId()
    override fun push(id: String) = pushId(id)
    override fun back() = tryBack()
    override fun clearDetail() = clearId()
    override fun observe(onChange: () -> Unit): () -> Unit {
        val listener = subscribe(onChange)
        return { unsubscribe(listener) }
    }
}

private fun readId(): String? = js("window.openaire.route()")
private fun pushId(id: String): Unit = js("window.openaire.push(id)")
private fun tryBack(): Boolean = js("window.openaire.back()")
private fun clearId(): Unit = js("window.openaire.clear()")
private fun subscribe(callback: () -> Unit): JsAny = js("window.openaire.observe(callback)")
private fun unsubscribe(callback: JsAny): Unit = js("window.openaire.unobserve(callback)")
