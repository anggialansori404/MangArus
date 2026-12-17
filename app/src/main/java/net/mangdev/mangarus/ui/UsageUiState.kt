package net.mangdev.mangarus.ui

import androidx.compose.runtime.Immutable
import net.mangdev.mangarus.usage.UsageSnapshot

@Immutable
sealed interface UsageUiState {
    data object Loading : UsageUiState
    data object NoPermission : UsageUiState

    @Immutable
    data class Loaded(val snapshot: UsageSnapshot) : UsageUiState

    @Immutable
    data class Error(val message: String) : UsageUiState
}
