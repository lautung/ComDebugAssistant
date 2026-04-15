package org.example.project

internal fun ByteArray.toHexString(): String =
    joinToString(" ") { byte -> "%02X".format(byte) }

internal fun normalizeHexInput(input: String): Result<String> =
    parseHexBytes(input).map { it.toHexString() }

internal fun parseHexBytes(input: String): Result<ByteArray> = runCatching {
    val compact = input
        .replace("0x", "", ignoreCase = true)
        .replace(",", " ")
        .replace(";", " ")
        .trim()

    if (compact.isEmpty()) return@runCatching ByteArray(0)

    val tokens = if (compact.any(Char::isWhitespace)) {
        compact.split(Regex("\\s+"))
    } else {
        val invalidIndex = compact.indexOfFirst { !it.isHexChar() }
        require(invalidIndex == -1) {
            "连续 HEX 第 ${invalidIndex + 1} 个字符「${compact[invalidIndex]}」不是有效 HEX 字符"
        }
        require(compact.length % 2 == 0) { "连续 HEX 字符数量必须是偶数，最后 1 个字符没有配对" }
        compact.chunked(2)
    }

    ByteArray(tokens.size) { index ->
        val token = tokens[index]
        require(token.length in 1..2) {
            "第 ${index + 1} 个 HEX token「$token」长度必须为 1 到 2 位"
        }
        require(token.all(Char::isHexChar)) {
            "第 ${index + 1} 个 HEX token「$token」只能包含 0-9 或 A-F"
        }
        token.toInt(16).toByte()
    }
}

private fun Char.isHexChar(): Boolean =
    this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
