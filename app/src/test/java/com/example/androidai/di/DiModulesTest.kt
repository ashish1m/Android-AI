package com.example.androidai.di

import com.example.androidai.domain.common.DefaultCoroutineDispatchers
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.time.TimeSource

class DiModulesTest {

    @Test
    fun `TimeModule provides monotonic TimeSource`() {
        val timeSource = TimeModule.provideTimeSource()

        assertSame(TimeSource.Monotonic, timeSource)
    }

    @Test
    fun `DefaultCoroutineDispatchers exposes standard dispatchers`() {
        val dispatchers = DefaultCoroutineDispatchers()

        assertSame(Dispatchers.Main, dispatchers.main)
        assertSame(Dispatchers.IO, dispatchers.io)
        assertSame(Dispatchers.Default, dispatchers.default)
    }
}
