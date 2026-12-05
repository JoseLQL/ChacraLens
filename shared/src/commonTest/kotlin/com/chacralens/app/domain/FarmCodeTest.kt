package com.chacralens.app.domain

import com.chacralens.app.domain.model.FarmCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FarmCodeTest {
    @Test
    fun generatedCodesAreLongAndReadable() {
        val codes = List(50) { FarmCode.generate() }
        codes.forEach { assertTrue(Regex("""CHACRA-[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}""").matches(it), it) }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun legacyAndEmptyCodesAreReplaced() {
        assertTrue(FarmCode.needsNewCode(""))
        assertTrue(FarmCode.needsNewCode("CHACRA-7693"))
        assertFalse(FarmCode.needsNewCode("CHACRA-K7Q3-9XZP"))
        assertFalse(FarmCode.needsNewCode("MI-CHACRA-2026"))
    }
}
