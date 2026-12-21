package com.looker.droidify.external

import com.looker.droidify.BuildConfig
import com.looker.droidify.data.signerMismatch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * A project tracked as an external app source (Obtainium-style): Droidify fetches its latest release
 * from [provider] and installs / updates the APK directly, without a real F-Droid repository.
 *
 * Persisted as JSON (see [ExternalAppRepository]). [packageName] and [installedTag] are filled in
 * once the user installs a release, so updates can be detected against the latest release tag.
 */
@Serializable
data class ExternalApp(
    val provider: SourceProvider = SourceProvider.GITHUB,
    val owner: String,
    val repo: String,
    /** The instance host, e.g. "git.example.org" for a self-hosted Gitea/Forgejo. Empty means the
     *  provider's public host (github.com / gitlab.com / codeberg.org), so every existing source keeps
     *  working unchanged and old backups deserialize as before. */
    val host: String = "",
    val label: String = repo,
    /** Resolved from the installed APK's manifest; null until first installed. */
    val packageName: String? = null,
    /** Release tag the user last installed (e.g. "v1.2.3"). Kept for display. */
    val installedTag: String? = null,
    /** Most recent release tag seen on the provider (of a release that ships an APK). For display. */
    val latestTag: String? = null,
    /** Identity of the APK file the user installed (its upload time / id — see
     *  [com.looker.droidify.external.apkVersionToken]). Updates are tracked against this, not the tag,
     *  so a server-only version bump (new tag, same or no APK) isn't mistaken for an update. Null until
     *  first installed, or for apps installed before APK-token tracking existed. */
    val installedApkToken: String? = null,
    /** The on-device APK's real versionName (from the package manager), captured at the same moment
     *  as [installedTag]/[installedApkToken] — i.e. only once the install actually succeeded. Used to
     *  tell a genuinely up-to-date record apart from a stale one (e.g. the recorded install never
     *  really landed, or the app was since replaced by another install source): see [hasUpdateGiven].
     *  Null for apps installed before this was tracked, which makes them self-heal through the same
     *  fallback the very first time [hasUpdateGiven] runs. */
    val installedVersionName: String? = null,
    /** Identity of the APK in the latest release that actually ships one. */
    val latestApkToken: String? = null,
    /** File name of the APK in the latest release (e.g. "GlassKeep-1.5.0.apk"), shown as the "latest
     *  APK" line — universal across repos and often the real APK version when the tag isn't. */
    val latestApkName: String? = null,
    /** Size in bytes of the APK in the latest release, for the hero card's "Taille" stat — mirrors the
     *  F-Droid catalogue's APK size stat. Null when not yet known or the provider doesn't expose it
     *  (GitLab's release link assets carry no size). */
    val latestApkSize: Long? = null,
    /** Direct download URL of the APK [latestApkName] refers to — captured for free alongside the other
     *  latest* fields whenever a release is fetched (it's already part of that same response), instead
     *  of costing a dedicated network call later. Used to read the APK's real signing certificate via a
     *  cheap HTTP range request ([com.looker.droidify.utility.apk.ApkSigningBlockReader]) and cross-check
     *  it against whatever's actually installed under [packageName] — the same package-name-collision
     *  risk the F-Droid catalogue can hit (a de-Googled fork sharing an app's real package id, say), just
     *  without an index to compare against ahead of time. Null for sources added before this existed,
     *  which simply skip that check until their next refresh backfills it. */
    val latestApkUrl: String? = null,
    /** Epoch millis of the latest release's APK publication date (from the release asset's `updated_at`),
     *  captured alongside the other latest-* fields so the app can be ranked in the "recently updated"
     *  discovery row next to catalogue apps. Null for sources added before this existed (backfilled on
     *  their next refresh) or when the date couldn't be parsed. */
    val latestReleaseAt: Long? = null,
    /** What this source does with its repository's pre-releases, chosen on the app's own page. */
    val prereleases: PrereleaseMode = PrereleaseMode.HIDDEN,
    /** Optional regex matched against APK file names to choose which APK to install when a release
     *  ships several (e.g. per-ABI splits). Empty/null = pick automatically by device architecture. */
    val apkFilter: String? = null,
    /** Optional comma-separated keywords matched (plain substring, case-insensitive) against a
     *  release's tag and title; any match is skipped when picking a release, whatever [prereleases]
     *  says and even when the provider's own release isn't flagged as a
     *  pre-release. For sources whose automated publishing doesn't reliably set that flag on unstable
     *  builds (e.g. a browser that ships its Nightly/Beta channel as a plain GitHub release).
     *  Empty/null = no extra filtering beyond [prereleases]. */
    val versionExcludeFilter: String? = null,
    /** Optional comma-separated keywords matched the same way as [versionExcludeFilter], but keeping
     *  only the releases that contain one: pins the source to one app of a repository publishing
     *  several in the same release stream (ente-io/ente's "auth-v…", "photos-v…", "locker-v…"). Filled
     *  in by the app picker when such a repository is added (see [releaseFamilies]).
     *  Empty/null = every release. */
    val versionIncludeFilter: String? = null,
    /** Whether this source is active. Disabled sources are hidden from the External tab and updates,
     *  and skipped when checking for new releases — exactly like a disabled F-Droid repository. */
    val enabled: Boolean = true,
    /** The [label] is a user-set custom name; when true it isn't overwritten by the installed app's
     *  on-device name. */
    val nameOverridden: Boolean = false,
    /** "Track only": keep this source up to date but don't surface its updates (Updates tab and update
     *  notifications) — useful for apps the user updates by other means. */
    val muteUpdates: Boolean = false,
    /** A launcher icon found in the source repo's `res/` tree (a raster PNG/WebP), shown *before* the
     *  app is installed so the card has the real icon, not just the account avatar. Null until detected
     *  or when the repo ships only vector/adaptive icons (then we fall back to the avatar). */
    val repoIconUrl: String? = null,
    /** True when [repoIconUrl] was chosen by the user via the icon picker, so auto-detection on refresh
     *  won't overwrite their choice (mirrors [nameOverridden]). */
    val iconOverridden: Boolean = false,
    /** Whether the repo has already been scanned for an icon. Stops a repo that ships only vector/
     *  adaptive icons (so [repoIconUrl] stays null) from being re-scanned on every refresh. */
    val iconChecked: Boolean = false,
    /** Whether the repo has already been scanned for an `<adaptive-icon>` to compose (see
     *  [AdaptiveIconComposer]), which is a separate question from [iconChecked]: a source scanned before
     *  that existed found a flat raster, marked itself checked, and would otherwise never look for the
     *  real icon at all. Defaulting to false gives every already-tracked source exactly one more scan. */
    val adaptiveIconChecked: Boolean = false,
    /** True when the source repo's manifest declares Android TV support (the leanback launcher /
     *  uses-feature), detected from the repo without downloading the APK. Drives the "Made for TV" row. */
    val supportsTelevision: Boolean = false,
    /** Whether the repo has already been scanned for TV support, so it's checked at most once (mirrors
     *  [iconChecked]); lets sources added before this existed backfill [supportsTelevision] on refresh. */
    val tvChecked: Boolean = false,
    /** [ExternalAccount.key] of the account this app was auto-discovered from (a whole-account source),
     *  or null for a manually added single-repo source. Apps with an account are managed as one row in
     *  the sources list (the account) instead of individually, and follow the account's enabled state. */
    val accountKey: String? = null,
    /** True for a source Omnify itself ships pre-seeded as a suggestion (see MainComposeActivity),
     *  shown in its own "Omnify's picks" section on the repositories screen instead of the regular
     *  sources list — a hand-picked, growing set of apps worth discovering, distinct from a source the
     *  user added themselves. */
    val curated: Boolean = false,
    /** True for a [curated] source that's part of the Android TV pack (see MainComposeActivity's
     *  curatedTvPack) — grouped into their own "Made for TV" sub-heading within "Omnify's picks" on the
     *  repositories screen, rather than mixed in alphabetically with every other curated pick. Meaningless
     *  when [curated] is false. */
    val curatedTv: Boolean = false,
    /** Which app of the repository this source follows, when the repository publishes several and more
     *  than one is followed (ente-io/ente's Auth and Photos, or nullcpy/rvb whose every release carries
     *  APKs of a dozen different apps). Part of [key], so each followed app is a source of its own,
     *  with its own install, updates, favourite and hidden state. Empty for a source following the
     *  repository as a whole, which is every source added before this existed: their key is unchanged.
     *  Set once when the source is added and never edited afterwards, so the key stays stable even
     *  when the filters pinning the app are changed. */
    val variant: String = "",
    /** The APK last read for an icon to draw into [ExternalIconCache] and a name ([apkLabel]) for want
     *  of anything better before installing (see ExternalRefresher.readApkIconAndName): set whether or
     *  not that worked, so the same APK is never read twice, and only a new release is tried again. */
    val apkReadFrom: String? = null,
    /** The app's own name, as its APK declares it in the device's language ("Ricardo nem lopot" where
     *  the file only says rikardo-nemlopot-smart123s). Null until read. See [uninstalledLabel]. */
    val apkLabel: String? = null,
    /** The signing certificates (SHA-256, lower-case hex) of the APK at [apkSignersFrom], read from its
     *  signing block. Empty while unknown. What tells this source's own build from another one installed
     *  under the same package name: see [isForeignCopy]. */
    val latestApkSigners: List<String> = emptyList(),
    /** The APK [latestApkSigners] was read from (or tried, should the read have failed), so the same APK
     *  is never read twice. */
    val apkSignersFrom: String? = null,
    /** The language the name read from the repository was read in (see ExternalApi.nameLanguage), so
     *  a source whose name was read in another, or before names were read translated, reads it again.
     *  Null until read. */
    val nameLanguage: String? = null,
) {
    /** The host actually called: [host] when set, otherwise the provider's public default. */
    val effectiveHost: String
        get() = host.ifEmpty { publicHost(provider) }

    /** Stable identity for lists / de-duplication (provider- and host-scoped, so the same owner/repo on
     *  two instances stays distinct, and [variant]-scoped, so two apps followed in one repository do
     *  too). Keeps the old format for public sources so existing data matches. */
    val key: String
        get() = if (variant.isEmpty()) repoKey else "$repoKey$VARIANT_SEPARATOR$variant"

    /** [key] without the [variant]: the repository itself, shared by every app followed in it. */
    val repoKey: String
        get() = if (host.isEmpty()) {
            "${provider.name}/$owner/$repo"
        } else {
            "${provider.name}/$host/$owner/$repo"
        }

    /** The name shown when there is nothing better: the app's own within its repository for one app
     *  among several ([variant]), the repository's otherwise, both made readable. */
    val defaultLabel: String get() = prettifyRepoName(variant.ifEmpty { repo })

    /** Whether [label] is still one Omnify picked rather than the user or the installed app: then
     *  [uninstalledLabel] may replace it. */
    val hasAutomaticLabel: Boolean
        get() = !nameOverridden && (label == defaultLabel || label == apkLabel)

    /**
     * The name to show while the app isn't installed: its own ([apkLabel]), unless another app followed
     * in the same repository already goes by it, which would leave them impossible to tell apart
     * (nullcpy/rvb's three Google Maps builds all call themselves "Ungoogled Maps"). [defaultLabel],
     * read off the file names, otherwise.
     */
    fun uninstalledLabel(followed: List<ExternalApp>): String {
        val name = apkLabel ?: return defaultLabel
        val taken = followed
            .filter { it.repoKey == repoKey && it.key != key }
            .any { name.equals(it.apkLabel, ignoreCase = true) || name.equals(it.label, ignoreCase = true) }
        return if (taken) defaultLabel else name
    }

    /** "owner/repo", shown in the UI. */
    val path: String get() = "$owner/$repo"

    /** [path] for use inside a URL, where a name has to stay a name (see [urlPathSegment]). Every
     *  address built below goes through this rather than [path]. */
    internal val repoPath: String get() = repoPath(owner, repo)

    /** [repoPath] as the forge's own web pages spell it: a GitLab project nested in groups takes one
     *  segment per group there, while its API wants the whole path in one ([gitlabProjectPath]). */
    private val webPath: String
        get() = if (provider == SourceProvider.GITLAB) {
            (owner.split('/') + repo).joinToString("/") { it.urlPathSegment() }
        } else {
            repoPath
        }

    val webUrl: String get() = "https://$effectiveHost/$webPath"

    /** Origin shown in the UI: the provider name for a public host (GitHub / GitLab / Codeberg), or the
     *  actual instance host for a self-hosted source — so a Forgejo at git.example.org isn't labelled
     *  "Codeberg" just because it shares the Gitea API. */
    val sourceLabel: String get() = if (host.isEmpty()) provider.label else host

    /** Branchless raw base for fetching the project's files (README, manifest, build files) and for
     *  loading icons. These clients send a non-browser user-agent, which Gitea's API raw endpoint serves
     *  the real file to. No default-branch lookup is needed. */
    val readmeBaseUrl: String
        get() = when (provider) {
            SourceProvider.GITHUB -> "https://raw.githubusercontent.com/$repoPath/HEAD/"
            SourceProvider.CODEBERG -> "https://$effectiveHost/api/v1/repos/$repoPath/raw/"
            SourceProvider.GITLAB -> "https://$effectiveHost/$webPath/-/raw/HEAD/"
        }

    /** Base the README WebView resolves relative links/images against. It differs from [readmeBaseUrl]
     *  only for Gitea/Forgejo: that API raw endpoint returns an HTML page (not the file) to browser
     *  user-agents like the WebView, so the browser-facing web raw path is used for images to load. */
    val readmeWebBaseUrl: String
        get() = when (provider) {
            SourceProvider.CODEBERG -> "https://$effectiveHost/$webPath/raw/HEAD/"
            else -> readmeBaseUrl
        }

    /** The human-browsable page for a repo-root file (e.g. a changelog) — unlike [readmeBaseUrl],
     *  this is a page meant to be opened in a real browser, not fetched as raw content, so each
     *  provider's own file-viewer path is used instead of its raw-content one. */
    fun fileViewUrl(fileName: String): String = when (provider) {
        SourceProvider.GITHUB -> "https://$effectiveHost/$webPath/blob/HEAD/$fileName"
        SourceProvider.CODEBERG -> "https://$effectiveHost/$webPath/src/branch/HEAD/$fileName"
        SourceProvider.GITLAB -> "https://$effectiveHost/$webPath/-/blob/HEAD/$fileName"
    }

    /** The provider's own "all releases" page — the changelog destination for a repo that documents
     *  its changes only through release notes rather than a checked-in CHANGELOG-style file (see
     *  [com.looker.droidify.external.ExternalApi.fetchChangelogUrl]). */
    val releasesUrl: String
        get() = when (provider) {
            SourceProvider.GITLAB -> "https://$effectiveHost/$webPath/-/releases"
            SourceProvider.GITHUB, SourceProvider.CODEBERG -> "https://$effectiveHost/$webPath/releases"
        }

    /**
     * A logo to show *before* the app is installed: the source account's avatar. GitHub exposes a
     * stable per-owner avatar at `github.com/<owner>.png` (for AdAway that's the AdAway logo). The
     * other providers have no equally stable by-name URL, so we fall back to a placeholder until the
     * app is installed (then the real launcher icon is used).
     */
    val iconUrl: String?
        get() = when {
            provider == SourceProvider.GITHUB && host.isEmpty() ->
                "https://github.com/${owner.urlPathSegment()}.png"
            else -> null
        }

    /**
     * A different APK than the one installed is available. Compared by APK identity (the file itself),
     * so a new release tag with no new APK doesn't count. Falls back to the release tag only for apps
     * installed before APK-token tracking existed (their token is backfilled on the next install).
     *
     * A token/tag difference alone doesn't always mean a real update, though: a release can ship more
     * than one APK for the same version under different file names (confirmed real: Magisk's GitHub
     * release carries both "app-debug.apk" and "Magisk-v30.7.apk" side by side) — [installedApkToken]
     * then just reflects *which of those files* got picked at install time, not a genuinely different
     * version, so a since-fixed selection heuristic (or a filter change) can otherwise wave a false
     * "update available" forever at everyone who installed before the fix, even though reinstalling
     * would fetch the exact same version again. That specific case is only genuinely ambiguous when the
     * release TAG itself is unchanged too (the same published release, just a different asset picked
     * from it) — so the version-name-label agreement above is trusted to suppress the update only then,
     * never on its own. Trusting it unconditionally previously hid a real update whenever two different
     * releases' dotted version labels happened to collapse to the same string (confirmed real: a
     * project tagging build-iteration rebuilds "v8.7.3-1"/"v8.7.3-2" without bumping the app's own
     * versionName — the hyphenated suffix isn't part of the dotted-version extraction, so both tags
     * reduce to the identical "8.7.3" label despite being genuinely different releases with genuinely
     * different APKs). The label must fall back from the APK file name to the release tag when the file
     * name carries no version at all (via [releaseVersionLabel], the same fallback every other version
     * label in the app already uses). Otherwise this comparison can never agree (confirmed real:
     * Brave's GitHub APKs are named per architecture with no version in the file name at all, e.g.
     * "Bravearm64Universal.apk"), which silently disables this whole suppression and turns any
     * re-uploaded-but-unchanged release (the same tag and version, just a replaced asset) into a
     * permanent false "update available".
     */
    val hasUpdate: Boolean
        get() {
            val tokenOrTagChanged = when {
                installedApkToken != null && latestApkToken != null ->
                    installedApkToken != latestApkToken
                installedTag != null && latestTag != null -> latestTag != installedTag
                else -> false
            }
            if (!tokenOrTagChanged) return false
            val sameRelease = installedTag != null && installedTag == latestTag
            val installedLabel = installedVersionName
            val latestLabel = releaseVersionLabel(latestApkName, latestTag).takeIf { it.isNotEmpty() }
            val sameLabel = installedLabel != null && latestLabel != null &&
                installedLabel.equals(latestLabel, ignoreCase = true)
            return !(sameRelease && sameLabel)
        }

    /**
     * Whether the copy of [packageName] sitting on the device right now is the one this source put
     * there: an install was recorded, and the version that install left behind is still the version the
     * package manager reports ([currentInstalledVersionName], read live rather than trusted from the
     * record). Anything else means the record has drifted from reality: installed before the source
     * was tracked, an install that never really landed, or the app since replaced from somewhere else.
     *
     * Says nothing about whether the source is [enabled] or [muteUpdates]d. This is a statement about
     * where the installed copy came from, and turning a source off doesn't change that; what it decides
     * is which side owns the app's updates (see [com.looker.droidify.data.hasCatalogueUpdate]), and
     * handing an app back to the catalogue because its source was muted is how a "newer" version that
     * is really an older one gets offered.
     */
    fun ownsInstalled(currentInstalledVersionName: String?): Boolean =
        (installedApkToken != null || installedTag != null) &&
            currentInstalledVersionName != null &&
            currentInstalledVersionName == installedVersionName

    /**
     * Whether the copy installed under [packageName], signed by [installedSigner], is another build than
     * this source's: none of [latestApkSigners] signed it. A modified app published under the original's
     * package name (nullcpy/rvb's Gboard, next to Google's own) is the common case. Such a copy is not
     * this source's app: it neither lends it its name and icon nor counts as installed for it, and
     * installing this source's build asks to uninstall it first. False while either side is unknown.
     */
    fun isForeignCopy(installedSigner: String?): Boolean = signerMismatch(installedSigner, latestApkSigners)

    /**
     * The APK the installed copy's certificate is checked against: the release this source installed,
     * found in [history] by its tag, while that copy is still the one on the device
     * ([ownsInstalled]); the offered release otherwise. Checked against the offered release alone, a
     * pre-release installed on purpose read as signed by the wrong key whenever the project signs its
     * development builds with another one than its stable releases.
     */
    fun certificateApkUrl(history: List<Release>?, currentInstalledVersionName: String?): String? {
        val tag = ownInstalledTag(currentInstalledVersionName) ?: return latestApkUrl
        return history?.firstOrNull { it.tag == tag }?.apkDownloadUrl(filter = apkFilter) ?: latestApkUrl
    }

    /** The tag of the release on the device, when this source installed it and it is still there
     *  ([ownsInstalled]): what names it exactly, where its version name may match several releases
     *  (a run of betas of one version) or none (a nightly). */
    fun ownInstalledTag(currentInstalledVersionName: String?): String? =
        installedTag?.takeIf { ownsInstalled(currentInstalledVersionName) }

    /**
     * Same as [hasUpdate], but also catches a record that doesn't actually reflect what's on the
     * device right now — either because it was installed before its source was tracked (or before
     * APK-token tracking existed), or because the recorded install never really landed (e.g. a system
     * install that silently failed, most commonly a signing-key conflict with a copy installed by
     * another client) and [installedTag]/[installedApkToken]/[installedVersionName] were left pointing
     * at a version that was never actually applied.
     *
     * Falls back to comparing [currentInstalledVersionName] (the on-device APK's real versionName,
     * read from the package manager right now) against the latest release's version whenever it
     * disagrees with our own recorded [installedVersionName] — that mismatch is exactly what "the
     * record doesn't match reality" looks like. When they agree, [hasUpdate]'s provenance-based check
     * is more precise and is trusted as-is (it correctly ignores a tag-only bump that ships no new APK).
     */
    fun hasUpdateGiven(currentInstalledVersionName: String?): Boolean {
        val latestVersion = latestDottedVersion
        val installedVersion = currentInstalledVersionName?.let(::installedVersionOrNull)
        // Going backwards is never an update, whatever the records say. This happens for real: a
        // project whose newest build reaches other channels first (Brave ships to Play while the
        // matching GitHub release is still a pre-release, which a source that excludes pre-releases
        // rightly ignores) leaves the newest *visible* release older than what is installed. Offering
        // it would push the user down a version, and Android would refuse the install anyway.
        if (latestVersion != null && installedVersion != null &&
            compareVersionStrings(latestVersion, installedVersion) < 0
        ) {
            return false
        }
        if (ownsInstalled(currentInstalledVersionName)) {
            return hasUpdate
        }
        // Both sides have to be real version numbers to be worth comparing. They used to fall back to
        // the raw APK file name when it carried no version, which then got compared to a version
        // number as text: "BraveMonoarm64.apk" against "1.93.130" compares 'B' to '1', and every
        // letter sorts after every digit, so any such release read as newer than anything installed.
        if (latestVersion == null || installedVersion == null) return false
        return compareVersionStrings(latestVersion, installedVersion) > 0
    }

    /**
     * Whether this source is offering an update right now: [hasUpdateGiven], minus the two ways a source
     * opts out of being counted as one. A disabled source is skipped like a disabled repository, and a
     * "track only" source ([muteUpdates]) keeps following new releases but stays out of the Updates tab
     * and its count.
     *
     * The single definition of that rule, so the Updates tab, its badge and the automatic update
     * installer can't disagree about what counts, a disagreement that would either silently install
     * something the user was never shown, or show an update nothing would ever act on. Note that an app
     * that isn't actually installed can never satisfy this: [hasUpdateGiven] takes the on-device version
     * and returns false without one.
     */
    fun isUpdatePending(currentInstalledVersionName: String?): Boolean =
        !offersOtherReleaseChannel && enabled && !muteUpdates &&
            hasUpdateGiven(currentInstalledVersionName)

    /**
     * True when this is Omnify's own built-in source and the release it currently offers belongs to
     * the other release channel: a stable build published while a beta is running, or the reverse.
     *
     * Such a release is not an update, and installing it would not behave like one. Android identifies
     * an app by its applicationId alone, and the beta channel carries a ".beta" suffix, so the two
     * builds are unrelated apps to it: installing one over the other puts a SECOND Omnify on the device
     * instead of replacing the first, leaving the original behind with its data and still offering that
     * same "update" forever — and with automatic updates on, all of it without anyone pressing
     * anything. So this keeps the release out of [isUpdatePending], which is the single definition the
     * Updates tab, its badge and the automatic installer all read, and the migration prompt takes over
     * from there (see MigrationState).
     *
     * The channel is read off the published release's own APK file name and tag, both of which Gradle
     * derives from the build's versionName, so it follows the build rather than any naming done by
     * hand. Either naming the release a beta is enough to call it one: when the two disagree, treating
     * it as a beta is the reading that leaves an actual beta-to-beta update working normally. When
     * neither is known yet, nothing is blocked — an update is never withheld on a guess.
     */
    /**
     * Whether to actively offer the switch, as opposed to merely refusing to treat it as an update.
     *
     * Only ever from a beta. [offersOtherReleaseChannel] is symmetric because the danger is: installing
     * either channel over the other puts a second Omnify on the device, so both sides have to be kept
     * from doing it by mistake. Inviting is not symmetric. A beta is a stop on the way to the stable
     * build and its user is meant to move on; someone on the stable build is where they belong, and
     * pushing a beta at them is neither wanted nor this feature's business — the more so once betas are
     * published as pre-releases, which most sources are set to ignore anyway.
     */
    val offersStableSwitch: Boolean
        get() = RUNNING_BUILD_IS_BETA && offersOtherReleaseChannel

    val offersOtherReleaseChannel: Boolean
        get() {
            if (key != OMNIFY_REPO_KEY) return false
            // Walking the switch through without publishing a release to trigger it (see the build
            // file). Never true in a release build, whatever is passed to the build.
            if (BuildConfig.SIMULATE_CHANNEL_SWITCH) return true
            val published = listOfNotNull(latestApkName, latestTag)
            if (published.isEmpty()) return false
            val publishedIsBeta = published.any { it.contains(BETA_CHANNEL_MARKER, ignoreCase = true) }
            return publishedIsBeta != RUNNING_BUILD_IS_BETA
        }

    /** The latest release's version as a plain dotted number: from the APK file name when it carries
     *  one (usually more accurate than the tag, see [releaseVersionLabel]), from the release tag
     *  otherwise. Null when neither does, i.e. when there is no version here to compare. */
    private val latestDottedVersion: String?
        get() = latestApkName?.let(::dottedVersionOrNull) ?: latestTag?.let(::dottedVersionOrNull)

    companion object {
        /** Key of the built-in Omnify repo source (github.com/Victor-root/Omnify). Pinned to the top of
         *  the sources list and only toggleable (no edit/remove) since it's the app's own channel. */
        const val OMNIFY_REPO_KEY = "GITHUB/Victor-root/Omnify"

        /** Between [repoKey] and [variant] in [key]. Never part of a repository path, so a key can
         *  always be told apart from the repository's own. */
        const val VARIANT_SEPARATOR = "#"

        /** What marks a build, a tag or an APK file name as belonging to the beta channel. Gradle puts
         *  it there itself (the build type's versionNameSuffix, which the APK file name is derived
         *  from), so it is never typed by hand at release time. */
        private const val BETA_CHANNEL_MARKER = "beta"

        /**
         * Whether the running build is the beta channel, i.e. carries the ".beta" applicationId suffix
         * its build type appends. See [offersOtherReleaseChannel].
         *
         * A debug build walking through the channel switch (see the build file) counts as one too:
         * that walkthrough is of a beta about to become the stable build, and a debug build carries
         * ".debug" rather than ".beta", so without this it would be shown the opposite direction —
         * the one case the simulation is not there to look at.
         */
        val RUNNING_BUILD_IS_BETA: Boolean =
            BuildConfig.APPLICATION_ID.endsWith(".$BETA_CHANNEL_MARKER") ||
                BuildConfig.SIMULATE_CHANNEL_SWITCH
    }
}

