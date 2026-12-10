package com.example.androidai.data.mapper

import com.example.androidai.domain.common.DomainError
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DomainErrorMapperTest {

    @Test
    fun `maps IOException to DomainError Network`() {
        assertEquals(DomainError.Network("No internet. Connect and tap Retry."), IOException("Timeout").toDomainError())
    }

    @Test
    fun `maps IllegalStateException to DomainError InvalidResponse`() {
        assertEquals(
            DomainError.InvalidResponse("Bad payload"),
            IllegalStateException("Bad payload").toDomainError(),
        )
    }

    @Test
    fun `maps IllegalArgumentException to DomainError InvalidState`() {
        assertEquals(
            DomainError.InvalidState("Missing reply"),
            IllegalArgumentException("Missing reply").toDomainError(),
        )
    }

    @Test
    fun `maps other exceptions to DomainError Unknown`() {
        assertEquals(
            DomainError.Unknown("Unexpected"),
            RuntimeException("Unexpected").toDomainError(),
        )
    }

    @Test
    fun `rethrows CancellationException`() {
        val thrown = runCatching { CancellationException("Cancelled").toDomainError() }.exceptionOrNull()
        assertTrue(thrown is CancellationException)
    }
}
