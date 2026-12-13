package org.example.proteinstructure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.proteinstructure.data.ProteinRepositoryImpl
import org.example.proteinstructure.data.export.ExportResult
import org.example.proteinstructure.data.export.FAVORITES_FILE_NAME
import org.example.proteinstructure.data.export.buildFavoritesCsv
import org.example.proteinstructure.data.export.exportTextFile
import org.example.proteinstructure.data.storage.AppSettingsStore
import org.example.proteinstructure.data.storage.createKeyValueStore
import org.example.proteinstructure.detail.ProteinDetailViewModelFactory
import org.example.proteinstructure.domain.ProteinRepository
import org.example.proteinstructure.list.ProteinListViewModelFactory
import org.example.proteinstructure.ui.navigation.Navigator

class AppSessionViewModel : ViewModel() {
    val keyValueStore = createKeyValueStore()
    val settingsStore = AppSettingsStore(keyValueStore)
    val repository: ProteinRepository = ProteinRepositoryImpl(
        keyValueStore = keyValueStore,
        settingsStore = settingsStore,
    )
    val navigator = Navigator(initialScreen = readInitialScreen())

    val listViewModelFactory = ProteinListViewModelFactory(navigator, repository, settingsStore)
    val detailViewModelFactory = ProteinDetailViewModelFactory(navigator, repository, settingsStore)

    private val _darkTheme = MutableStateFlow(settingsStore.isDarkTheme())
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _language = MutableStateFlow(initSavedLanguage())
    val language: StateFlow<String> = _language.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportResult = MutableStateFlow<ExportResult?>(null)
    val exportResult: StateFlow<ExportResult?> = _exportResult.asStateFlow()

    /**
     * Собирает CSV из избранных структур и отдаёт его платформе.
     *
     * Результат не переводится во ViewModel: тексты сообщений живут в
     * ресурсах, а сюда попадает только платформенно-нейтральный итог.
     */
    fun exportFavorites() {
        if (_isExporting.value) return
        _isExporting.value = true
        _exportResult.value = null

        viewModelScope.launch {
            try {
                val favoriteIds = settingsStore.favoriteIds.value.sorted()
                if (favoriteIds.isEmpty()) {
                    _exportResult.value = ExportResult.NoData
                    return@launch
                }

                val proteins = repository
                    .getCachedProteinsByIds(favoriteIds.toSet(), query = null)
                    .sortedBy { it.id }

                if (proteins.isEmpty()) {
                    _exportResult.value = ExportResult.NoData
                    return@launch
                }

                _exportResult.value = exportTextFile(
                    fileName = FAVORITES_FILE_NAME,
                    content = buildFavoritesCsv(proteins),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exportResult.value = ExportResult.Failed(e.message ?: "unknown error")
            } finally {
                _isExporting.value = false
            }
        }
    }

    /** Сообщение об экспорте уже показано — его можно забыть. */
    fun consumeExportResult() {
        _exportResult.value = null
    }

    private fun initSavedLanguage(): String {
        val defaultLang = if (getAppLocale().lowercase().startsWith("en")) "en" else "ru"
        val savedLang = settingsStore.getLanguage(defaultLang)
        setAppLocale(savedLang)
        return savedLang
    }

    fun toggleDarkTheme() {
        val next = !_darkTheme.value
        settingsStore.setDarkTheme(next)
        _darkTheme.value = next
    }

    fun toggleLanguage() {
        val next = if (_language.value == "ru") "en" else "ru"
        setAppLocale(next)
        settingsStore.setLanguage(next)
        _language.value = next
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
                return AppSessionViewModel() as T
            }
        }
    }
}
