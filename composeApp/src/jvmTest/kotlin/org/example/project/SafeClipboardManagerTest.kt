package org.example.project

import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SafeClipboardManagerTest {
    @Test
    fun retriesSetTextUntilItSucceeds() {
        val delegate = FakeClipboardManager(failuresBeforeSuccess = 1)
        val delays = mutableListOf<Long>()
        val clipboard = SafeClipboardManager(
            delegate = delegate,
            maxAttempts = 3,
            retryDelayMillis = 40,
            sleep = delays::add,
        )

        val result = clipboard.setTextSafely(AnnotatedString("hello"))

        assertTrue(result.isSuccess)
        assertEquals(2, delegate.setAttempts)
        assertEquals(listOf(40L), delays)
        assertEquals("hello", delegate.getText()?.text)
    }

    @Test
    fun returnsFailureAfterAllSetTextAttemptsFail() {
        val delegate = FakeClipboardManager(failuresBeforeSuccess = 5)
        val delays = mutableListOf<Long>()
        val clipboard = SafeClipboardManager(
            delegate = delegate,
            maxAttempts = 3,
            retryDelayMillis = 60,
            sleep = delays::add,
        )

        val result = clipboard.setTextSafely(AnnotatedString("hello"))

        assertTrue(result.isFailure)
        assertEquals(3, delegate.setAttempts)
        assertEquals(listOf(60L, 60L), delays)
    }

    @Test
    fun getTextReturnsNullWhenDelegateThrows() {
        val clipboard = SafeClipboardManager(
            delegate = FakeClipboardManager(getFailure = IllegalStateException("can not open clipboard")),
        )

        assertNull(clipboard.getText())
    }
}

private class FakeClipboardManager(
    private var failuresBeforeSuccess: Int = 0,
    private val getFailure: Throwable? = null,
) : ClipboardManager {
    var setAttempts = 0
        private set

    private var currentText: AnnotatedString? = null

    override fun getText(): AnnotatedString? {
        getFailure?.let { throw it }
        return currentText
    }

    override fun setText(annotatedString: AnnotatedString) {
        setAttempts += 1
        if (failuresBeforeSuccess > 0) {
            failuresBeforeSuccess -= 1
            throw IllegalStateException("can not open clipboard")
        }
        currentText = annotatedString
    }
}