/**
 * The sources the External tab lists, on the phone and on the television alike: those switched on,
 * minus the apps the user hid one by one ([hiddenKeys]). A disabled source stays out of the catalogue
 * and the updates exactly like a disabled repository, so it must stay out of this list too.
 */
fun List<ExternalApp>.shownOnExternalTab(hiddenKeys: Set<String>): List<ExternalApp> =
    filter { it.enabled && it.key !in hiddenKeys }

/**
 * [name] as an [ExternalApp.variant]: lower case, every run of anything but letters and digits turned
 * into a single hyphen ("Photos Desktop" and "photos_desktop" both become "photos-desktop").
 */
fun variantOf(name: String): String =
    name.lowercase().replace(NON_VARIANT_CHARS, "-").trim('-')

private val NON_VARIANT_CHARS = Regex("[^a-z0-9]+")

/** This app as a variant of its repository named after [name] ([variantOf]), numbered when a key in
 *  [taken] already has that name. */
fun ExternalApp.withVariantNamed(name: String, taken: Set<String>): ExternalApp {
    val base = variantOf(name).ifEmpty { "app" }
    val variant = generateSequence(1) { it + 1 }
        .map { if (it == 1) base else "$base-$it" }
        .first { "$repoKey${ExternalApp.VARIANT_SEPARATOR}$it" !in taken }
    return copy(variant = variant)
}

