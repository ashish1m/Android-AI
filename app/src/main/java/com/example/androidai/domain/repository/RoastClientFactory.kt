package com.example.androidai.domain.repository

import com.example.androidai.domain.service.Style
import kotlinx.coroutines.flow.Flow

fun interface RoastCodeClient {
    fun generateContentStream(code: String): Flow<String>
}

fun interface RoastClientFactory {
    fun create(style: Style): RoastCodeClient
}
