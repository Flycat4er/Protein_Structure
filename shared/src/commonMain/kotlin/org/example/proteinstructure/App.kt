package org.example.proteinstructure

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.proteinstructure.resources.Res
import org.example.proteinstructure.resources.action_toggle_theme
import org.example.proteinstructure.resources.ic_theme
import org.example.proteinstructure.ui.AppTheme
import org.example.proteinstructure.ui.components.AppScaffold
import org.example.proteinstructure.ui.navigation.AppNavDisplay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun App() {
    val session: AppSessionViewModel = viewModel(factory = AppSessionViewModel.Factory)
    val darkTheme by session.darkTheme.collectAsStateWithLifecycle()
    val currentLanguage by session.language.collectAsStateWithLifecycle()

    val navStack by session.navigator.navStack.collectAsStateWithLifecycle()
    val backNavigationIsAvailable by remember { derivedStateOf { navStack.size > 1 } }

    LaunchedEffect(navStack) {
        syncBrowserRoute(navStack.lastOrNull() ?: Screen.List)
    }

    DisposableEffect(session.navigator) {
        val dispose = subscribeBrowserRouteChange { externalScreen ->
            session.navigator.syncFromExternal(externalScreen)
        }
        onDispose { dispose() }
    }

    AppTheme(darkTheme = darkTheme) {
        key(currentLanguage) {
            AppScaffold(
                onBack = session.navigator::back.takeIf { backNavigationIsAvailable },
                actions = {
                    TextButton(onClick = session::toggleLanguage) {
                        Text(
                            text = if (currentLanguage == "ru") "EN" else "RU",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = session::toggleDarkTheme) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_theme),
                            contentDescription = stringResource(Res.string.action_toggle_theme),
                        )
                    }
                },
            ) { modifier ->
                AppNavDisplay(
                    modifier = modifier,
                    navigator = session.navigator,
                    listViewModelFactory = session.listViewModelFactory,
                    detailViewModelFactory = session.detailViewModelFactory,
                )
            }
        }
    }
}
