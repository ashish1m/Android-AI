package com.example.androidai.data.model

import app.cash.turbine.test
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SafeTest {

    @Test
    fun `toAiError maps IOException to Temporary internet error`() {
        val error = IOException("Disconnected").toAiError()
        assertTrue(error is Temporary)
        assertEquals("No internet. Connect and tap Retry.", error.message)
        assertTrue(error.retry)
    }

    @Test
    fun `withRetry fails immediately when offline without retrying`() = runTest {
        var attempts = 0
        val exception = runCatching {
            withRetry(isOffline = { true }) {
                attempts++
                "result"
            }
        }.exceptionOrNull()

        assertEquals(0, attempts)
        assertTrue(exception is IOException)
        assertEquals("No internet. Connect and tap Retry.", exception?.message)
    }

    @Test
    fun `withRetry retries temporary error and succeeds`() = runTest {
        var attempts = 0
        val result = withRetry(times = 3, isOffline = { false }) {
            attempts++
            if (attempts == 1) throw IOException("Temporary failure")
            "Success"
        }

        assertEquals(2, attempts)
        assertEquals("Success", result)
    }

    @Test
    fun `retryStreamIfNoEmit retries when error occurs before text emission`() = runTest {
        var flowAttempts = 0
        val stream = retryStreamIfNoEmit(times = 3, isOffline = { false }) {
            flowAttempts++
            flow {
                if (flowAttempts == 1) {
                    throw IOException("Initial network drop")
                }
                emit("Chunk 1")
                emit("Chunk 2")
            }
        }

        stream.test {
            assertEquals("Chunk 1", awaitItem())
            assertEquals("Chunk 2", awaitItem())
            awaitComplete()
        }
        assertEquals(2, flowAttempts)
    }

    @Test
    fun `retryStreamIfNoEmit does not retry if items have already been emitted`() = runTest {
        var flowAttempts = 0
        val stream = retryStreamIfNoEmit(times = 3, isOffline = { false }) {
            flowAttempts++
            flow {
                emit("")
                throw IOException("Mid-stream drop")
            }
        }

        stream.test {
            assertEquals("", awaitItem())
            val failure = awaitError()
            assertTrue(failure is IOException)
            assertEquals("Mid-stream drop", failure.message)
        }
        assertEquals(1, flowAttempts)
    }

    @Test
    fun `withRetry fails before final attempt if device becomes offline`() = runTest {
        var attempts = 0
        var offlineState = false
        val exception = runCatching {
            withRetry(times = 2, isOffline = { offlineState }) {
                attempts++
                if (attempts == 1) {
                    offlineState = true
                    throw IOException("First attempt dropped")
                }
                "Result"
            }
        }.exceptionOrNull()

        assertEquals(1, attempts)
        assertTrue(exception is IOException)
        assertEquals("No internet. Connect and tap Retry.", exception?.message)
    }

    @Test
    fun `retryStreamIfNoEmit aborts loop immediately if offline before subsequent attempt`() = runTest {
        var flowAttempts = 0
        var offlineState = false
        val stream = retryStreamIfNoEmit(times = 3, isOffline = { offlineState }) {
            flowAttempts++
            flow<String> {
                if (flowAttempts == 1) {
                    offlineState = true
                    throw IOException("Initial network drop")
                }
                emit("Chunk 1")
            }
        }

        stream.test {
            val failure = awaitError()
            assertTrue(failure is IOException)
            assertEquals("No internet. Connect and tap Retry.", failure.message)
        }
        assertEquals(1, flowAttempts)
    }
}
