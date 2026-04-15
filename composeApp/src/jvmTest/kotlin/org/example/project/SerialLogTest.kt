package org.example.project

import kotlin.test.Test
import kotlin.test.assertEquals

class SerialLogTest {
    @Test
    fun formatsSingleLogLineForClipboard() {
        val line = LogLine(
            time = "12:01:03.456",
            direction = LogDirection.Rx,
            message = "01 03 00 00",
        )

        assertEquals("12:01:03.456 RX 01 03 00 00", line.toClipboardText())
    }

    @Test
    fun formatsSingleLogLineForDisplay() {
        val line = LogLine(
            time = "12:01:03.456",
            direction = LogDirection.Rx,
            message = "01 03 00 00",
        )

        assertEquals("12:01:03.456 RX 01 03 00 00", line.toDisplayText())
    }

    @Test
    fun makesLineBreaksVisibleInDisplayAndClipboardText() {
        val line = LogLine(
            time = "07:37:12.2",
            direction = LogDirection.Rx,
            message = "96\n81",
        )

        assertEquals("07:37:12.2 RX 96\\n81", line.toDisplayText())
        assertEquals("07:37:12.2 RX 96\\n81", line.toClipboardText())
    }

    @Test
    fun makesCarriageReturnLineFeedAndTabsVisible() {
        assertEquals("96\\r\\n81", "96\r\n81".toVisibleLogText())
        assertEquals("A\\tB", "A\tB".toVisibleLogText())
    }

    @Test
    fun makesOtherIsoControlCharactersVisible() {
        assertEquals("A<0x1B>B", "A\u001BB".toVisibleLogText())
    }

    @Test
    fun formatsAllLogLinesForClipboardInDisplayOrder() {
        val logs = listOf(
            LogLine("12:01:03.456", LogDirection.Rx, "01\n03 00 00"),
            LogLine("12:01:04.123", LogDirection.Tx, "AT (2 bytes)"),
            LogLine("12:01:05.789", LogDirection.Error, "发送失败"),
        )

        val expected = listOf(
            "12:01:03.456 RX 01\\n03 00 00",
            "12:01:04.123 TX AT (2 bytes)",
            "12:01:05.789 ERR 发送失败",
        ).joinToString(System.lineSeparator())

        assertEquals(expected, logs.toClipboardText())
    }
}
