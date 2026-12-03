package org.example.proteinstructure.data.dto

import kotlinx.serialization.Serializable
import org.example.proteinstructure.domain.Protein
import org.example.proteinstructure.domain.ProteinMethod

@Serializable
data class CachedProteinDto(
    val id: String,
    val shortName: String,
    val title: String,
    val organism: String,
    val classification: String,
    val method: String,
    val resolution: Double? = null,
    val polymerComposition: String,
    val monomerCount: Int,
    val molecularWeightKDa: Double,
    val releaseDate: String,
    val authors: List<String> = emptyList(),
    val citationTitle: String? = null,
    val relatedIds: List<String> = emptyList(),
)

fun Protein.toCachedDto(): CachedProteinDto = CachedProteinDto(
    id = id,
    shortName = shortName,
    title = title,
    organism = organism,
    classification = classification,
    method = method.name,
    resolution = resolution,
    polymerComposition = polymerComposition,
    monomerCount = monomerCount,
    molecularWeightKDa = molecularWeightKDa,
    releaseDate = releaseDate,
    authors = authors,
    citationTitle = citationTitle,
    relatedIds = relatedIds,
)

fun CachedProteinDto.toDomain(): Protein {
    val parsedMethod = ProteinMethod.entries.firstOrNull { it.name == method }
        ?: ProteinMethod.fromRaw(method)
    return Protein(
        id = id,
        shortName = shortName,
        title = title,
        organism = organism,
        classification = classification,
        method = parsedMethod,
        resolution = resolution,
        polymerComposition = polymerComposition,
        monomerCount = monomerCount,
        molecularWeightKDa = molecularWeightKDa,
        releaseDate = releaseDate,
        authors = authors,
        citationTitle = citationTitle,
        relatedIds = relatedIds,
    )
}
