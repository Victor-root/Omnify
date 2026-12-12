package com.looker.droidify.external

import kotlin.test.Test
import kotlin.test.assertEquals

/** Which of a project's launcher icons stands for the app people install. */
class IconRankTest {

    private val smartTube = listOf(
        "smarttubetv/src/main/res/mipmap-nodpi/app_icon.png",
        "smarttubetv/src/stbeta/res/mipmap-nodpi-v30/app_icon.png",
        "smarttubetv/src/stbeta/res/mipmap-nodpi/app_icon.png",
        "smarttubetv/src/stfdroid/res/mipmap-nodpi-v30/app_icon.png",
        "smarttubetv/src/stfdroid/res/mipmap-nodpi/app_icon.png",
        "smarttubetv/src/ststable/res/mipmap-nodpi-v30/app_icon.png",
        "smarttubetv/src/ststable/res/mipmap-nodpi/app_icon.png",
    )

    @Test
    fun `the release flavor's icon wins over the template in main`() {
        assertEquals(
            "smarttubetv/src/ststable/res/mipmap-nodpi/app_icon.png",
            rankIconPaths(smartTube, "app_icon").first(),
        )
    }

    @Test
    fun `main's icon wins over a debug build's`() {
        val paths = listOf(
            "app/src/debug/res/mipmap-xxxhdpi/ic_launcher.png",
            "app/src/main/res/mipmap-xxxhdpi/ic_launcher.png",
        )
        assertEquals("app/src/main/res/mipmap-xxxhdpi/ic_launcher.png", rankIconPaths(paths, "ic_launcher").first())
    }

    @Test
    fun `a single source set still picks its sharpest density`() {
        val paths = listOf(
            "app/src/main/res/mipmap-mdpi/ic_launcher.png",
            "app/src/main/res/mipmap-xxhdpi/ic_launcher.png",
        )
        assertEquals("app/src/main/res/mipmap-xxhdpi/ic_launcher.png", rankIconPaths(paths, null).first())
    }
}
