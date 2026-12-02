package com.looker.droidify.compose.components

import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A collapsed description is laid out from its start only ([collapsedPart]): what it leaves out must be
 * text no collapsed line could show, and what it keeps must still overflow when the whole text did.
 */
class CollapsedPartTest {

    private fun cut(text: String, maxLines: Int) = AnnotatedString(text).collapsedPart(maxLines).text

    @Test
    fun `keeps the lines that can show and one more to overflow into`() {
        assertEquals("a\nb\nc", cut("a\nb\nc\nd\ne", maxLines = 2))
    }

    @Test
    fun `the line kept past the end has something in it`() {
        assertEquals("a\nb\n\n\nc", cut("a\nb\n\n\nc\nd", maxLines = 2))
    }

    @Test
    fun `a text with no more lines than that is left whole`() {
        listOf("a", "a\nb", "a\nb\nc", "a\nb\n", "a\nb\n\n\n").forEach {
            assertEquals(it, cut(it, maxLines = 2))
        }
    }
}
