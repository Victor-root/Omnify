package com.looker.droidify.work

import com.looker.droidify.compose.appDetail.DownloadStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BatchUpdateProgressTest {

    @Test
    fun `finished packages and those in flight count together`() {
        val state = BatchUpdateProgress.State(
            count = 4,
            finished = 1,
            items = mapOf(
                "a" to BatchUpdateProgress.Item(DownloadStatus(read = 50, total = 100, bytesPerSecond = 0)),
                "b" to BatchUpdateProgress.Item(DownloadStatus(read = 25, total = 100, bytesPerSecond = 0)),
                "c" to BatchUpdateProgress.Item(),
            ),
        )

        assertEquals((1f + 0.9f * 0.75f) / 4, state.overallFraction, 1e-6f)
        assertEquals(2, state.position)
    }

    @Test
    fun `position never goes past the count`() {
        assertEquals(3, BatchUpdateProgress.State(count = 3, finished = 3).position)
    }

    @Test
    fun `a finished package leaves the ones in flight and moves the count on`() {
        val progress = BatchUpdateProgress()
        progress.start(3)
        progress.startPackage("a")
        progress.startPackage("b")
        progress.setTargetVersion("b", 42)
        progress.finishPackage("a")

        val state = progress.state.value!!
        assertEquals(1, state.finished)
        assertEquals(setOf("b"), state.items.keys)
        assertEquals(42L, state.items["b"]?.versionCode)
    }

    @Test
    fun `a package not in flight is not reported`() {
        val progress = BatchUpdateProgress()
        progress.start(1)
        progress.setTargetVersion("unknown", 1)

        assertNull(progress.state.value?.items?.get("unknown"))
    }

    @Test
    fun `the batch never goes back as its last package downloads, installs and finishes`() {
        val progress = BatchUpdateProgress()
        progress.start(3)
        progress.startPackage("a")
        progress.startPackage("b")
        progress.finishPackage("a")
        progress.finishPackage("b")
        progress.startPackage("c")
        val fractions = mutableListOf(progress.state.value!!.overallFraction)
        progress.reportDownload("c", read = 100, total = 100)
        fractions += progress.state.value!!.overallFraction
        progress.finishDownload("c")
        fractions += progress.state.value!!.overallFraction
        progress.finishPackage("c")
        fractions += progress.state.value!!.overallFraction

        assertEquals(fractions.sorted(), fractions)
        assertEquals(1f, fractions.last())
    }

    @Test
    fun `an ended batch keeps how far it came, with nothing in flight, until the next one`() {
        val progress = BatchUpdateProgress()
        progress.start(2)
        progress.startPackage("a")
        progress.finishPackage("a")
        progress.startPackage("b")
        progress.end()

        val state = progress.state.value!!
        assertEquals(1, state.finished)
        assertTrue(state.items.isEmpty())

        progress.reset()
        assertNull(progress.state.value)
    }
}
