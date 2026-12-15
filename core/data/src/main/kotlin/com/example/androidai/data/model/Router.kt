package com.example.androidai.data.model

import com.google.mlkit.genai.common.GenAiException

sealed interface Route {
    data object OnDevice : Route
    data class Cloud(val why: String) : Route
    data class Blocked(val why: String) : Route
}

fun estimateTokens(text: String) = text.length / 4

fun chooseRoute(
    text: String,
    nanoReady: Boolean,
    cloudAllowed: Boolean,
): Route {
    if (text.length < 400) {
        return Route.Blocked("Too short. Paste more text.")
    }
    val why = when {
        !nanoReady -> "No Gemini Nano on this phone"
        estimateTokens(text) > 3_500 ->
            "Too long for on-device"

        else -> return Route.OnDevice
    }
    return if (cloudAllowed) Route.Cloud(why)
    else Route.Blocked("$why, and the cloud is off.")
}

sealed interface Event {
    data class Source(val label: String) : Event
    data class Piece(val text: String) : Event
    data object Reset : Event
}

fun fallbackReason(e: GenAiException): String? = when (e.errorCode) {
    GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED ->
        null

    GenAiException.ErrorCode.BUSY ->
        "Gemini Nano was busy"

    GenAiException.ErrorCode
        .PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
        "On-device quota used up"

    GenAiException.ErrorCode.REQUEST_TOO_LARGE ->
        "Too long for on-device"

    else -> "On-device error ${e.errorCode}"
}