package ru.omgtu.ryabchenko.publications.domain

interface PublicationRepository {
    suspend fun getPublications(page: Int, pageSize: Int): Result<PublicationData<List<Publication>>>
    suspend fun searchPublications(query: String): Result<PublicationData<List<Publication>>>
    suspend fun getPublication(id: String): Result<PublicationData<Publication>>
    suspend fun getRelated(publication: Publication): Result<PublicationData<List<Publication>>>
}

data class PublicationData<T>(val value: T, val fromCache: Boolean = false)
