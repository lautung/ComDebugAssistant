package org.example.project

import java.nio.charset.Charset

internal enum class TextEncodingOption(val label: String, val charsetName: String?) {
    Utf8("UTF-8", "UTF-8"),
    Gbk("GBK", "GBK"),
    Ascii("ASCII", "US-ASCII"),
    Iso88591("ISO-8859-1", "ISO-8859-1"),
    Custom("自定义", null),
}

internal fun resolveTextCharset(option: TextEncodingOption, customName: String): Result<Charset> = runCatching {
    val charsetName = option.charsetName ?: customName.trim()
    require(charsetName.isNotBlank()) { "请输入自定义编码名称" }

    if (!Charset.isSupported(charsetName)) {
        throw IllegalArgumentException("不支持的文本编码：$charsetName")
    }

    Charset.forName(charsetName)
}
