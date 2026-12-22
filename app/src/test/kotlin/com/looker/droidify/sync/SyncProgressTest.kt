package com.looker.droidify.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncProgressTest {

    private val progress = SyncProgress()
    private val shown get() = assertNotNull(progress.fraction.value)

    @Test
    fun `a repository weighs what it has to download, then to read and save`() {
        progress.expectRepositories(mapOf(1 to NEW, 2 to NEW))
        progress.sizeKnown(1, bytes = 1_000_000, indexBytes = 1_000_000)
        progress.sizeKnown(2, bytes = 49_000_000, indexBytes = 49_000_000)

        progress.repositoryDone(1)
        assertEquals(0.02f, shown, TOLERANCE)

        progress.reportDownload(2, 1f)
        assertEquals(0.51f, shown, TOLERANCE)

        progress.reportSaved(2, 1f)
        assertEquals(1f, shown, TOLERANCE)
    }

    @Test
    fun `an update made of a few changes is mostly reading and saving the index again`() {
        progress.expectRepositories(mapOf(1 to SyncProgress.KNOWN_REPOSITORY_BYTES))
        progress.sizeKnown(1, bytes = 1_000_000, indexBytes = 9_000_000)
        progress.reportDownload(1, 1f)
        assertEquals(0.1f, shown, TOLERANCE)

        progress.reportRead(1, 1f)
        val read = shown
        progress.reportSaved(1, 0f)
        assertEquals(read, shown, TOLERANCE)
        progress.reportSaved(1, 0.5f)
        assertTrue(shown > read)
    }

    @Test
    fun `repositories syncing one after the other make one figure`() {
        progress.expectRepositories(mapOf(1 to NEW))
        progress.waitFor(mapOf(2 to NEW))
        progress.repositoryDone(1)
        progress.finishRepositories(listOf(1))
        assertEquals(0.5f, shown, TOLERANCE)

        progress.expectRepositories(mapOf(2 to NEW))
        progress.waitFor(emptyMap())
        assertEquals(0.5f, shown, TOLERANCE)

        progress.finishRepositories(listOf(2))
        assertNull(progress.fraction.value)
    }

    @Test
    fun `a repository no longer coming is not waited for`() {
        progress.expectRepositories(mapOf(1 to NEW))
        progress.waitFor(mapOf(2 to NEW))
        progress.finishRepositories(listOf(1))
        progress.waitFor(emptyMap())
        assertNull(progress.fraction.value)
    }

    @Test
    fun `a source weighs little next to a repository`() {
        progress.expectRepositories(mapOf(1 to 9 * SOURCE_BYTES))
        progress.startSources(1)
        progress.sourceChecked()

        assertEquals(0.1f, shown, TOLERANCE)
    }

    @Test
    fun `finished repositories keep counting while the sources go on`() {
        progress.expectRepositories(mapOf(1 to SOURCE_BYTES))
        progress.startSources(1)
        progress.finishRepositories(listOf(1))

        assertEquals(0.5f, shown, TOLERANCE)
    }

    @Test
    fun `the figure never goes back, nor stands still, when a repository turns out larger`() {
        progress.expectRepositories(mapOf(1 to SyncProgress.KNOWN_REPOSITORY_BYTES, 2 to SyncProgress.KNOWN_REPOSITORY_BYTES))
        progress.repositoryDone(1)
        val before = shown
        assertEquals(0.5f, before, TOLERANCE)

        progress.sizeKnown(2, bytes = 45_000_000, indexBytes = 45_000_000)
        assertEquals(before, shown, TOLERANCE)

        progress.reportDownload(2, 0.1f)
        assertTrue(shown > before)
        progress.repositoryDone(2)
        assertEquals(1f, shown, TOLERANCE)
    }

    @Test
    fun `a download started over does not take the figure back`() {
        progress.expectRepositories(mapOf(1 to NEW))
        progress.reportDownload(1, 0.8f)
        val before = shown
        progress.reportDownload(1, 0f)
        assertEquals(before, shown, TOLERANCE)
    }

    @Test
    fun `nothing is shown once everything has finished, and the next one starts from nothing`() {
        progress.expectRepositories(mapOf(1 to NEW))
        progress.startSources(3)
        progress.finishRepositories(listOf(1))
        progress.finishSources()
        assertNull(progress.fraction.value)

        progress.expectRepositories(mapOf(1 to NEW))
        assertEquals(0f, shown)
    }

    @Test
    fun `a repository not counted in reports nothing`() {
        progress.expectRepositories(mapOf(1 to NEW))
        progress.repositoryDone(2)

        assertEquals(0f, shown)
    }

    @Test
    fun `nothing to count is no figure`() {
        assertNull(syncFraction(emptyList(), null))
        assertNull(syncFraction(emptyList(), 0 to 0))
    }

    private companion object {
        const val NEW = SyncProgress.NEW_REPOSITORY_BYTES
        const val TOLERANCE = 0.0001f
    }
}