/** Whether two sources of one repository pick the same releases and APKs, and so are the same app. */
fun ExternalApp.followsSameAppAs(other: ExternalApp): Boolean =
    apkFilter == other.apkFilter &&
        versionIncludeFilter == other.versionIncludeFilter &&
        prereleases == other.prereleases

/**
 * A repo's bare slug turned into something worth reading, for when a real app name (read from the
 * manifest's own `<application android:label>`) genuinely cannot be found: a repo that carries no
 * Android source at all, such as brave/brave-browser, whose own README says it exists only for
 * issues, releases and the wiki, with the actual source kept in a different repository entirely.
 * Hyphens and underscores become spaces, and each resulting word is capitalised.
 *
 * A single already mixed-case word (NewPipe, K9Mail, microG) is left untouched, since that already
 * reads as a deliberately chosen style rather than a raw slug; only a plain lowercase one gets its
 * first letter capitalised.
 */
internal fun prettifyRepoName(repo: String): String = when {
    repo.any { it == '-' || it == '_' } -> repo.split('-', '_')
        .filter { it.isNotEmpty() }
        .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    repo.any { it.isUpperCase() } -> repo
    else -> repo.replaceFirstChar(Char::uppercase)
}

/**
 * Reads an [ExternalApp] as stored by any version, for the saved list and backups alike. One saved before
 * [ExternalApp.prereleases] existed carries the former "include pre-releases" switch instead: on, it
 * keeps following stable and pre-releases alike, as it did.
 */
object StoredExternalAppSerializer : JsonTransformingSerializer<ExternalApp>(ExternalApp.serializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement {
        val stored = element as? JsonObject ?: return element
        if ("prereleases" in stored) return element
        val included = stored["includePrereleases"]?.jsonPrimitive?.booleanOrNull ?: return element
        val mode = if (included) PrereleaseMode.BOTH else PrereleaseMode.HIDDEN
        return JsonObject(stored - "includePrereleases" + ("prereleases" to JsonPrimitive(mode.name)))
    }
}
