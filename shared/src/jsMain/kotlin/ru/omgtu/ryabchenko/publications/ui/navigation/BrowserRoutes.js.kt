package ru.omgtu.ryabchenko.publications.ui.navigation

internal actual fun browserRoutes(): BrowserRoutes? = WebRoutes

private object WebRoutes : BrowserRoutes {
    override fun selectedId() = readId()
    override fun push(id: String) = pushId(id)
    override fun back() = tryBack()
    override fun clearDetail() = clearId()
    override fun observe(onChange: () -> Unit): () -> Unit {
        subscribe(onChange)
        return { unsubscribe(onChange) }
    }
}

private fun readId(): String? = js("window.openaire.route()")
private fun pushId(id: String): Unit = js("window.openaire.push(id)")
private fun tryBack(): Boolean = js("window.openaire.back()")
private fun clearId(): Unit = js("window.openaire.clear()")
private fun subscribe(callback: () -> Unit): Unit = js("window.openaire.observe(callback)")
private fun unsubscribe(callback: () -> Unit): Unit = js("window.openaire.unobserve(callback)")
