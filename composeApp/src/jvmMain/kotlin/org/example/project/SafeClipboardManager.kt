package org.example.project

import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString

internal class SafeClipboardManager(
    private val delegate: ClipboardManager,
    private val maxAttempts: Int = 3,
    private val retryDelayMillis: Long = 60,
    private val sleep: (Long) -> Unit = Thread::sleep,
) : ClipboardManager {
    override fun getText(): AnnotatedString? =
        runCatching { delegate.getText() }.getOrNull()

    override fun setText(annotatedString: AnnotatedString) {
        setTextSafely(annotatedString)
    }

    fun setTextSafely(annotatedString: AnnotatedString): Result<Unit> {
        val attempts = maxAttempts.coerceAtLeast(1)
        var lastFailure: Throwable? = null

        repeat(attempts) { index ->
            try {
                delegate.setText(annotatedString)
                return Result.success(Unit)
            } catch (error: Throwable) {
                lastFailure = error
                if (index < attempts - 1) {
                    runCatching { sleep(retryDelayMillis) }
                }
            }
        }

        return Result.failure(lastFailure ?: IllegalStateException("无法访问系统剪贴板"))
    }
}
