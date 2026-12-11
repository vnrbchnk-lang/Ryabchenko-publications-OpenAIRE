package ru.omgtu.ryabchenko.publications.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class Navigator {
    private val browser = browserRoutes()
    private val _navStack = MutableStateFlow(browserStack())
    val navStack: StateFlow<List<Route>> = _navStack.asStateFlow()

    fun addToBackStack(route: Route) {
        if (_navStack.value.lastOrNull() == route) return
        if (route is Route.Detail) browser?.push(route.id)
        _navStack.update { stack -> stack + route }
    }

    fun back() {
        if (_navStack.value.size <= 1 || browser?.back() == true) return
        if (browser != null) {
            browser.clearDetail()
            _navStack.value = browserStack()
            return
        }
        _navStack.update { currentStack ->
            if (currentStack.size > 1) {
                currentStack.dropLast(1)
            } else {
                currentStack
            }
        }
    }

    fun observeBrowser(): () -> Unit = browser?.observe {
        _navStack.value = browserStack()
    } ?: {}

    private fun browserStack(): List<Route> =
        listOfNotNull(Route.List, browser?.selectedId()?.let(Route::Detail))
}
