package com.example.androidai.domain.model

sealed interface SummaryStreamEvent {
    data class Source(val label: String) : SummaryStreamEvent
    data class Piece(val text: String) : SummaryStreamEvent
    data object Reset : SummaryStreamEvent
}
