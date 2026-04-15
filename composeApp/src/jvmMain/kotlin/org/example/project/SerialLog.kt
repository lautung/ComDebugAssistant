package org.example.project

internal enum class LogDirection(val label: String) {
    Rx("RX"),
    Tx("TX"),
    System("SYS"),
    Error("ERR"),
}

internal data class LogLine(
    val time: String,
    val direction: LogDirection,
    val message: String,
)

internal fun String.toVisibleLogText(): String =
    buildString {
        this@toVisibleLogText.forEach { char ->
            append(
                when (char) {
                    '\r' -> "\\r"
                    '\n' -> "\\n"
                    '\t' -> "\\t"
                    else -> if (char.isISOControl()) {
                        "<0x%02X>".format(char.code)
                    } else {
                        char.toString()
                    }
                },
            )
        }
    }

internal fun LogLine.toDisplayText(): String =
    "$time ${direction.label} ${message.toVisibleLogText()}"

internal fun LogLine.toClipboardText(): String =
    toDisplayText()

internal fun List<LogLine>.toClipboardText(): String =
    joinToString(System.lineSeparator()) { it.toClipboardText() }
