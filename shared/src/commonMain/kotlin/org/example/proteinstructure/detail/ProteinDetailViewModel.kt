package org.example.proteinstructure.detail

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
import org.example.proteinstructure.ui.model.toDetailUi
import org.example.proteinstructure.ui.navigation.Navigator

class ProteinDetailViewModel(
    private val proteinId: String,
    private val navigator: Navigator,
    private val repository: ProteinRepository = ProteinRepositoryImpl(),
    private val settingsStore: AppSettingsStore = AppSettingsStore(InMemoryKeyValueStore()),
) : ViewModel() {

    private val _state = MutableStateFlow(ProteinDetailState(isLoading = true))
    val state: StateFlow<ProteinDetailState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        observeFavorites()
        loadDetails()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            settingsStore.favoriteIds.collect { favIds ->
                _state.update { current ->
                    val currentProtein = current.protein ?: return@update current
                    current.copy(
                        protein = currentProtein.copy(
                            isFavorite = currentProtein.id.uppercase() in favIds,
                            related = currentProtein.related.map { rel ->
                                rel.copy(isFavorite = rel.id.uppercase() in favIds)
                            },
                        ),
                    )
                }
            }
        }
    }

    private fun loadDetails() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val protein = repository.getProtein(proteinId)
                val related = repository.getRelatedProteins(proteinId)
                val favIds = settingsStore.favoriteIds.value
                val ui = withContext(Dispatchers.Default) {
                    protein.toDetailUi(related, favIds)
                }
                _state.update {
                    it.copy(
                        protein = ui,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to load protein details",
                    )
                }
            }
        }
    }

    fun onIntent(intent: ProteinDetailIntent) {
        when (intent) {
            is ProteinDetailIntent.RelatedProteinClicked -> navigator.addToBackStack(Screen.Detail(intent.id))
            is ProteinDetailIntent.ToggleFavorite -> settingsStore.toggleFavorite(proteinId)
            is ProteinDetailIntent.Retry -> loadDetails()
        }
    }
}
