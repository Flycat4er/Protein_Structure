package org.example.proteinstructure.data.export

import org.example.proteinstructure.domain.Protein

/**
 * CSV с избранными структурами: данные как в API, без перевода.
 *
 * Файл читают таблицы, а не пользователь интерфейса, поэтому заголовки
 * и названия методов оставлены на английском.
 */
fun buildFavoritesCsv(proteins: List<Protein>): String {
    val header = listOf(
        "pdb_id",
        "name",
        "organism",
        "classification",
        "method",
        "resolution_a",
        "molecular_weight_kda",
        "monomer_count",
        "release_date",
    )

    return buildString {
        appendLine(header.joinToString(","))
        for (protein in proteins) {
            appendLine(
                listOf(
                    protein.id,
                    protein.shortName,
                    protein.organism,
                    protein.classification,
                    protein.method.rawName,
                    protein.resolution?.toString() ?: "",
                    protein.molecularWeightKDa.toString(),
                    protein.monomerCount.toString(),
                    protein.releaseDate,
                ).joinToString(",") { escapeCsv(it) },
            )
        }
    }
}

private fun escapeCsv(value: String): String {
    val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    if (!needsQuotes) return value

    return buildString {
        append('"')
        for (ch in value) {
            if (ch == '"') append('"')
            append(ch)
        }
        append('"')
    }
}
