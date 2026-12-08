package com.example.androidai.domain.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromptsTest {

    @Test
    fun `systemInstructionFor PLAIN returns null`() {
        assertNull(systemInstructionFor(Style.PLAIN))
    }

    @Test
    fun `systemInstructionFor PERSONA returns persona`() {
        assertEquals(persona, systemInstructionFor(Style.PERSONA))
    }

    @Test
    fun `systemInstructionFor EXAMPLES returns persona followed by examples`() {
        assertEquals(persona + "\n\n" + examples, systemInstructionFor(Style.EXAMPLES))
    }
}
