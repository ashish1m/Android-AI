package com.example.androidai.domain.usecase

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamCodeRoastUseCaseTest {

    @Test
    fun `reuses client per style and forwards streamed DomainResult chunks`() = runTest {
        val createdStyles = mutableListOf<Style>()
        val useCase = StreamCodeRoastUseCase(
            RoastClientFactory { style ->
                createdStyles += style
                RoastCodeClient { code ->
                    flowOf(
                        DomainResult.Success("Roast($style,$code): "),
                        DomainResult.Success("Done"),
                    )
                }
            },
        )

        useCase(Style.EXAMPLES, "val a = 1").test {
            assertEquals(DomainResult.Success("Roast(EXAMPLES,val a = 1): "), awaitItem())
            assertEquals(DomainResult.Success("Done"), awaitItem())
            awaitComplete()
        }

        useCase(Style.EXAMPLES, "val b = 2").test {
            assertEquals(DomainResult.Success("Roast(EXAMPLES,val b = 2): "), awaitItem())
            assertEquals(DomainResult.Success("Done"), awaitItem())
            awaitComplete()
        }

        useCase(Style.PLAIN, "val c = 3").test {
            assertEquals(DomainResult.Success("Roast(PLAIN,val c = 3): "), awaitItem())
            assertEquals(DomainResult.Success("Done"), awaitItem())
            awaitComplete()
        }

        assertEquals(listOf(Style.EXAMPLES, Style.PLAIN), createdStyles)
    }

    @Test
    fun `forwards DomainResult failure from client`() = runTest {
        val useCase = StreamCodeRoastUseCase(
            RoastClientFactory {
                RoastCodeClient {
                    flowOf(DomainResult.Failure(DomainError.Network("Quota exceeded")))
                }
            },
        )

        useCase(Style.PERSONA, "val x = 1").test {
            assertEquals(DomainResult.Failure(DomainError.Network("Quota exceeded")), awaitItem())
            awaitComplete()
        }
    }
}
