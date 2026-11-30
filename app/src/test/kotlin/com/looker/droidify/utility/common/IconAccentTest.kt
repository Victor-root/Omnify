package com.looker.droidify.utility.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * An app icon is nearly always a logo sitting on a plate, and the plate is nearly always the bigger of
 * the two. Taking the most common colour therefore took the plate: measured on a real ReVanced Manager
 * icon, 58% near-white against 42% pink, so its page came out white. These cover the ranking that
 * fixes that, and the two ways it must refuse to answer rather than answer badly.
 */
class IconAccentTest {

    private fun icon(vararg runs: Pair<Int, Int>): IntArray {
        val pixels = ArrayList<Int>()
        runs.forEach { (colour, count) -> repeat(count) { pixels.add(colour) } }
        return pixels.toIntArray()
    }

    private val white = 0xFFF0F0F0.toInt()
    private val black = 0xFF0B0B0B.toInt()
    private val pink = 0xFFDF80B7.toInt()
    private val transparent = 0x00000000

    private fun colourOf(accent: IconAccent?): Int {
        assertTrue(accent is IconAccent.Colour, "expected a colour, got $accent")
        return accent.argb
    }

    @Test
    fun `the logo wins over the larger plate it sits on`() {
        // ReVanced Manager's real proportions.
        val accent = iconAccentOf(icon(white to 58, pink to 42))

        assertEquals(pink, colourOf(accent))
    }

    @Test
    fun `a black plate loses to its logo just as a white one does`() {
        val accent = iconAccentOf(icon(black to 80, pink to 20))

        assertEquals(pink, colourOf(accent))
    }

    @Test
    fun `a dull dark plate loses to a vivid logo even when the plate is a little bigger`() {
        // Sable's real icon: a near-black navy plate on 51% of it, a bright violet animal on 46%.
        val navy = 0xFF1A1C28.toInt()
        val violet = 0xFF9886F6.toInt()
        val accent = iconAccentOf(icon(navy to 51, violet to 46))

        assertEquals(violet, colourOf(accent))
    }

    @Test
    fun `a near black plate tinted with the logo's hue loses to the logo`() {
        // Melyxar's real icon: a red logo shaded down to crimson, on a plate far bigger than any one of
        // its shades and only just short of black (#2D0606 there; a shade lighter here, past the old
        // limit, where it took the page).
        val plate = 0xFF330707.toInt()
        val accent = iconAccentOf(
            icon(
                plate to 5161,
                0xFFE31010.toInt() to 401,
                0xFFE62D2D.toInt() to 372,
                0xFF8F0404.toInt() to 351,
                0xFFAF0606.toInt() to 312,
                0xFFCF0909.toInt() to 299,
            ),
        )

        val red = colourOf(accent) shr 16 and 0xFF
        assertTrue(red >= 0xB0, "expected the logo's red, got ${Integer.toHexString(colourOf(accent))}")
    }

    @Test
    fun `an icon that really is one colour keeps that colour`() {
        // Signal's icon is overwhelmingly its own blue. Nothing to correct, and correcting it anyway
        // would be the same bug in reverse.
        val blue = 0xFF2833FD.toInt()
        val accent = iconAccentOf(icon(blue to 90, white to 10))

        assertEquals(blue, colourOf(accent))
    }

    @Test
    fun `a black and white icon reports monochrome rather than picking one`() {
        // Neither black nor white works everywhere: which of them is visible depends on the theme, so
        // the answer is deferred to the screen instead of guessed here.
        assertEquals(IconAccent.Monochrome, iconAccentOf(icon(white to 60, black to 40)))
    }

    @Test
    fun `greys count as monochrome, not as a colour`() {
        // A mid grey is neither black nor white but has no hue either, and a grey page is the same
        // disappointment as a white one.
        val grey = 0xFF808080.toInt()
        assertEquals(IconAccent.Monochrome, iconAccentOf(icon(grey to 70, white to 30)))
    }

    @Test
    fun `a tinted white is still white`() {
        // Saturation alone is fooled here: this barely-blue white scores 0.36, as colourful on paper
        // as a real pastel, because so little room is left at that lightness. Its lightness is what
        // gives it away.
        val tintedWhite = 0xFFF0F2F8.toInt()
        assertEquals(IconAccent.Monochrome, iconAccentOf(icon(tintedWhite to 100)))
    }

    @Test
    fun `transparency is not a colour`() {
        // The canvas around a circular icon must not vote, and must not be flattened onto anything
        // either: whatever it were flattened onto would become a large fake colour of its own.
        val accent = iconAccentOf(icon(transparent to 90, pink to 10))

        assertEquals(pink, colourOf(accent))
    }

    @Test
    fun `a fully transparent bitmap has no answer at all`() {
        assertNull(iconAccentOf(icon(transparent to 100)))
    }

    @Test
    fun `an empty bitmap has no answer at all`() {
        assertNull(iconAccentOf(IntArray(0)))
    }

    @Test
    fun `shades of one colour are counted together, and reported as their real average`() {
        // A logo drawn as a gradient, or just anti-aliased, is hundreds of near-identical colours.
        // Counted separately none of them is dominant and the flat plate behind wins on population
        // alone, which is the whole failure this ranking exists to avoid. Counted together they win,
        // and what comes back is their true average rather than a rounded-off bucket coordinate.
        val darker = 0xFFD278B4.toInt()
        val lighter = 0xFFD67CB8.toInt()

        val accent = colourOf(iconAccentOf(icon(white to 60, darker to 20, lighter to 20)))

        assertEquals(0xFFD47AB6.toInt(), accent)
    }

    @Test
    fun `a logo drawn in relief gives the colour of its shades together, not its highlight`() {
        // Melyxar's red logo is shaded down to a deep crimson. Its brightest red alone looked lighter
        // on the page than the logo it was taken from.
        val red = 0xFFE50B0B.toInt()
        val crimson = 0xFF6E0303.toInt()

        val accent = colourOf(iconAccentOf(icon(white to 50, red to 35, crimson to 15)))

        assertTrue(accent != red && (accent shr 16 and 0xFF) in 0x6E until 0xE5, "got ${Integer.toHexString(accent)}")
        assertEquals(accent shr 8 and 0xFF, accent and 0xFF, "still a pure red")
    }

    @Test
    fun `a dull plate of the logo's own hue is not taken for one of its shades`() {
        // Jellyfin's blue logo sits on a navy of nearly the same hue, but far less colourful.
        val navy = 0xFF0F1A2E.toInt()
        val blue = 0xFF2F90D5.toInt()

        assertEquals(blue, colourOf(iconAccentOf(icon(navy to 70, blue to 30))))
    }
}
