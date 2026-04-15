package org.example.project

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.NativeClipboard

internal class SafeClipboard(
    private val delegate: Clipboard,
    private val maxAttempts: Int = 3,
    private val retryDelayMillis: Long = 60,
    private val sleep: (Long) -> Unit = Thread::sleep,
) : Clipboard {
    override suspend fun getClipEntry(): ClipEntry? =
        try {
            delegate.getClipEntry()
        } catch (_: Throwable) {
            null
        }

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val attempts = maxAttempts.coerceAtLeast(1)

        repeat(attempts) { index ->
            try {
                delegate.setClipEntry(clipEntry)
                return
            } catch (_: Throwable) {
                if (index < attempts - 1) {
                    runCatching { sleep(retryDelayMillis) }
                }
            }
        }
    }

    override val nativeClipboard: NativeClipboard
        get() = delegate.nativeClipboard
}
