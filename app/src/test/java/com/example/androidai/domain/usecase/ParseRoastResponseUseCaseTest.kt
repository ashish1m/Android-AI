package com.example.androidai.domain.usecase

import com.example.androidai.domain.model.ParsedRoast
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ParseRoastResponseUseCaseTest {

    private lateinit var useCase: ParseRoastResponseUseCase

    @Before
    fun setup() {
        useCase = ParseRoastResponseUseCase()
    }

    @Test
    fun `parses standard single-line Roast, Fix, and Score`() {
        val raw = """
            Roast: Three !! in one line. That's not null safety, that's a trust exercise.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10
        """.trimIndent()

        val result = useCase(raw)

        assertEquals(
            ParsedRoast.Structured(
                roast = "Three !! in one line. That's not null safety, that's a trust exercise.",
                fix = """val name = user?.profile?.name ?: "Guest"""",
                score = 2,
            ),
            result,
        )
    }

    @Test
    fun `parses multi-line Fix preserving indentation`() {
        val raw = """
            Roast: Nested callbacks like it's 2012.
            Fix: viewModelScope.launch {
                val user = repo.getUser()
                _state.value = user
            }
            Score: 4/10
        """.trimIndent()

        val result = useCase(raw)

        assertEquals(
            ParsedRoast.Structured(
                roast = "Nested callbacks like it's 2012.",
                fix = "viewModelScope.launch {\n    val user = repo.getUser()\n    _state.value = user\n}",
                score = 4,
            ),
            result,
        )
    }

    @Test
    fun `parses Fix starting on the next line and strips markdown fences`() {
        val raw = """
            Roast: You caught Exception and threw away the evidence.
            Fix:
            ```kotlin
            runCatching { loadData() }
                .onFailure { logger.e(it) }
            ```
            Score: 6/10
        """.trimIndent()

        val result = useCase(raw)

        assertEquals(
            ParsedRoast.Structured(
                roast = "You caught Exception and threw away the evidence.",
                fix = "runCatching { loadData() }\n    .onFailure { logger.e(it) }",
                score = 6,
            ),
            result,
        )
    }

    @Test
    fun `parses score 0, 10, single number without slash, and clamps above 10`() {
        val zeroRaw = "Roast: Bad.\nFix: val x = 1\nScore: 0/10"
        val tenRaw = "Roast: Reluctantly clean.\nFix: val x = 1\nScore: 10/10"
        val noSlashRaw = "Roast: Fine.\nFix: val x = 1\nScore: 8"
        val clampedRaw = "Roast: Perfect.\nFix: val x = 1\nScore: 15/10"

        assertEquals(0, (useCase(zeroRaw) as ParsedRoast.Structured).score)
        assertEquals(10, (useCase(tenRaw) as ParsedRoast.Structured).score)
        assertEquals(8, (useCase(noSlashRaw) as ParsedRoast.Structured).score)
        assertEquals(10, (useCase(clampedRaw) as ParsedRoast.Structured).score)
    }

    @Test
    fun `falls back to Plain when Roast label is missing`() {
        val raw = "Fix: val x = 1\nScore: 5/10"

        assertEquals(ParsedRoast.Plain(raw), useCase(raw))
    }

    @Test
    fun `falls back to Plain when Fix label is missing`() {
        val raw = "Roast: Needs work.\nScore: 5/10"

        assertEquals(ParsedRoast.Plain(raw), useCase(raw))
    }

    @Test
    fun `falls back to Plain when Score label is missing`() {
        val raw = "Roast: Needs work.\nFix: val x = 1"

        assertEquals(ParsedRoast.Plain(raw), useCase(raw))
    }

    @Test
    fun `falls back to Plain when Score is not a number`() {
        val raw = "Roast: Needs work.\nFix: val x = 1\nScore: bad"

        assertEquals(ParsedRoast.Plain(raw), useCase(raw))
    }

    @Test
    fun `falls back to Plain for non-code funny reply or blank text`() {
        val nonCode = "I asked for Kotlin code, not your grocery list."
        assertEquals(ParsedRoast.Plain(nonCode), useCase(nonCode))
        assertEquals(ParsedRoast.Plain(""), useCase("   "))
    }
}
