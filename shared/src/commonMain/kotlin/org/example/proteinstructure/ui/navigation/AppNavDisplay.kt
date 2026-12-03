package org.example.proteinstructure.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.example.proteinstructure.Screen
import org.example.proteinstructure.detail.ProteinDetailViewModel
import org.example.proteinstructure.detail.ProteinDetailViewModelFactory
import org.example.proteinstructure.list.ProteinListViewModel
import org.example.proteinstructure.list.ProteinListViewModelFactory
import org.example.proteinstructure.resources.Res
import org.example.proteinstructure.resources.detail_placeholder_desc
import org.example.proteinstructure.resources.detail_placeholder_title
import org.example.proteinstructure.ui.screens.detail.ProteinDetailScreen
import org.example.proteinstructure.ui.screens.list.ProteinListScreen
import org.jetbrains.compose.resources.stringResource

private const val TRANSITION_MS = 300
private val MEDIUM_WIDTH_DP = 600.dp
private val EXPANDED_WIDTH_DP = 840.dp

@Composable
fun AppNavDisplay(
    modifier: Modifier,
    navigator: Navigator,
    listViewModelFactory: ProteinListViewModelFactory,
    detailViewModelFactory: ProteinDetailViewModelFactory,
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()
    val listViewModel: ProteinListViewModel = viewModel(factory = listViewModelFactory)
    val listState by listViewModel.state.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= EXPANDED_WIDTH_DP
        val gridColumns = if (!isTwoPane && maxWidth >= MEDIUM_WIDTH_DP) 2 else 1

        if (isTwoPane) {
            val activeDetail = backStack.lastOrNull() as? Screen.Detail
            Row(modifier = Modifier.fillMaxSize()) {
                ProteinListScreen(
                    state = listState,
                    onIntent = listViewModel::onIntent,
                    columns = 1,
                    selectedId = activeDetail?.id,
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                ) {
                    val detailColumns = if (maxWidth >= 540.dp) 2 else 1
                    if (activeDetail != null) {
                        val detailViewModel: ProteinDetailViewModel = viewModel(
                            key = "detail-${activeDetail.id}",
                            factory = detailViewModelFactory,
                            extras = ProteinDetailViewModelFactory.extrasFor(activeDetail.id),
                        )
                        val detailState by detailViewModel.state.collectAsStateWithLifecycle()
                        ProteinDetailScreen(
                            state = detailState,
                            onIntent = detailViewModel::onIntent,
                            columns = detailColumns,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        DetailEmptyPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = navigator::back,
                transitionSpec = { slide(SlideDirection.Start) },
                popTransitionSpec = { slide(SlideDirection.End) },
                predictivePopTransitionSpec = { slide(SlideDirection.End) },
                entryProvider = entryProvider {
                    entry<Screen.List> {
                        ProteinListScreen(
                            state = listState,
                            onIntent = listViewModel::onIntent,
                            columns = gridColumns,
                        )
                    }
                    entry<Screen.Detail> { key ->
                        val viewModel: ProteinDetailViewModel = viewModel(
                            key = "detail-${key.id}",
                            factory = detailViewModelFactory,
                            extras = ProteinDetailViewModelFactory.extrasFor(key.id),
                        )
                        val state by viewModel.state.collectAsStateWithLifecycle()
                        ProteinDetailScreen(
                            state = state,
                            onIntent = viewModel::onIntent,
                            columns = gridColumns,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun DetailEmptyPlaceholder(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(Res.string.detail_placeholder_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.detail_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun AnimatedContentTransitionScope<*>.slide(
    direction: SlideDirection,
): ContentTransform =
    (slideIntoContainer(direction, tween(TRANSITION_MS)) + fadeIn(tween(TRANSITION_MS)))
        .togetherWith(
            slideOutOfContainer(direction, tween(TRANSITION_MS)) + fadeOut(tween(TRANSITION_MS)),
        )
