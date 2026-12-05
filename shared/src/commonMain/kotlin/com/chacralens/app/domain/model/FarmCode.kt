package com.chacralens.app.domain.model

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Farm codes group the analyses of one farm in the cloud; the server only returns rows whose code
 * the device sends (Row Level Security). They must therefore be hard to guess:
 * 8 random characters from a 31-symbol alphabet give about 8.5 * 10^11 combinations.
 */
object FarmCode {
    private const val PREFIX = "CHACRA-"
    private const val GROUP = 4
    private const val LENGTH = 8

    /** No 0/O, 1/I/L: easy to read aloud and to type on another device. */
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    /** Codes of earlier versions (CHACRA-1234): only 9,000 values, so they are replaced. */
    private val Legacy = Regex("""CHACRA-\d{4}""")

    /** A new random code such as `CHACRA-K7Q3-9XZP`, from a cryptographically secure source. */
    @OptIn(ExperimentalUuidApi::class)
    fun generate(): String {
        val bytes = Uuid.random().toByteArray()
        val chars = (0 until LENGTH).map { ALPHABET[(bytes[it].toInt() and 0xFF) % ALPHABET.length] }
        return PREFIX + chars.take(GROUP).joinToString("") + "-" + chars.drop(GROUP).joinToString("")
    }

    /** `true` when [code] is empty or a short legacy code that must be replaced. */
    fun needsNewCode(code: String): Boolean = code.isBlank() || Legacy.matches(code)
}
