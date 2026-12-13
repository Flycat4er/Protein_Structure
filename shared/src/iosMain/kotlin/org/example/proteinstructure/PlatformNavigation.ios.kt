package org.example.proteinstructure

actual fun readInitialScreen(): Screen = Screen.List

actual fun syncBrowserRoute(screen: Screen) {}

actual fun subscribeBrowserRouteChange(onScreenChanged: (Screen) -> Unit): () -> Unit = {}
