package org.example.proteinstructure.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.example.proteinstructure.Screen

class Navigator(
    initialScreen: Screen = Screen.List,
) {
    private val initialStack: List<Screen> = when (initialScreen) {
        Screen.List -> listOf(Screen.List)
        is Screen.Detail -> listOf(Screen.List, initialScreen)
    }

    private val _navStack: MutableStateFlow<List<Screen>> = MutableStateFlow(initialStack)
    val navStack = _navStack.asStateFlow()

    fun addToBackStack(screen: Screen) {
        _navStack.update { current ->
            if (current.lastOrNull() == screen) current else current + screen
        }
    }

    fun openFromList(screen: Screen.Detail) {
        _navStack.update { listOf(Screen.List, screen) }
    }

    fun syncFromExternal(screen: Screen) {
        _navStack.update { current ->
            if (current.lastOrNull() == screen) {
                current
            } else {
                when (screen) {
                    Screen.List -> listOf(Screen.List)
                    is Screen.Detail -> {
                        val existingIndex = current.indexOfLast { it == screen }
                        if (existingIndex >= 0) {
                            current.subList(0, existingIndex + 1)
                        } else {
                            listOf(Screen.List, screen)
                        }
                    }
                }
            }
        }
    }

    fun back() {
        _navStack.update { currentStack ->
            if (currentStack.size > 1) {
                currentStack.dropLast(1)
            } else {
                currentStack
            }
        }
    }
}
