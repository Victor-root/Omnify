package com.looker.droidify.utility.common.cache

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A cache directory kept under its size by dropping the oldest files first. */
class CacheTrimTest {

    @TempDir
    lateinit var dir: File

    private fun file(name: String, bytes: Int, modified: Long) = File(dir, name).apply {
        writeBytes(ByteArray(bytes))
        setLastModified(modified)
    }

    @Test
    fun `the oldest files go first until what is left fits`() {
        file("old", 400, modified = 1_000)
        file("middle", 400, modified = 2_000)
        file("new", 400, modified = 3_000)

        Cache.trimToSize(dir, maxBytes = 800)

        assertEquals(setOf("middle", "new"), dir.list().orEmpty().toSet())
    }

    @Test
    fun `a directory already under its size is left alone`() {
        file("a", 100, modified = 1_000)
        file("b", 100, modified = 2_000)

        Cache.trimToSize(dir, maxBytes = 1_000)

        assertEquals(2, dir.list().orEmpty().size)
    }

    @Test
    fun `the newest file stays even when it alone is over the size`() {
        file("old", 100, modified = 1_000)
        file("huge", 5_000, modified = 2_000)

        Cache.trimToSize(dir, maxBytes = 1_000)

        assertEquals(listOf("huge"), dir.list().orEmpty().toList())
    }

    @Test
    fun `files in folders count too`() {
        val nested = File(dir, "nested").apply { mkdirs() }
        File(nested, "old").apply { writeBytes(ByteArray(600)); setLastModified(1_000) }
        file("new", 600, modified = 2_000)

        Cache.trimToSize(dir, maxBytes = 700)

        assertTrue(!File(nested, "old").exists())
        assertTrue(File(dir, "new").exists())
    }
}
