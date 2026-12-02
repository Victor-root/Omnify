package com.looker.droidify.external

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A pasted address on a host no public provider owns can be a self-hosted Gitea/Forgejo, whose projects
 * are always owner/repo, or a self-hosted GitLab, whose projects can sit in nested groups. The address is
 * read both ways and [ExternalApi.resolveSource] keeps the one the host answers to.
 */
class SourceAddressTest {

    @Test
    fun `a self-hosted address is first read as a flat Gitea owner and repo`() {
        assertEquals(
            ExternalSourceRef(null, "framagit.org", "framasoft", "peertube"),
            parseExternalSource("https://framagit.org/framasoft/peertube/mobile-application"),
        )
        assertEquals(
            ExternalSourceRef(null, "gitea.angry.im", "PeterCxy", "OpenEUICC"),
            parseExternalSource("gitea.angry.im/PeterCxy/OpenEUICC/releases"),
        )
    }

    @Test
    fun `read as GitLab, the whole path names the project`() {
        assertEquals(
            ExternalSourceRef(SourceProvider.GITLAB, "framagit.org", "framasoft/peertube", "mobile-application"),
            parseSelfHostedGitlabSource("https://framagit.org/framasoft/peertube/mobile-application/-/releases"),
        )
        assertEquals(
            ExternalSourceRef(SourceProvider.GITLAB, "framagit.org", "android1", "etagere"),
            parseSelfHostedGitlabSource("framagit.org/android1/etagere.git"),
        )
    }

    @Test
    fun `a public host is never read as a self-hosted GitLab`() {
        assertNull(parseSelfHostedGitlabSource("https://github.com/owner/repo"))
        assertNull(parseSelfHostedGitlabSource("owner/repo"))
    }

    @Test
    fun `public hosts keep their own reading`() {
        assertEquals(
            ExternalSourceRef(SourceProvider.GITLAB, "", "group/subgroup", "repo"),
            parseExternalSource("https://gitlab.com/group/subgroup/repo/-/releases"),
        )
        assertEquals(
            ExternalSourceRef(SourceProvider.GITHUB, "", "owner", "repo"),
            parseExternalSource("owner/repo"),
        )
    }

    @Test
    fun `a project nested in groups gets one web segment per group`() {
        val app = ExternalApp(
            provider = SourceProvider.GITLAB,
            host = "framagit.org",
            owner = "framasoft/peertube",
            repo = "mobile-application",
        )
        assertEquals("https://framagit.org/framasoft/peertube/mobile-application", app.webUrl)
        assertEquals("https://framagit.org/framasoft/peertube/mobile-application/-/releases", app.releasesUrl)
        assertEquals(
            "https://framagit.org/framasoft/peertube/mobile-application/-/raw/HEAD/",
            app.readmeBaseUrl,
        )
    }
}
