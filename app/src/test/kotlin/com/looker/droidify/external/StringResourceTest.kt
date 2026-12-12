package com.looker.droidify.external

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The app name read out of a strings file, as projects really write it. */
class StringResourceTest {

    @Test
    fun `a string that declares translatable before its name is found`() {
        val xml = """<resources><string translatable="false" name="app_name">LeanbackAssistant</string></resources>"""
        assertEquals("LeanbackAssistant", stringResourceValue(xml, "app_name"))
    }

    @Test
    fun `a value in a CDATA wrapper is its text`() {
        val xml = """<resources><string translatable="false" name="app_name"><![CDATA[SmartTube]]></string></resources>"""
        assertEquals("SmartTube", stringResourceValue(xml, "app_name"))
    }

    @Test
    fun `another string with a similar name is not taken`() {
        val xml = """<resources><string name="app_name_long">Long</string><string name="app_name">Short</string></resources>"""
        assertEquals("Short", stringResourceValue(xml, "app_name"))
    }

    @Test
    fun `a reference to another string gives no name`() {
        val xml = """<resources><string name="app_name">@string/other</string></resources>"""
        assertNull(stringResourceValue(xml, "app_name"))
    }
}
