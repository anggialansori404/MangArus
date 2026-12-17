package net.mangdev.mangarus.ui

import net.mangdev.mangarus.usage.UsageSnapshot

sealed interface UsageUiState {
    data object Loading : UsageUiState
    data object NoPermission : UsageUiState
    data class Loaded(val snapshot: UsageSnapshot) : UsageUiState
    data class Error(val message: String) : UsageUiState
}
