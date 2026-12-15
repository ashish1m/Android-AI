package com.example.androidai.domain.model

sealed interface SummaryRoute {
    data object OnDevice : SummaryRoute
    data class Cloud(val reason: String) : SummaryRoute
    data class Blocked(val reason: String) : SummaryRoute
}
