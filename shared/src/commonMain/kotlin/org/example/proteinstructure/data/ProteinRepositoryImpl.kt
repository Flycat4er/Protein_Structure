package org.example.proteinstructure.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.example.proteinstructure.BuildConfig
import org.example.proteinstructure.data.dto.CachedProteinDto
import org.example.proteinstructure.data.dto.RcsbEntryDto
import org.example.proteinstructure.data.dto.RcsbPolymerEntityResponseDto
import org.example.proteinstructure.data.dto.RcsbSearchResponseDto
import org.example.proteinstructure.data.dto.mapPolymerEntityToProtein
import org.example.proteinstructure.data.dto.mapToProtein
import org.example.proteinstructure.data.dto.toCachedDto
import org.example.proteinstructure.data.dto.toDomain
import org.example.proteinstructure.data.network.createHttpClient
import org.example.proteinstructure.data.storage.AppSettingsStore
import org.example.proteinstructure.data.storage.InMemoryKeyValueStore
import org.example.proteinstructure.data.storage.KeyValueStore
import org.example.proteinstructure.domain.Protein
import org.example.proteinstructure.domain.ProteinRepository
import org.example.proteinstructure.domain.ProteinsPage

private val DEFAULT_ENTRY_IDS = listOf(
    "4HHB", "1HHO", "6LU7", "1EMA", "1TIM",
    "1MBO", "1UBQ", "1CRN", "3NIR", "1ATP",
    "2POR", "5P21", "1AON", "2CP4", "1IGT",
    "1L2Y", "3J3Q", "7KRR", "1F88", "2HAC",
    "1LYZ", "2HHB",
)

private val PDB_ID_REGEX = Regex("^[0-9][a-zA-Z0-9]{3}$")

private const val KEY_CACHE_PROTEINS = "cache_proteins_v1"
private const val KEY_CACHE_FEED_IDS = "cache_feed_ids_v1"
private const val MAX_CACHED_NON_FAVORITES = 80

