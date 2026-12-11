package ru.omgtu.ryabchenko.publications.domain

class LoadPublicationsUseCase(
    private val repository: PublicationRepository,
    private val pageSize: Int,
) {
    private var nextPage = 1
    private var canLoadMore = true

    val hasMore: Boolean get() = canLoadMore

    suspend fun firstPage(): Result<PublicationData<List<Publication>>> {
        nextPage = 1
        canLoadMore = true
        return loadNext()
    }

    suspend fun loadNext(): Result<PublicationData<List<Publication>>> {
        if (!canLoadMore) return Result.success(PublicationData(emptyList()))
        val result = repository.getPublications(page = nextPage, pageSize = pageSize)
        if (result.isSuccess) {
            val page = result.getOrThrow().value
            nextPage += 1
            canLoadMore = page.size == pageSize
        }
        return result
    }
}
