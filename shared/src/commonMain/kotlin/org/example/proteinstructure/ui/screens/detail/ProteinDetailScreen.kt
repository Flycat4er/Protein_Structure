package org.example.proteinstructure.ui.screens.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.example.proteinstructure.detail.ProteinDetailIntent
import org.example.proteinstructure.detail.ProteinDetailState
import org.example.proteinstructure.resources.Res
import org.example.proteinstructure.resources.action_add_favorite
import org.example.proteinstructure.resources.action_remove_favorite
import org.example.proteinstructure.resources.action_retry
import org.example.proteinstructure.resources.error_loading_desc
import org.example.proteinstructure.resources.error_loading_title
import org.example.proteinstructure.resources.ic_favorite
import org.example.proteinstructure.resources.ic_favorite_border
import org.example.proteinstructure.resources.label_classification
import org.example.proteinstructure.resources.label_organism
import org.example.proteinstructure.resources.label_pdb_id
import org.example.proteinstructure.resources.label_release_date
import org.example.proteinstructure.resources.label_residues
import org.example.proteinstructure.resources.label_resolution
import org.example.proteinstructure.resources.label_weight
import org.example.proteinstructure.resources.residues_format
import org.example.proteinstructure.resources.resolution_format
import org.example.proteinstructure.resources.resolution_na
import org.example.proteinstructure.resources.section_authors
import org.example.proteinstructure.resources.section_general
import org.example.proteinstructure.resources.section_related
import org.example.proteinstructure.resources.section_structure
import org.example.proteinstructure.resources.weight_format
import org.example.proteinstructure.ui.components.FactItem
import org.example.proteinstructure.ui.components.MethodBadge
import org.example.proteinstructure.ui.components.ResolutionBadge
import org.example.proteinstructure.ui.components.SectionHeader
import org.example.proteinstructure.ui.model.ProteinDetailUi
import org.example.proteinstructure.ui.screens.list.ProteinCard
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProteinDetailScreen(
    state: ProteinDetailState,
    onIntent: (ProteinDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 1,
) {
    when {
        state.isLoading -> {
            Box(
                modifier = modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        state.errorMessage != null -> {
            Box(
                modifier = modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.error_loading_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.error_loading_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { onIntent(ProteinDetailIntent.Retry) }) {
                        Text(stringResource(Res.string.action_retry))
                    }
                }
            }
        }

        state.protein != null -> {
            val protein = state.protein
            Column(
                modifier = modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = protein.id,
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ResolutionBadge(resolution = protein.resolution)
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { onIntent(ProteinDetailIntent.ToggleFavorite) }) {
                            Icon(
                                painter = painterResource(
                                    if (protein.isFavorite) Res.drawable.ic_favorite else Res.drawable.ic_favorite_border,
                                ),
                                contentDescription = stringResource(
                                    if (protein.isFavorite) Res.string.action_remove_favorite else Res.string.action_add_favorite,
                                ),
                                tint = if (protein.isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = protein.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = protein.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(12.dp))
                MethodBadge(method = protein.method)

                if (columns >= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        GeneralInfoSection(
                            protein = protein,
                            modifier = Modifier.weight(1f),
                        )
                        StructureParamsSection(
                            protein = protein,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    GeneralInfoSection(protein = protein)
                    StructureParamsSection(protein = protein)
                }

                if (protein.authors.isNotEmpty() || protein.citationTitle != null) {
                    SectionHeader(title = stringResource(Res.string.section_authors))
                    if (protein.authors.isNotEmpty()) {
                        Text(
                            text = protein.authors.joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (protein.citationTitle != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "«${protein.citationTitle}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                if (protein.related.isNotEmpty()) {
                    SectionHeader(title = stringResource(Res.string.section_related))
                    val effectiveCols = columns.coerceAtLeast(1)
                    if (effectiveCols == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            protein.related.forEach { relatedItem ->
                                ProteinCard(
                                    protein = relatedItem,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onIntent(ProteinDetailIntent.RelatedProteinClicked(relatedItem.id))
                                        },
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            protein.related.chunked(effectiveCols).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEach { relatedItem ->
                                        ProteinCard(
                                            protein = relatedItem,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onIntent(ProteinDetailIntent.RelatedProteinClicked(relatedItem.id))
                                                },
                                        )
                                    }
                                    repeat(effectiveCols - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralInfoSection(
    protein: ProteinDetailUi,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(title = stringResource(Res.string.section_general))
        FactItem(label = stringResource(Res.string.label_pdb_id), value = protein.id)
        FactItem(label = stringResource(Res.string.label_organism), value = protein.organism)
        FactItem(label = stringResource(Res.string.label_classification), value = protein.classification)
        FactItem(label = stringResource(Res.string.label_release_date), value = protein.releaseDate)
    }
}

@Composable
private fun StructureParamsSection(
    protein: ProteinDetailUi,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(title = stringResource(Res.string.section_structure))
        FactItem(
            label = stringResource(Res.string.label_resolution),
            value = if (protein.resolution != null) {
                stringResource(Res.string.resolution_format, protein.resolution.toString())
            } else {
                stringResource(Res.string.resolution_na)
            },
        )
        FactItem(
            label = stringResource(Res.string.label_weight),
            value = stringResource(Res.string.weight_format, protein.molecularWeightKDa.toString()),
        )
        FactItem(
            label = stringResource(Res.string.label_residues),
            value = stringResource(Res.string.residues_format, protein.monomerCount.toString()),
        )
    }
}