class ProteinRepositoryImpl(
    private val httpClient: HttpClient = createHttpClient(),
    private val searchApiUrl: String = BuildConfig.SEARCH_API_URL,
    private val dataApiUrl: String = BuildConfig.DATA_API_URL,
    private val keyValueStore: KeyValueStore = InMemoryKeyValueStore(),
    private val settingsStore: AppSettingsStore? = null,
    private val mockFallback: List<Protein>? = null,
) : ProteinRepository {

    private val storageJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val cache = mutableMapOf<String, Protein>()
    private var feedIds: List<String> = emptyList()
    private var cacheLoaded = false
    private val mutex = Mutex()

    override suspend fun getProteins(
        query: String?,
        page: Int,
        pageSize: Int,
    ): ProteinsPage = withContext(Dispatchers.Default) {
        val trimmed = query?.trim()
        ensureCacheLoaded()

        if (!trimmed.isNullOrBlank() && PDB_ID_REGEX.matches(trimmed) && page > 0) {
            return@withContext ProteinsPage(emptyList(), isFromCache = false)
        }

        val jsonQuery = buildSearchQueryJson(trimmed, page, pageSize)

        try {
            val response = httpClient.get(searchApiUrl) {
                parameter("json", jsonQuery)
            }

            if (response.status == HttpStatusCode.NoContent) {
                return@withContext ProteinsPage(emptyList(), isFromCache = false)
            }

            val searchResult = response.body<RcsbSearchResponseDto>()
            val ids = searchResult.resultSet.map { it.identifier }
            if (ids.isEmpty()) {
                return@withContext ProteinsPage(emptyList(), isFromCache = false)
            }

            val proteins = coroutineScope {
                ids.map { id ->
                    async {
                        try {
                            getProtein(id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            if (ids.isNotEmpty() && proteins.isEmpty()) {
                throw IllegalStateException("Failed to load protein details from network")
            }

            mutex.withLock {
                if (trimmed.isNullOrBlank() && page == 0) {
                    feedIds = proteins.map { it.id }
                    persistFeedIdsLocked(feedIds)
                }
                persistProteinsCacheLocked()
            }

            ProteinsPage(items = proteins, isFromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (mockFallback != null) {
                val filtered = filterProteins(mockFallback, trimmed)
                return@withContext ProteinsPage(items = filtered, isFromCache = true)
            }

            val cachedResult = loadOfflineProteins(trimmed, page)
            if (cachedResult != null) {
                return@withContext ProteinsPage(items = cachedResult, isFromCache = true)
            }
            throw e
        }
    }

    override suspend fun getProtein(id: String): Protein = withContext(Dispatchers.Default) {
        val normalizedId = id.uppercase()
        ensureCacheLoaded()
        mutex.withLock { cache[normalizedId] ?: cache[id] }?.let { return@withContext it }

        try {
            val isPolymer = id.contains("_")
            val protein = if (isPolymer) {
                val entryId = id.substringBefore("_")
                val entityId = id.substringAfter("_")
                val parentEntry = try {
                    fetchEntry(entryId)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val polymerDto = httpClient.get("$dataApiUrl/polymer_entity/$entryId/$entityId")
                    .body<RcsbPolymerEntityResponseDto>()
                mapPolymerEntityToProtein(polymerDto, parentEntry)
            } else {
                val entryDto = httpClient.get("$dataApiUrl/entry/$id").body<RcsbEntryDto>()
                val polymerEntityIds = entryDto.containerIdentifiers?.polymerEntityIds ?: emptyList()
                val firstEntityId = polymerEntityIds.firstOrNull() ?: "1"
                val polymerDto = try {
                    httpClient.get("$dataApiUrl/polymer_entity/$id/$firstEntityId")
                        .body<RcsbPolymerEntityResponseDto>()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val relatedIds = polymerEntityIds.map { "${id}_$it" }
                mapToProtein(entryDto, polymerDto, relatedIds)
            }

            mutex.withLock {
                cache[protein.id.uppercase()] = protein
                persistProteinsCacheLocked()
            }
            protein
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (mockFallback != null) {
                mockFallback.firstOrNull { it.id.equals(id, ignoreCase = true) }
                    ?: throw IllegalArgumentException("Protein with PDB ID $id not found")
            } else {
                throw e
            }
        }
    }

    override suspend fun getRelatedProteins(id: String): List<Protein> = withContext(Dispatchers.Default) {
        val entryId = id.substringBefore("_")
        ensureCacheLoaded()

        try {
            val jsonQuery = """{"query":{"type":"terminal","service":"text","parameters":{"attribute":"rcsb_entry_container_identifiers.entry_id","operator":"exact_match","value":"$entryId"}},"return_type":"polymer_entity"}"""
            val response = httpClient.get(searchApiUrl) {
                parameter("json", jsonQuery)
            }

            if (response.status == HttpStatusCode.NoContent) {
                return@withContext emptyList()
            }

            val searchResult = response.body<RcsbSearchResponseDto>()
            val entityIds = searchResult.resultSet.map { it.identifier }

            val related = if (entityIds.isEmpty()) {
                val current = getProtein(id)
                current.relatedIds.mapNotNull { relId ->
                    try {
                        getProtein(relId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            } else {
                coroutineScope {
                    entityIds.map { relId ->
                        async {
                            try {
                                getProtein(relId)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
            }

            mutex.withLock { persistProteinsCacheLocked() }
            related
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (mockFallback != null) {
                val current = getProtein(id)
                current.relatedIds.mapNotNull { relatedId ->
                    mockFallback.firstOrNull { it.id.equals(relatedId, ignoreCase = true) }
                }
            } else {
                // Офлайн-фоллбэк для связанных структур из кэша, чтобы карточка белка оставалась доступной без сети
                val cachedMain = mutex.withLock { cache[id.uppercase()] ?: cache[id] }
                if (cachedMain != null) {
                    mutex.withLock {
                        cachedMain.relatedIds.mapNotNull { relId -> cache[relId.uppercase()] ?: cache[relId] }
                    }
                } else {
                    throw e
                }
            }
        }
    }

    override suspend fun getCachedProteinsByIds(
        ids: Set<String>,
        query: String?,
    ): List<Protein> = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext emptyList()
        ensureCacheLoaded()

        val normalizedIds = ids.map { it.uppercase() }.toSet()
        val cachedList = mutex.withLock {
            normalizedIds.mapNotNull { id -> cache[id] }
        }

        // Если часть избранных ещё не в кэше памяти/диска, пробуем дотянуть их по сети
        val missingIds = normalizedIds - cachedList.map { it.id.uppercase() }.toSet()
        val fetched = if (missingIds.isNotEmpty()) {
            coroutineScope {
                missingIds.map { id ->
                    async {
                        try {
                            getProtein(id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }
        } else {
            emptyList()
        }

        val all = cachedList + fetched
        filterProteins(all, query?.trim())
    }

    private suspend fun loadOfflineProteins(query: String?, page: Int): List<Protein>? {
        return mutex.withLock {
            if (cache.isEmpty()) return@withLock null
            if (page > 0) return@withLock emptyList()

            if (query.isNullOrBlank()) {
                val ordered = if (feedIds.isNotEmpty()) {
                    feedIds.mapNotNull { id -> cache[id.uppercase()] ?: cache[id] }
                } else {
                    cache.values.filter { !it.id.contains("_") }
                }
                ordered.takeIf { it.isNotEmpty() }
            } else {
                val matches = filterProteins(cache.values.filter { !it.id.contains("_") }, query)
                matches.takeIf { it.isNotEmpty() }
            }
        }
    }

    private fun filterProteins(list: List<Protein>, query: String?): List<Protein> {
        if (query.isNullOrBlank()) return list
        val q = query.lowercase()
        return list.filter { protein ->
            protein.id.lowercase().contains(q) ||
                protein.shortName.lowercase().contains(q) ||
                protein.title.lowercase().contains(q) ||
                protein.classification.lowercase().contains(q) ||
                protein.organism.lowercase().contains(q)
        }
    }

    private suspend fun ensureCacheLoaded() {
        mutex.withLock {
            if (cacheLoaded) return
            cacheLoaded = true
            try {
                val rawProteins = keyValueStore.getString(KEY_CACHE_PROTEINS)
                if (!rawProteins.isNullOrBlank()) {
                    val decoded = storageJson.decodeFromString<Map<String, CachedProteinDto>>(rawProteins)
                    decoded.forEach { (key, dto) ->
                        cache[key.uppercase()] = dto.toDomain()
                    }
                }
            } catch (_: Exception) {
                // Битый кэш считается отсутствующим — не роняем приложение при старте
            }
            try {
                val rawFeed = keyValueStore.getString(KEY_CACHE_FEED_IDS)
                if (!rawFeed.isNullOrBlank()) {
                    feedIds = storageJson.decodeFromString<List<String>>(rawFeed)
                }
            } catch (_: Exception) {
                feedIds = emptyList()
            }
        }
    }

    private fun persistProteinsCacheLocked() {
        try {
            val favoriteSet = settingsStore?.favoriteIds?.value ?: emptySet()
            val feedSet = feedIds.map { it.uppercase() }.toSet()

            val pinned = mutableMapOf<String, CachedProteinDto>()
            val others = mutableListOf<Pair<String, CachedProteinDto>>()

            for ((key, protein) in cache) {
                val upper = key.uppercase()
                val dto = protein.toCachedDto()
                if (upper in favoriteSet || upper in feedSet) {
                    pinned[upper] = dto
                } else {
                    others += upper to dto
                }
            }

            val retained = LinkedHashMap<String, CachedProteinDto>(pinned)
            for ((k, v) in others.takeLast(MAX_CACHED_NON_FAVORITES)) {
                retained[k] = v
            }

            keyValueStore.putString(KEY_CACHE_PROTEINS, storageJson.encodeToString(retained))
        } catch (_: Exception) {
        }
    }

    private fun persistFeedIdsLocked(ids: List<String>) {
        try {
            keyValueStore.putString(KEY_CACHE_FEED_IDS, storageJson.encodeToString(ids))
        } catch (_: Exception) {
        }
    }

    private suspend fun fetchEntry(entryId: String): Protein? {
        return try {
            val entryDto = httpClient.get("$dataApiUrl/entry/$entryId").body<RcsbEntryDto>()
            mapToProtein(entryDto)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun buildSearchQueryJson(query: String?, page: Int, pageSize: Int): String {
        return if (query.isNullOrBlank()) {
            if (page == 0) {
                val idsJson = DEFAULT_ENTRY_IDS.joinToString(separator = "\", \"", prefix = "[\"", postfix = "\"]")
                """{"query":{"type":"terminal","service":"text","parameters":{"attribute":"rcsb_entry_container_identifiers.entry_id","operator":"in","value":$idsJson}},"return_type":"entry"}"""
            } else {
                val start = DEFAULT_ENTRY_IDS.size + (page - 1) * pageSize
                """{"query":{"type":"terminal","service":"text","parameters":{"attribute":"rcsb_entry_info.selected_polymer_entity_types","operator":"exact_match","value":"Protein (only)"}},"return_type":"entry","request_options":{"paginate":{"start":$start,"rows":$pageSize},"sort":[{"sort_by":"rcsb_accession_info.initial_release_date","direction":"desc"}]}}"""
            }
        } else if (PDB_ID_REGEX.matches(query)) {
            """{"query":{"type":"terminal","service":"text","parameters":{"attribute":"rcsb_entry_container_identifiers.entry_id","operator":"exact_match","value":"${query.uppercase()}"}},"return_type":"entry"}"""
        } else {
            val start = page * pageSize
            val escaped = query.replace("\\", "\\\\").replace("\"", "\\\"")
            """{"query":{"type":"terminal","service":"full_text","parameters":{"value":"$escaped"}},"return_type":"entry","request_options":{"paginate":{"start":$start,"rows":$pageSize}}}"""
        }
    }
}
