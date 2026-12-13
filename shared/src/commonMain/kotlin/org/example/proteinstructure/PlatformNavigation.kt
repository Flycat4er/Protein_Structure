package org.example.proteinstructure

internal fun parseRouteHash(hash: String): Screen {
    val cleaned = hash.trim().removePrefix("#").trimStart('/')
    if (cleaned.startsWith("protein/")) {
        val id = cleaned.removePrefix("protein/").trim()
        if (id.isNotBlank()) {
            return Screen.Detail(id)
        }
    }
    return Screen.List
}

internal fun formatRouteHash(screen: Screen): String = when (screen) {
    is Screen.List -> "#/"
    is Screen.Detail -> "#/protein/${screen.id}"
}

expect fun readInitialScreen(): Screen

expect fun syncBrowserRoute(screen: Screen)

expect fun subscribeBrowserRouteChange(onScreenChanged: (Screen) -> Unit): () -> Unit
