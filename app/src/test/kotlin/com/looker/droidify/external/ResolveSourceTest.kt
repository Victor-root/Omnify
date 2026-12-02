package com.looker.droidify.external

import com.looker.droidify.datastore.Settings
import com.looker.droidify.datastore.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Which forge a self-hosted address runs, the way framagit.org (a GitLab) answers: Gitea's API address
 * leads to the sign-in page, which loads fine, and only GitLab's own API describes the project.
 */
class ResolveSourceTest {

    @TempDir
    lateinit var cacheDir: File

    private val settingsRepository = mockk<SettingsRepository>().also {
        coEvery { it.getInitial() } returns Settings()
    }

    private fun apiAnswering(answer: (path: String) -> Pair<HttpStatusCode, String>) = ExternalApi(
        httpClient = HttpClient(
            MockEngine { request ->
                val (status, body) = answer(request.url.encodedPath)
                respond(body, status, headersOf(HttpHeaders.ContentType, "text/html"))
            },
        ),
        settingsRepository = settingsRepository,
        responseCache = ConditionalGetCache(cacheDir),
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    )

    private val gitlab by lazy {
        apiAnswering { path ->
            when (path) {
                "/api/v4/projects/framasoft%2Fpeertube%2Fmobile-application" ->
                    HttpStatusCode.OK to """{"path_with_namespace":"framasoft/peertube/mobile-application"}"""
                else -> HttpStatusCode.OK to "<!DOCTYPE html><title>Sign in · GitLab</title>"
            }
        }
    }

    @Test
    fun `a GitLab's sign-in page is not taken for a Forgejo`() = runTest {
        assertEquals(
            ExternalSourceRef(SourceProvider.GITLAB, "framagit.org", "framasoft/peertube", "mobile-application"),
            gitlab.resolveSource("https://framagit.org/framasoft/peertube/mobile-application/-/releases"),
        )
    }

    @Test
    fun `a Forgejo describing the project is one`() = runTest {
        val forgejo = apiAnswering { path ->
            when (path) {
                "/api/v1/repos/PeterCxy/OpenEUICC" -> HttpStatusCode.OK to """{"name":"OpenEUICC"}"""
                else -> HttpStatusCode.NotFound to "{}"
            }
        }
        assertEquals(
            ExternalSourceRef(SourceProvider.CODEBERG, "gitea.angry.im", "PeterCxy", "OpenEUICC"),
            forgejo.resolveSource("gitea.angry.im/PeterCxy/OpenEUICC"),
        )
    }

    @Test
    fun `a host that describes no project is neither`() = runTest {
        assertNull(gitlab.resolveSource("https://framagit.org/framasoft/nothing-here"))
    }
}
