package org.example.project

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.NativeClipboard
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SafeClipboardTest {
    @Test
    fun retriesSetClipEntryUntilItSucceeds() {
        val delegate = FakeClipboard(failuresBeforeSuccess = 1)
        val delays = mutableListOf<Long>()
        val clipboard = SafeClipboard(
            delegate = delegate,
            maxAttempts = 3,
            retryDelayMillis = 40,
            sleep = delays::add,
        )

        runSuspend { clipboard.setClipEntry(null) }

        assertEquals(2, delegate.setAttempts)
        assertEquals(listOf(40L), delays)
    }

    @Test
    fun setClipEntryDoesNotThrowAfterAllAttemptsFail() {
        val delegate = FakeClipboard(failuresBeforeSuccess = 5)
        val delays = mutableListOf<Long>()
        val clipboard = SafeClipboard(
            delegate = delegate,
            maxAttempts = 3,
            retryDelayMillis = 60,
            sleep = delays::add,
        )

        runSuspend { clipboard.setClipEntry(null) }

        assertEquals(3, delegate.setAttempts)
        assertEquals(listOf(60L, 60L), delays)
    }

    @Test
    fun getClipEntryReturnsNullWhenDelegateThrows() {
        val clipboard = SafeClipboard(
            delegate = FakeClipboard(getFailure = IllegalStateException("cannot open system clipboard")),
        )

        assertNull(runSuspend { clipboard.getClipEntry() })
    }

    @Test
    fun nativeClipboardForwardsToDelegate() {
        val native = Any()
        val clipboard = SafeClipboard(delegate = FakeClipboard(native = native))

        assertEquals(native, clipboard.nativeClipboard)
    }
}

private class FakeClipboard(
    private var failuresBeforeSuccess: Int = 0,
    private val getFailure: Throwable? = null,
    private val native: Any = Any(),
) : Clipboard {
    var setAttempts = 0
        private set

    override suspend fun getClipEntry(): ClipEntry? {
        getFailure?.let { throw it }
        return null
    }

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        setAttempts += 1
        if (failuresBeforeSuccess > 0) {
            failuresBeforeSuccess -= 1
            throw IllegalStateException("cannot open system clipboard")
        }
    }

    override val nativeClipboard: NativeClipboard
        get() = native
}

private fun <T> runSuspend(block: suspend () -> T): T =
    runBlocking { block() }
