package org.example.proteinstructure.ui.screens.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.example.proteinstructure.resources.Res
import org.example.proteinstructure.resources.action_add_favorite
import org.example.proteinstructure.resources.action_remove_favorite
import org.example.proteinstructure.resources.ic_favorite
import org.example.proteinstructure.resources.ic_favorite_border
import org.example.proteinstructure.resources.residues_format
import org.example.proteinstructure.resources.weight_format
import org.example.proteinstructure.ui.components.CardSurface
import org.example.proteinstructure.ui.components.MethodBadge
import org.example.proteinstructure.ui.components.ResolutionBadge
import org.example.proteinstructure.ui.model.ProteinCardUi
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProteinCard(
    protein: ProteinCardUi,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val border = if (isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    CardSurface(
        modifier = modifier,
        containerColor = containerColor,
        border = border,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = protein.id,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ResolutionBadge(resolution = protein.resolution)
                    if (onToggleFavorite != null) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(32.dp),
                        ) {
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
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = protein.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = protein.organism,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MethodBadge(method = protein.method)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(Res.string.weight_format, protein.molecularWeightKDa.toString())} • ${stringResource(Res.string.residues_format, protein.monomerCount.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
