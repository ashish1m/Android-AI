package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import kotlinx.coroutines.flow.Flow

class StreamCodeRoastUseCase(
    private val roastClientFactory: RoastClientFactory,
) {
    private val clientsByStyle = mutableMapOf<Style, RoastCodeClient>()

    operator fun invoke(style: Style, code: String): Flow<DomainResult<String>> {
        val client = clientsByStyle.getOrPut(style) { roastClientFactory.create(style) }
        return client.generateContentStream(code)
    }
}
