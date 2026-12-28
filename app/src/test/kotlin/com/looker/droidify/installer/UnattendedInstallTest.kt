package com.looker.droidify.installer

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class UnattendedInstallTest {

    @Test
    fun `an install far down a queue that moves on is waited for past the limit`() = runTest {
        val installing = MutableStateFlow<String?>(null)
        launch {
            repeat(20) {
                installing.value = "app$it"
                delay(60_000)
            }
            installing.value = null
        }

        val last = unlessStalled(installing, timeoutMs = 90_000) {
            delay(20 * 60_000L)
            "installed"
        }

        assertEquals("installed", last)
    }

    @Test
    fun `a queue standing on one install is given up on`() = runTest {
        val installing = MutableStateFlow<String?>("waiting for a confirmation")

        val result = unlessStalled(installing, timeoutMs = 90_000) {
            delay(600_000)
            "installed"
        }

        assertNull(result)
        assertEquals(90_000, currentTime)
    }

    @Test
    fun `an install that ends stops the watch`() = runTest {
        val result = unlessStalled(MutableStateFlow(null), timeoutMs = 90_000) {
            delay(1_000)
            "installed"
        }

        assertEquals("installed", result)
        assertEquals(1_000, currentTime)
    }
}
