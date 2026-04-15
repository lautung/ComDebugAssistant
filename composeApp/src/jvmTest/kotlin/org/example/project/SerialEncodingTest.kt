package org.example.project

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SerialEncodingTest {
    @Test
    fun parsesHexSeparatedBySpacesCommasAndSemicolons() {
        assertContentEquals(byteArrayOf(0x01, 0x03, 0x0A), parseHexBytes("01 03 0A").getOrThrow())
        assertContentEquals(byteArrayOf(0x01, 0x03, 0x0A), parseHexBytes("01,03,0A").getOrThrow())
        assertContentEquals(byteArrayOf(0x01, 0x03, 0x0A), parseHexBytes("01;03;0A").getOrThrow())
    }

    @Test
    fun parsesContinuousHexAndHexPrefix() {
        assertContentEquals(byteArrayOf(0x01, 0x03, 0x0A), parseHexBytes("01030A").getOrThrow())
        assertContentEquals(byteArrayOf(0x01, 0x03, 0x0A), parseHexBytes("0x01 0x03 0x0A").getOrThrow())
    }

    @Test
    fun returnsEmptyBytesForBlankInput() {
        assertContentEquals(ByteArray(0), parseHexBytes("   ").getOrThrow())
    }

    @Test
    fun rejectsOddLengthContinuousHex() {
        val error = parseHexBytes("010").exceptionOrNull()

        assertEquals("连续 HEX 字符数量必须是偶数，最后 1 个字符没有配对", error?.message)
    }

    @Test
    fun rejectsInvalidHexCharacters() {
        val error = parseHexBytes("01 GG").exceptionOrNull()

        assertEquals("第 2 个 HEX token「GG」只能包含 0-9 或 A-F", error?.message)
    }

    @Test
    fun pointsToInvalidContinuousHexCharacter() {
        val error = parseHexBytes("010G").exceptionOrNull()

        assertEquals("连续 HEX 第 4 个字符「G」不是有效 HEX 字符", error?.message)
    }

    @Test
    fun formatsBytesAsUppercaseHexPairs() {
        val bytes = byteArrayOf(0x01, 0x0A, 0x7F)

        assertEquals("01 0A 7F", bytes.toHexString())
    }

    @Test
    fun parsesUnsignedByteValues() {
        val parsed = parseHexBytes("80 FF").getOrThrow()

        assertTrue(parsed[0].toInt() < 0)
        assertTrue(parsed[1].toInt() < 0)
        assertEquals("80 FF", parsed.toHexString())
    }

    @Test
    fun normalizesHexInput() {
        assertEquals("AA BB CC", normalizeHexInput("aa,bb,cc").getOrThrow())
        assertEquals("01 03 00", normalizeHexInput("010300").getOrThrow())
    }
}
