package com.winlator.cmod.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState

@Composable
internal fun LibraryRootWithoutEmptyDescription(
    items: List<LibraryItem>,
    grid: Boolean,
    selectedShortcutPath: MutableState<String?>,
    callbacks: LibraryCallbacks,
    showAddGames: MutableState<Boolean>
) {
    LibraryRoot(items, grid, selectedShortcutPath, callbacks, showAddGames)
}
