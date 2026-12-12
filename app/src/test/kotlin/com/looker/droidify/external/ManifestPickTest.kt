package com.looker.droidify.external

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Which manifests are read for an app's name and icon, when a project has more modules than are looked at. */
class ManifestPickTest {

    private fun manifest(module: String) = "$module/src/main/AndroidManifest.xml"

    @Test
    fun `an app module called after the project is read among many libraries`() {
        val libraries = listOf("chatkit", "common", "doubletapplayerview", "filepicker-lib", "fragment-1.1.0", "leanback-1.0.0")
        val paths = (libraries + listOf("leanbackassistant", "slidableactivity", "smarttubetv")).map(::manifest) +
            "leanbackassistant/src/main/res/mipmap-hdpi/ic_launcher.png" +
            "smarttubetv/src/main/res/mipmap-nodpi/app_icon.png"

        val picked = pickManifestPaths(paths, "SmartTube")

        assertEquals(manifest("smarttubetv"), picked.first())
        assertTrue(picked.size <= 8)
    }

    @Test
    fun `the usual app module still comes first`() {
        val paths = listOf(manifest("library"), manifest("app"), manifest("appname-core"))
        assertEquals(manifest("app"), pickManifestPaths(paths, "appname").first())
    }

    @Test
    fun `a module with a launcher icon comes before one without when none is called after the project`() {
        val paths = listOf(manifest("core"), manifest("ui"), "ui/src/main/res/mipmap-xxhdpi/ic_launcher.png")
        assertEquals(manifest("ui"), pickManifestPaths(paths, "unrelated").first())
    }
}
