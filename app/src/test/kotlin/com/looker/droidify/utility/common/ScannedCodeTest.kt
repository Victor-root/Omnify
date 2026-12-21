package com.looker.droidify.utility.common

import android.content.Intent
import com.looker.droidify.compose.repoEdit.parseRepoLink
import com.looker.droidify.data.backup.BackupCategory
import com.looker.droidify.external.parseExternalSource
import com.looker.droidify.transfer.pairDeviceLink
import com.looker.droidify.transfer.sendDataLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What [scannedCodeIntent] makes of the QR codes people actually point the scanner at. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ScannedCodeTest {

    @Test
    fun `a project page a browser made a code of is shared to the app`() {
        val intent = scannedCodeIntent("https://github.com/Victor-root/Melyxar")!!
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("https://github.com/Victor-root/Melyxar", intent.sharedSource()!!.url)
    }

    @Test
    fun `a project's subpage still names the project`() {
        val intent = scannedCodeIntent("https://codeberg.org/owner/app/releases?tab=latest")!!
        assertEquals("https://codeberg.org/owner/app/releases", intent.sharedSource()!!.url)
    }

    @Test
    fun `a project on any forge is shared to the app`() {
        val projects = mapOf(
            "https://gitlab.com/group/subgroup/app" to ("group/subgroup" to "app"),
            "https://gitlab.com/group/app/-/releases" to ("group" to "app"),
            "https://codeberg.org/owner/app" to ("owner" to "app"),
            "https://git.example.org/owner/app" to ("owner" to "app"),
            "https://github.com/owner/app/tree/main/src" to ("owner" to "app"),
        )
        for ((code, project) in projects) {
            val intent = scannedCodeIntent(code)!!
            assertEquals(Intent.ACTION_SEND, intent.action)
            val ref = parseExternalSource(intent.sharedSource()!!.url)!!
            assertEquals(code, project, ref.owner to ref.repo)
        }
    }

    @Test
    fun `an account on a forge is shared to the app`() {
        for (code in listOf("https://github.com/Victor-root", "https://codeberg.org/someone", "https://gitlab.com/group")) {
            val intent = scannedCodeIntent(code)!!
            assertEquals(Intent.ACTION_SEND, intent.action)
            assertEquals(code, intent.sharedSource()!!.url)
        }
    }

    @Test
    fun `the site's add page hands its project to the app`() {
        for (page in listOf("add", "add.html")) {
            val code = "https://victor-root.github.io/Omnify/$page?url=https%3A%2F%2Fgithub.com%2FVictor-root%2FMelyxar"
            val deeplink = scannedCodeIntent(code)!!.deeplinkType() as DeeplinkType.AddExternalSource
            assertEquals("https://github.com/Victor-root/Melyxar", deeplink.draft.url)
        }
    }

    @Test
    fun `the site's repo page hands its repository to the app`() {
        val code = "https://victor-root.github.io/Omnify/repo.html#fdroidrepos://example.org/fdroid/repo?fingerprint=ABCD"
        val deeplink = scannedCodeIntent(code)!!.deeplinkType() as DeeplinkType.AddRepository
        assertEquals("https://example.org/fdroid/repo?fingerprint=ABCD", deeplink.address)
    }

    @Test
    fun `a repository's own code adds the repository`() {
        val withFingerprint = scannedCodeIntent("https://f-droid.org/repo?fingerprint=43238D512C1E5EB2D6569F4A3AFBF5523418B82E0A3ED1552770ABB9A9C9CCAB")!!
        assertEquals(
            "https://f-droid.org/repo?fingerprint=43238D512C1E5EB2D6569F4A3AFBF5523418B82E0A3ED1552770ABB9A9C9CCAB",
            (withFingerprint.deeplinkType() as DeeplinkType.AddRepository).address,
        )
        val plain = scannedCodeIntent("https://apt.izzysoft.de/fdroid/repo")!!
        assertEquals("https://apt.izzysoft.de/fdroid/repo", (plain.deeplinkType() as DeeplinkType.AddRepository).address)
    }

    @Test
    fun `a private repository's login rides along to the add screen`() {
        val code = "https://alice:s%3Dcret@repo.example.org/fdroid/repo?fingerprint=ABCD"
        val address = (scannedCodeIntent(code)!!.deeplinkType() as DeeplinkType.AddRepository).address
        val link = parseRepoLink(address)!!
        assertEquals("https://repo.example.org/fdroid/repo", link.address)
        assertEquals("ABCD", link.fingerprint)
        assertEquals("alice", link.username)
        assertEquals("s=cret", link.password)
    }

    @Test
    fun `a repository link from the site carries its username and fingerprint`() {
        val code = "https://victor-root.github.io/Omnify/repo.html#fdroidrepos://alice@repo.example.org/private?fingerprint=ABCD"
        val address = (scannedCodeIntent(code)!!.deeplinkType() as DeeplinkType.AddRepository).address
        val link = parseRepoLink(address)!!
        assertEquals("https://repo.example.org/private", link.address)
        assertEquals("alice", link.username)
        assertEquals("ABCD", link.fingerprint)
    }

    @Test
    fun `a login makes it a repository whatever its path`() {
        val intent = scannedCodeIntent("https://alice@files.example.org/team/apps")!!
        assertEquals("https://alice@files.example.org/team/apps", (intent.deeplinkType() as DeeplinkType.AddRepository).address)
    }

    @Test
    fun `a project named repo is still a project`() {
        assertEquals(Intent.ACTION_SEND, scannedCodeIntent("https://github.com/someone/repo")!!.action)
    }

    @Test
    fun `links the app already opens open as they would`() {
        val app = scannedCodeIntent("https://f-droid.org/packages/org.adaway/")!!.deeplinkType() as DeeplinkType.AppDetail
        assertEquals("org.adaway", app.packageName)
        val badge = scannedCodeIntent("omnify://add?url=github.com/Victor-root/Omnify")!!.deeplinkType()
        assertTrue(badge is DeeplinkType.AddExternalSource)
    }

    @Test
    fun `the code another device shows to receive its data opens the send dialog with it`() {
        val deeplink = scannedCodeIntent(sendDataLink("1234 5678"))!!.deeplinkType() as DeeplinkType.SendData
        assertEquals("12345678", deeplink.code)
        assertTrue(deeplink.wanted.isEmpty())
    }

    @Test
    fun `what the receiving device asks for comes with its code`() {
        val wanted = setOf(BackupCategory.REPOSITORIES, BackupCategory.EXTERNAL_SOURCES)
        val deeplink = scannedCodeIntent(sendDataLink("1234 5678", wanted))!!.deeplinkType() as DeeplinkType.SendData
        assertEquals(wanted, deeplink.wanted)
    }

    @Test
    fun `a receiving device cannot ask for the GitHub token`() {
        val deeplink = scannedCodeIntent("omnify://transfer?code=12345678&what=github_token,favourites,nonsense")!!
            .deeplinkType() as DeeplinkType.SendData
        assertEquals(setOf(BackupCategory.FAVOURITES), deeplink.wanted)
    }

    @Test
    fun `the code another device shows to pair opens the pairing with it`() {
        val deeplink = scannedCodeIntent(pairDeviceLink("8765 4321"))!!.deeplinkType() as DeeplinkType.PairDevice
        assertEquals("87654321", deeplink.code)
    }

    @Test
    fun `a transfer link with no usable code is turned away`() {
        assertNull(scannedCodeIntent("omnify://transfer?code=12"))
        assertNull(scannedCodeIntent("omnify://transfer"))
    }

    @Test
    fun `a code that names nothing to add is turned away`() {
        assertNull(scannedCodeIntent("WIFI:T:WPA;S:Home;P:secret;;"))
        assertNull(scannedCodeIntent("hello"))
        assertNull(scannedCodeIntent("https://example.org"))
        assertNull(scannedCodeIntent("   "))
    }
}
