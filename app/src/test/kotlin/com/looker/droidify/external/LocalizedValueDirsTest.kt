package com.looker.droidify.external

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which translated resource folders an app's name is looked for in, as Android would pick them. */
class LocalizedValueDirsTest {

    private val dirs = listOf(
        "values", "values-fr-rFR", "values-de-rDE", "values-fr-night", "values-fr", "values-fr-rCA",
        "drawable", "values-iw", "values-b+sr+Latn",
    )

    @Test
    fun `the language and region come first, then the language, then another region`() {
        assertEquals(
            listOf("values-fr-rFR", "values-fr", "values-fr-rCA"),
            localizedValueDirs(Locale.FRANCE, dirs),
        )
    }

    @Test
    fun `a region the app has no folder for falls back to the language's others`() {
        assertEquals(
            listOf("values-fr", "values-fr-rCA", "values-fr-rFR"),
            localizedValueDirs(Locale.forLanguageTag("fr-BE"), dirs),
        )
    }

    @Test
    fun `an untranslated language reads nothing but the default`() {
        assertEquals(emptyList(), localizedValueDirs(Locale.ITALY, dirs))
    }

    @Test
    fun `a language Android also knows under its old code finds its folder`() {
        assertEquals(listOf("values-iw"), localizedValueDirs(Locale.forLanguageTag("he-IL"), dirs))
    }

    @Test
    fun `a folder with a script is found by its language`() {
        assertEquals(listOf("values-b+sr+Latn"), localizedValueDirs(Locale.forLanguageTag("sr"), dirs))
    }
}
