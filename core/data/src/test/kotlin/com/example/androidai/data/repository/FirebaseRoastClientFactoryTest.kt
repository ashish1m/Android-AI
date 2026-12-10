package com.example.androidai.data.repository

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.service.Style
import com.example.androidai.fakes.TestCoroutineDispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

class FirebaseRoastClientFactoryTest {

    private lateinit var dispatchers: TestCoroutineDispatchers
    private val requestedStyles = mutableListOf<Style>()
    private var chunksToEmit = listOf<String?>()
    private var streamError: Throwable? = null
    private lateinit var factory: FirebaseRoastClientFactory

    @Before
    fun setup() {
        dispatchers = TestCoroutineDispatchers()
        requestedStyles.clear()
        streamError = null
        factory = FirebaseRoastClientFactory(
            rawModelFactory = RawRoastModelFactory { style ->
                requestedStyles.add(style)
                RawRoastModel {
                    flow {
                        chunksToEmit.forEach { emit(it) }
                        streamError?.let { throw it }
                    }
                }
            },
            dispatchers = dispatchers,
        )
    }

    @Test
    fun `create requests model for given style, filters chunks, and maps stream errors`() =
        runTest(dispatchers.testDispatcher) {
            chunksToEmit = listOf(null, "", "Roast: Too", null, " many bangs.", "")
            streamError = IOException("Connection lost")

            val client = factory.create(Style.EXAMPLES)

            assertEquals(listOf(Style.EXAMPLES), requestedStyles)
            client.generateContentStream("val x = a!!").test {
                assertEquals(DomainResult.Success("Roast: Too"), awaitItem())
                assertEquals(DomainResult.Success(" many bangs."), awaitItem())
                assertEquals(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")), awaitItem())
                awaitComplete()
            }
        }
}
