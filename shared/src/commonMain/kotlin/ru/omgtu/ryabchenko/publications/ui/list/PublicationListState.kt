package ru.omgtu.ryabchenko.publications.ui.list

import ru.omgtu.ryabchenko.publications.domain.LoadException
import ru.omgtu.ryabchenko.publications.ui.model.PublicationCardUi

sealed interface PublicationListState {
    val query: String

    data class Loading(override val query: String) : PublicationListState

    data class Loaded(
        override val query: String,
        val items: List<PublicationCardUi>,
        val hasMore: Boolean,
        val fromCache: Boolean = false,
        val isLoadingMore: Boolean = false,
        val loadMoreError: LoadException? = null,
    ) : PublicationListState

    data class Failed(override val query: String, val error: LoadException) : PublicationListState
}
