package com.example.androidai.domain.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DomainResultTest {

    @Test
    fun `map transforms Success value`() {
        val result: DomainResult<Int> = DomainResult.Success(21)

        val mapped = result.map { it * 2 }

        assertEquals(DomainResult.Success(42), mapped)
    }

    @Test
    fun `map preserves Failure without invoking transform`() {
        val failure = DomainResult.Failure(DomainError.Network("Offline"))
        var called = false

        val mapped = failure.map {
            called = true
            it
        }

        assertSame(failure, mapped)
        assertEquals(false, called)
    }
}
