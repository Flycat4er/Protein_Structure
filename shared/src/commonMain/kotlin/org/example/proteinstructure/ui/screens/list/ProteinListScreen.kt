package org.example.proteinstructure.ui.screens.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.example.proteinstructure.list.ProteinListIntent
import org.example.proteinstructure.list.ProteinListState
import org.example.proteinstructure.resources.Res
import org.example.proteinstructure.resources.action_refresh
import org.example.proteinstructure.resources.action_retry
import org.example.proteinstructure.resources.empty_favorites_desc
import org.example.proteinstructure.resources.empty_favorites_title
import org.example.proteinstructure.resources.empty_search_desc
import org.example.proteinstructure.resources.empty_search_title
import org.example.proteinstructure.resources.error_loading_desc
import org.example.proteinstructure.resources.error_loading_title
import org.example.proteinstructure.resources.filter_all
import org.example.proteinstructure.resources.filter_favorites
import org.example.proteinstructure.resources.ic_favorite
import org.example.proteinstructure.resources.ic_offline
import org.example.proteinstructure.resources.offline_banner
import org.example.proteinstructure.resources.search_hint
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProteinListScreen(
    state: ProteinListState,
    onIntent: (ProteinListIntent) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 1,
    selectedId: String? = null,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = state.query,
            onValueChange = { onIntent(ProteinListIntent.QueryChanged(it)) },
            label = { Text(stringResource(Res.string.search_hint)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !state.favoritesOnly,
                onClick = { onIntent(ProteinListIntent.SetFavoritesOnly(false)) },
                label = { Text(stringResource(Res.string.filter_all)) },
            )
            FilterChip(
                selected = state.favoritesOnly,
                onClick = { onIntent(ProteinListIntent.SetFavoritesOnly(true)) },
                label = { Text(stringResource(Res.string.filter_favorites, state.favoriteCount.toString())) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_favorite),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }

        if (state.isOfflineData && !state.favoritesOnly) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_offline),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.offline_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    TextButton(onClick = { onIntent(ProteinListIntent.Retry) }) {
                        Text(stringResource(Res.string.action_refresh))
                    }
                }
            }
        }

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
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
                        Button(onClick = { onIntent(ProteinListIntent.Retry) }) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                }
            }

            state.items.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(
                                if (state.favoritesOnly) Res.string.empty_favorites_title else Res.string.empty_search_title,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (state.favoritesOnly) Res.string.empty_favorites_desc else Res.string.empty_search_desc,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns.coerceAtLeast(1)),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { protein ->
                        ProteinCard(
                            protein = protein,
                            isSelected = selectedId != null && selectedId.equals(protein.id, ignoreCase = true),
                            onToggleFavorite = { onIntent(ProteinListIntent.ToggleFavorite(protein.id)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onIntent(ProteinListIntent.CardClicked(protein.id)) },
                        )
                    }

                    if (state.canLoadMore) {
                        item(
                            key = "load_more_footer",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            LaunchedEffect(state.items.size) {
                                onIntent(ProteinListIntent.LoadMore)
                            }
                            if (state.isLoadingMore) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
