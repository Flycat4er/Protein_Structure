package org.example.proteinstructure.data.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AppSettingsStore(
    private val store: KeyValueStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val _favoriteIds = MutableStateFlow(loadFavoriteIds())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    fun isDarkTheme(): Boolean {
        return try {
            store.getString(KEY_DARK_THEME)?.toBooleanStrictOrNull() ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        store.putString(KEY_DARK_THEME, enabled.toString())
    }

    fun getLanguage(defaultLanguage: String): String {
        return try {
            store.getString(KEY_LANGUAGE)
                ?.takeIf { it == "ru" || it == "en" }
                ?: defaultLanguage
        } catch (_: Exception) {
            defaultLanguage
        }
    }

    fun setLanguage(language: String) {
        store.putString(KEY_LANGUAGE, language)
    }

    fun getLastQuery(): String {
        return try {
            store.getString(KEY_LAST_QUERY) ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun setLastQuery(query: String) {
        store.putString(KEY_LAST_QUERY, query)
    }

    fun isFavoritesOnly(): Boolean {
        return try {
            store.getString(KEY_FAVORITES_ONLY)?.toBooleanStrictOrNull() ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun setFavoritesOnly(enabled: Boolean) {
        store.putString(KEY_FAVORITES_ONLY, enabled.toString())
    }

    fun toggleFavorite(id: String) {
        val normalized = id.uppercase()
        _favoriteIds.update { current ->
            val updated = if (normalized in current) current - normalized else current + normalized
            saveFavoriteIds(updated)
            updated
        }
    }

    fun isFavorite(id: String): Boolean = id.uppercase() in _favoriteIds.value

    private fun loadFavoriteIds(): Set<String> {
        return try {
            val raw = store.getString(KEY_FAVORITE_IDS) ?: return emptySet()
            json.decodeFromString<List<String>>(raw).map { it.uppercase() }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun saveFavoriteIds(ids: Set<String>) {
        try {
            store.putString(KEY_FAVORITE_IDS, json.encodeToString(ids.toList()))
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val KEY_DARK_THEME = "pref_dark_theme"
        private const val KEY_LANGUAGE = "pref_language"
        private const val KEY_LAST_QUERY = "pref_last_query"
        private const val KEY_FAVORITES_ONLY = "pref_favorites_only"
        private const val KEY_FAVORITE_IDS = "pref_favorite_ids"
    }
}
