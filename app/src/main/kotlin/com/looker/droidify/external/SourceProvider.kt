package com.looker.droidify.external

import kotlinx.serialization.Serializable

/**
 * A code-hosting platform Droidify can track release APKs from (Obtainium-style). Each provider
 * exposes a slightly different releases REST API; [ExternalApi] normalises them to a common
 * [Release].
 */
@Serializable
enum class SourceProvider(val label: String) {
    GITHUB("GitHub"),
    GITLAB("GitLab"),
    CODEBERG("Codeberg"),
}

/** The host a provider is reached at when a source names no instance of its own, i.e. the platform's
 *  own public one, as opposed to a self-hosted Gitea/Forgejo or GitLab. See [ExternalApp.effectiveHost]
 *  and [ExternalAccount.effectiveHost], which is what nearly every caller wants; this bare form is for
 *  the one case with neither yet, resolving an account URL whose provider is still being guessed. */
fun publicHost(provider: SourceProvider): String = when (provider) {
    SourceProvider.GITHUB -> "github.com"
    SourceProvider.GITLAB -> "gitlab.com"
    SourceProvider.CODEBERG -> "codeberg.org"
}

/** A parsed reference to a project: enough to build API + web URLs (after the host is known). */
data class ExternalSourceRef(
    /** Null when the host isn't a known public provider — the caller probes the instance
     *  (self-hosted Gitea/Forgejo) to resolve the actual [SourceProvider]. */
    val provider: SourceProvider?,
    /** "" for a provider's public host; the instance host (e.g. "git.example.org") otherwise. */
    val host: String,
    val owner: String,
    val repo: String,
)

/** A parsed reference to a whole account (a user or org), not a single repo: e.g.
 *  `github.com/owner`. Used for the "all my apps" account source. */
data class ExternalAccountRef(
    val provider: SourceProvider?,
    val host: String,
    val owner: String,
)

/**
 * Parses an account URL (owner only, no repo): `github.com/owner`, `https://github.com/owner`,
 * `codeberg.org/owner`, `gitlab.com/group`, a self-hosted `git.example.org/owner`, or a bare `owner`
 * (assumed GitHub). Returns null when no owner can be found. Only the first path segment is taken as the
 * owner, so this is meant as a fallback after [parseExternalSource] (which handles owner/repo) fails.
 */
fun parseAccountSource(input: String): ExternalAccountRef? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null

    val withoutScheme = trimmed.substringAfter("://", trimmed)
    val firstSegment = withoutScheme.substringBefore('/').lowercase()
    val hasHost = firstSegment.contains('.')

    val provider: SourceProvider? = when {
        "github.com" in firstSegment -> SourceProvider.GITHUB
        "gitlab.com" in firstSegment -> SourceProvider.GITLAB
        "codeberg.org" in firstSegment -> SourceProvider.CODEBERG
        !hasHost -> SourceProvider.GITHUB
        else -> null
    }
    val host = if (provider == null) firstSegment else ""

    var path = if (hasHost) withoutScheme.substringAfter('/', "") else withoutScheme
    path = path
        .removePrefix("users/")
        .removePrefix("orgs/")
        .substringBefore("/-/")

    val owner = path.split('/').firstOrNull { it.isNotBlank() }?.removeSuffix(".git")
    if (owner.isNullOrBlank()) return null
    return ExternalAccountRef(provider, host, owner)
}

/**
 * Detects the provider and `owner/repo` from the many URL forms a user might paste:
 *  - `github.com/owner/repo`, `https://github.com/owner/repo/releases`, `owner/repo` (assumed GitHub)
 *  - `gitlab.com/group/subgroup/repo`, `gitlab.com/owner/repo/-/releases`
 *  - `codeberg.org/owner/repo`
 *
 * For GitLab the project path can be nested (groups), so everything before the last segment is kept
 * as [ExternalSourceRef.owner]. Any other host comes back with no provider, read as a self-hosted
 * Gitea/Forgejo until [ExternalApi.resolveSource] asks it. Returns null when no `owner/repo` pair can
 * be found.
 */
fun parseExternalSource(input: String): ExternalSourceRef? {
    val address = SourceAddress.of(input) ?: return null
    val provider: SourceProvider? = when {
        "github.com" in address.firstSegment -> SourceProvider.GITHUB
        "gitlab.com" in address.firstSegment -> SourceProvider.GITLAB
        "codeberg.org" in address.firstSegment -> SourceProvider.CODEBERG
        // A bare "owner/repo" with no host is assumed to be GitHub (the most common case).
        !address.hasHost -> SourceProvider.GITHUB
        // Any other host is a possible self-hosted instance; the caller probes which forge it runs
        // ([ExternalApi.resolveSource]). The host is kept so the probe and later API calls can reach it.
        else -> null
    }
    val host = if (provider == null) address.firstSegment else ""
    return projectRef(provider, host, address.segments)
}

/**
 * [input], an address on a host no public provider owns, read as a project on a self-hosted GitLab
 * rather than as [parseExternalSource]'s flat Gitea/Forgejo owner/repo: its whole path names the
 * project, nested groups included. Null when [input] names no such host or no project.
 */
fun parseSelfHostedGitlabSource(input: String): ExternalSourceRef? {
    val ref = parseExternalSource(input)?.takeIf { it.provider == null } ?: return null
    return projectRef(SourceProvider.GITLAB, ref.host, SourceAddress.of(input)?.segments.orEmpty())
}

/**
 * The project [segments] name on [provider]. GitLab nests groups (owner can be "group/subgroup"), so
 * everything before the last segment is the owner; GitHub, Codeberg and Gitea/Forgejo (a still unknown
 * provider is assumed to be one) use a flat owner/repo, so the first two segments are taken.
 */
internal fun projectRef(provider: SourceProvider?, host: String, segments: List<String>): ExternalSourceRef? {
    if (segments.size < 2) return null
    val nested = provider == SourceProvider.GITLAB
    val owner = if (nested) segments.dropLast(1).joinToString("/") else segments[0]
    val repo = (if (nested) segments.last() else segments[1]).removeSuffix(".git")
    return if (owner.isBlank() || repo.isBlank()) null else ExternalSourceRef(provider, host, owner, repo)
}

/** A pasted project address split up: its first segment (the host, when [hasHost]) and the path
 *  segments that may name the project, API prefixes and everything from GitLab's "/-/" marker
 *  (e.g. ".../owner/repo/-/releases", never part of the project path) left out. */
private class SourceAddress(val firstSegment: String, val hasHost: Boolean, val segments: List<String>) {
    companion object {
        fun of(input: String): SourceAddress? {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return null
            val withoutScheme = trimmed.substringAfter("://", trimmed)
            val firstSegment = withoutScheme.substringBefore('/').lowercase()
            val hasHost = firstSegment.contains('.')
            val path = (if (hasHost) withoutScheme.substringAfter('/', "") else withoutScheme)
                .removePrefix("repos/")
                .removePrefix("api/v4/projects/")
                .removePrefix("api/v1/repos/")
                .substringBefore("/-/")
            return SourceAddress(firstSegment, hasHost, path.split('/').filter { it.isNotBlank() })
        }
    }
}
