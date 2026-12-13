package org.example.proteinstructure.domain

data class ProteinsPage(
    val items: List<Protein>,
    val isFromCache: Boolean = false,
)

interface ProteinRepository {
    suspend fun getProteins(query: String? = null, page: Int = 0, pageSize: Int = 20): ProteinsPage
    suspend fun getProtein(id: String): Protein
    suspend fun getRelatedProteins(id: String): List<Protein>
    suspend fun getCachedProteinsByIds(ids: Set<String>, query: String? = null): List<Protein>
}
