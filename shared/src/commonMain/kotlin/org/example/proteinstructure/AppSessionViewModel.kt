package org.example.proteinstructure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.example.proteinstructure.data.ProteinRepositoryImpl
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
