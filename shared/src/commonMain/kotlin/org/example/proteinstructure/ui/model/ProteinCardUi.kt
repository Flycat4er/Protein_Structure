package org.example.proteinstructure.ui.model

import androidx.compose.runtime.Immutable
import org.example.proteinstructure.domain.Protein
import org.example.proteinstructure.domain.ProteinMethod

@Immutable
data class ProteinCardUi(
    val id: String,
    val name: String,
    val organism: String,
    val classification: String,
    val method: ProteinMethod,
    val resolution: Double?,
    val molecularWeightKDa: Double,
    val monomerCount: Int,
    val isFavorite: Boolean = false,
)

fun Protein.toCardUi(favoriteIds: Set<String> = emptySet()): ProteinCardUi = ProteinCardUi(
    id = id,
    name = shortName,
    organism = organism,
    classification = classification,
    method = method,
    resolution = resolution,
    molecularWeightKDa = molecularWeightKDa,
    monomerCount = monomerCount,
    isFavorite = id.uppercase() in favoriteIds,
)

fun List<Protein>.toCardsUi(favoriteIds: Set<String> = emptySet()): List<ProteinCardUi> =
    map { it.toCardUi(favoriteIds) }
