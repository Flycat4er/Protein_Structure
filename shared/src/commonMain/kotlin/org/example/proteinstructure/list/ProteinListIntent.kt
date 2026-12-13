package org.example.proteinstructure.list

sealed interface ProteinListIntent {
    data class CardClicked(val id: String) : ProteinListIntent
    data class QueryChanged(val value: String) : ProteinListIntent
    data class ToggleFavorite(val id: String) : ProteinListIntent
    data class SetFavoritesOnly(val enabled: Boolean) : ProteinListIntent
    data object LoadMore : ProteinListIntent
    data object Retry : ProteinListIntent
}
