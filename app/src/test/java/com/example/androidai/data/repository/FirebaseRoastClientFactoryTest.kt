package com.example.androidai.data.repository

import app.cash.turbine.test
import com.example.androidai.domain.service.Style
import com.example.androidai.fakes.TestCoroutineDispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class FirebaseRoastClientFactoryTest {

    private lateinit var dispatchers: TestCoroutineDispatchers
    private val requestedStyles = mutableListOf<Style>()
    private var chunksToEmit = listOf<String?>()
    private lateinit var factory: FirebaseRoastClientFactory

    @Before
    fun setup() {
        dispatchers = TestCoroutineDispatchers()
        requestedStyles.clear()
        factory = FirebaseRoastClientFactory(
            rawModelFactory = RawRoastModelFactory { style ->
                requestedStyles.add(style)
                RawRoastModel { flowOf(*chunksToEmit.toTypedArray()) }
            },
            dispatchers = dispatchers,
        )
    }

    @Test
    fun `create requests model for given style and filters null or empty chunks`() =
        runTest(dispatchers.testDispatcher) {
            chunksToEmit = listOf(null, "", "Roast: Too", null, " many bangs.", "")

            val client = factory.create(Style.EXAMPLES)

            assertEquals(listOf(Style.EXAMPLES), requestedStyles)
            client.generateContentStream("val x = a!!").test {
                assertEquals("Roast: Too", awaitItem())
                assertEquals(" many bangs.", awaitItem())
                awaitComplete()
            }
        }
}
