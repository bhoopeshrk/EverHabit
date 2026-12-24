package dev.everhabit.feature.insights

import dev.everhabit.domain.model.InsightsOverview

sealed interface InsightsUiState {

    data object Loading : InsightsUiState

    data class Error(val message: String) : InsightsUiState

    data class Content(val overview: InsightsOverview) : InsightsUiState
}
