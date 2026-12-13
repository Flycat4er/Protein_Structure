package org.example.proteinstructure.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.example.proteinstructure.Screen
import org.example.proteinstructure.data.ProteinRepositoryImpl
import org.example.proteinstructure.data.storage.AppSettingsStore
import org.example.proteinstructure.data.storage.InMemoryKeyValueStore
import org.example.proteinstructure.domain.ProteinRepository
import org.example.proteinstructure.ui.model.toCardsUi
import org.example.proteinstructure.ui.navigation.Navigator

class ProteinListViewModel(
    private val navigator: Navigator,
    private val repository: ProteinRepository = ProteinRepositoryImpl(),
    private val settingsStore: AppSettingsStore = AppSettingsStore(InMemoryKeyValueStore()),
) : ViewModel() {

    private val initialQuery = settingsStore.getLastQuery()
    private val initialFavoritesOnly = settingsStore.isFavoritesOnly()

    private val _state = MutableStateFlow(
        ProteinListState(
            query = initialQuery,
            favoritesOnly = initialFavoritesOnly,
            favoriteCount = settingsStore.favoriteIds.value.size,
            isLoading = true,
        )
    )
    val state: StateFlow<ProteinListState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentPage = 0
    private val pageSize = 20

    init {
        observeFavorites()
        loadInitialOrSearch(query = initialQuery, favoritesOnly = initialFavoritesOnly)
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            settingsStore.favoriteIds.collect { favIds ->
                _state.update { current ->
                    current.copy(
                        favoriteCount = favIds.size,
                        items = if (current.favoritesOnly) {
                            current.items
                                .filter { it.id.uppercase() in favIds }
                                .map { it.copy(isFavorite = true) }
                        } else {
                            current.items.map { it.copy(isFavorite = it.id.uppercase() in favIds) }
                        },
                    )
                }
            }
        }
    }

    private fun loadInitialOrSearch(query: String?, favoritesOnly: Boolean) {
        if (favoritesOnly) {
            loadFavorites(query)
        } else {
            search(query)
        }
    }

    private fun loadFavorites(filter: String?) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        searchJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    isLoadingMore = false,
                    isOfflineData = false,
                    errorMessage = null,
                    canLoadMore = false,
                )
            }
            try {
                val favIds = settingsStore.favoriteIds.value
                val proteins = repository.getCachedProteinsByIds(favIds, filter)
                val cards = withContext(Dispatchers.Default) {
                    proteins.toCardsUi(favIds)
                }
                _state.update {
                    it.copy(
                        items = cards,
                        isLoading = false,
                        isOfflineData = false,
                        errorMessage = null,
                        canLoadMore = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to load favorites",
                    )
                }
            }
        }
    }

    private fun search(filter: String?) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentPage = 0
        searchJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    canLoadMore = true,
                )
            }
            try {
                val page = repository.getProteins(filter, page = 0, pageSize = pageSize)
                val favIds = settingsStore.favoriteIds.value
                val cards = withContext(Dispatchers.Default) {
                    page.items.toCardsUi(favIds)
                }
                _state.update {
                    it.copy(
                        items = cards,
                        isLoading = false,
                        isOfflineData = page.isFromCache,
                        errorMessage = null,
                        canLoadMore = !page.isFromCache && page.items.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isOfflineData = false,
                        errorMessage = e.message ?: "Failed to load proteins",
                    )
                }
            }
        }
    }

    private fun loadMore() {
        val currentState = _state.value
        if (currentState.favoritesOnly || currentState.isLoading || currentState.isLoadingMore || !currentState.canLoadMore) {
            return
        }

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            val nextPage = currentPage + 1
            try {
                val page = repository.getProteins(currentState.query, page = nextPage, pageSize = pageSize)
                val favIds = settingsStore.favoriteIds.value

                val updatedItems = withContext(Dispatchers.Default) {
                    val newCards = page.items.toCardsUi(favIds)
                    val existingIds = currentState.items.map { it.id }.toSet()
                    currentState.items + newCards.filter { it.id !in existingIds }
                }

                currentPage = nextPage
                _state.update {
                    it.copy(
                        items = updatedItems,
                        isLoadingMore = false,
                        isOfflineData = page.isFromCache,
                        canLoadMore = !page.isFromCache && page.items.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update {
                    it.copy(isLoadingMore = false)
                }
            }
        }
    }

    fun onIntent(intent: ProteinListIntent) {
        when (intent) {
            is ProteinListIntent.CardClicked -> navigator.openFromList(Screen.Detail(intent.id))
            is ProteinListIntent.QueryChanged -> {
                settingsStore.setLastQuery(intent.value)
                _state.update { it.copy(query = intent.value) }
                loadInitialOrSearch(query = intent.value, favoritesOnly = _state.value.favoritesOnly)
            }
            is ProteinListIntent.ToggleFavorite -> settingsStore.toggleFavorite(intent.id)
            is ProteinListIntent.SetFavoritesOnly -> {
                if (_state.value.favoritesOnly != intent.enabled) {
                    settingsStore.setFavoritesOnly(intent.enabled)
                    _state.update { it.copy(favoritesOnly = intent.enabled) }
                    loadInitialOrSearch(query = _state.value.query, favoritesOnly = intent.enabled)
                }
            }
            is ProteinListIntent.LoadMore -> loadMore()
            is ProteinListIntent.Retry -> {
                loadInitialOrSearch(query = _state.value.query, favoritesOnly = _state.value.favoritesOnly)
            }
        }
    }
}
