package org.example.project

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SerialTextEncodingTest {
    @Test
    fun resolvesBuiltInEncodings() {
        assertEquals("UTF-8", resolveTextCharset(TextEncodingOption.Utf8, "").getOrThrow().name())
        assertEquals("GBK", resolveTextCharset(TextEncodingOption.Gbk, "").getOrThrow().name())
        assertEquals("US-ASCII", resolveTextCharset(TextEncodingOption.Ascii, "").getOrThrow().name())
        assertEquals("ISO-8859-1", resolveTextCharset(TextEncodingOption.Iso88591, "").getOrThrow().name())
    }

    @Test
    fun resolvesCustomEncoding() {
        assertEquals("UTF-8", resolveTextCharset(TextEncodingOption.Custom, "UTF-8").getOrThrow().name())
    }

    @Test
    fun rejectsBlankCustomEncoding() {
        val error = resolveTextCharset(TextEncodingOption.Custom, " ").exceptionOrNull()

        assertEquals("请输入自定义编码名称", error?.message)
    }

    @Test
    fun rejectsUnsupportedEncoding() {
        val error = resolveTextCharset(TextEncodingOption.Custom, "NOT_A_CHARSET").exceptionOrNull()

        assertNotNull(error)
    }
}
