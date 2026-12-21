package com.looker.droidify.utility.common

import android.content.Intent
import android.net.Uri
import com.looker.droidify.data.backup.BackupCategory
import com.looker.droidify.external.SourceDraft
import com.looker.droidify.external.parseAccountSource
import com.looker.droidify.external.parseExternalSource
import com.looker.droidify.external.parseObtainiumLink
import com.looker.droidify.transfer.WANTED_PARAM
import com.looker.droidify.transfer.normalisePairingCode
import com.looker.droidify.transfer.wantedCategories
import com.looker.droidify.utility.common.extension.get

const val LEGACY_HOST = "droidify.eu.org"

const val PERSONAL_HOST = "droidify.app"

/** Obtainium's web page for its share links, which hands them on to an app that takes them. */
private const val OBTAINIUM_HOST = "apps.obtainium.imranr.dev"

/** Where Omnify's site is served from, whose add and repo pages hand a project or a repository to the app. */
private const val SITE_HOST = "victor-root.github.io"
private const val SITE_PATH = "/Omnify/"

/** Omnify's site page that hands a repository to the app, or says where to get it (website/repo.html). */
private const val REPO_PAGE = "https://$SITE_HOST${SITE_PATH}repo.html"

/** A link that adds the repository at [repoAddress] to Omnify, its [fingerprint] included when known. */
fun repoShareUrl(repoAddress: String, fingerprint: String?): String = buildString {
    append(REPO_PAGE).append("#fdroidrepos://").append(repoAddress.substringAfter("://").trimEnd('/'))
    if (!fingerprint.isNullOrEmpty()) append("?fingerprint=").append(fingerprint)
}

private val httpScheme = arrayOf("http", "https")
private val fdroidRepoScheme = arrayOf("fdroidrepo", "fdroidrepos")

private val supportedExternalHosts = arrayOf(
    "f-droid.org",
    "www.f-droid.org",
    "staging.f-droid.org",
    "apt.izzysoft.de",
)

fun Intent.deeplinkType(): DeeplinkType? {
    val data = data ?: return null

    return when (data.scheme) {
        "package",
        "fdroid.app",
        -> {
            val packageName = data.schemeSpecificPart?.nullIfEmpty()
                ?: invalidDeeplink("Invalid packageName: $data")
            DeeplinkType.AppDetail(packageName)
        }

        in fdroidRepoScheme -> {
            val repoAddress = when (data.scheme) {
                "fdroidrepos" -> {
                    dataString!!.replaceFirst("fdroidrepos", "https")
                }
                "fdroidrepo" -> {
                    dataString!!.replaceFirst("fdroidrepo", "https")
                }
                else -> {
                    invalidDeeplink("No repo address: $data")
                }
            }

            DeeplinkType.AddRepository(repoAddress)
        }

        "market" if data.host == "details" -> {
            val packageName = data["id"]?.nullIfEmpty()
                ?: invalidDeeplink("Invalid packageName: $data")
            DeeplinkType.AppDetail(packageName)
        }

        "market" if data.host == "search" -> {
            val packageName = data["q"]?.nullIfEmpty()
                ?: invalidDeeplink("Invalid query: $data")
            DeeplinkType.AppSearch(packageName)
        }

        // omnify://add?url=<repo url>, behind the "Get it on Omnify" badge a project puts in its
        // README (see the site's add page, which is what the badge actually links to). The url is
        // handed on as text rather than parsed here: deciding whether it names a single repo or a
        // whole account, and which provider serves it, is parseExternalSource/parseAccountSource's
        // job, and the share-sheet route already calls exactly those. So a badge and a shared link
        // reach the same dialog by the same rules, and a shape one accepts can never be one the
        // other turns away.
        "omnify" if data.host == "add" -> {
            val sourceUrl = data["url"]?.nullIfEmpty()
                ?: invalidDeeplink("No source url: $data")
            DeeplinkType.AddExternalSource(SourceDraft(url = sourceUrl))
        }

        // The QR code a device shows while it waits to receive another's data.
        "omnify" if data.host == "transfer" -> {
            val code = normalisePairingCode(data["code"].orEmpty())
                ?: invalidDeeplink("Not a transfer code: $data")
            DeeplinkType.SendData(code, wantedCategories(data[WANTED_PARAM]))
        }

        "omnify" if data.host == "pair" -> {
            val code = normalisePairingCode(data["code"].orEmpty())
                ?: invalidDeeplink("Not a pairing code: $data")
            DeeplinkType.PairDevice(code)
        }

        // An app shared from Obtainium, with the settings it is followed with there.
        "obtainium" -> DeeplinkType.AddExternalSource(
            parseObtainiumLink(dataString!!) ?: invalidDeeplink("Not an app Omnify can follow: $data"),
        )

        in httpScheme -> {
            when (data.host) {
                PERSONAL_HOST,
                LEGACY_HOST,
                -> {
                    val repoAddress = data["repo_address"]
                    if (data.path == "/app/") {
                        val packageName = data["id"]?.nullIfEmpty()
                            ?: invalidDeeplink("Invalid packageName: $data")
                        DeeplinkType.AppDetail(packageName, repoAddress)
                    } else {
                        invalidDeeplink("Unknown intent path: ${data.path}, Data: $data")
                    }
                }

                OBTAINIUM_HOST -> DeeplinkType.AddExternalSource(
                    parseObtainiumLink(dataString!!) ?: invalidDeeplink("Not an app Omnify can follow: $data"),
                )

                in supportedExternalHosts -> {
                    val packageName = data.lastPathSegment?.nullIfEmpty()
                        ?: invalidDeeplink("Invalid packageName: $data")
                    DeeplinkType.AppDetail(packageName)
                }

                else -> null
            }
        }
        else -> null
    }
}

/**
 * The source from a shared-text intent (ACTION_SEND, e.g. a browser's "Share link" on a repo page).
 * Browsers usually put just the URL in EXTRA_TEXT, but some prepend a title, so the first link token
 * is taken; failing that, the trimmed text as-is (so a bare "owner/repo" still comes through). An
 * Obtainium link comes with the app's settings ([parseObtainiumLink]). Null when there's no shared text.
 */
fun Intent.sharedSource(): SourceDraft? {
    val text = getStringExtra(Intent.EXTRA_TEXT)?.trim()?.nullIfEmpty() ?: return null
    val token = text.split(Regex("\\s+"))
        .firstOrNull { link -> SHARED_LINK_PREFIXES.any { link.startsWith(it) } }
        ?: text
    // Read whole: an Obtainium link carries the app's settings in its query.
    parseObtainiumLink(token)?.let { return it }
    // Drop any query/fragment (e.g. "?tab=readme", "#install") — never part of an owner/repo path.
    return token.substringBefore('?').substringBefore('#').nullIfEmpty()?.let { SourceDraft(url = it) }
}

private val SHARED_LINK_PREFIXES = arrayOf("http://", "https://", "obtainium://")

/**
 * What a scanned QR code asks of Omnify, as the intent an app would have sent for it: a link Omnify opens
 * ([deeplinkType]) or a project shared to it ([sharedSource]). So a code takes the very route a badge or a
 * shared link does, the confirmation before adding included. Null when it holds nothing Omnify can add or
 * open: a code that isn't a link, or a page that names no project.
 */
fun scannedCodeIntent(text: String): Intent? {
    val code = text.trim().nullIfEmpty() ?: return null
    val uri = Uri.parse(code)
    val web = uri.scheme?.lowercase() in httpScheme
    if (web) {
        sitePageIntent(uri)?.let { return it }
        // A repository's own address, as F-Droid's QR codes give it: with its fingerprint or a login (no
        // forge's project page carries either), or ending in the /repo or /fdroid/repo every F-Droid
        // repository is served from (a project named "repo" on a forge sits one level deeper, under
        // its owner).
        val path = uri.path.orEmpty().trim('/')
        if (uri.getQueryParameter("fingerprint") != null || uri.userInfo != null ||
            path == "repo" || path.endsWith("fdroid/repo")
        ) {
            return viewIntent("fdroidrepos:" + code.substringAfter(':'))
        }
    }
    val link = viewIntent(code)
    if (runCatching { link.deeplinkType() }.getOrNull() != null) return link
    if (!web) return null
    val shared = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, code)
    val address = shared.sharedSource()?.url ?: return null
    return shared.takeIf { parseExternalSource(address) != null || parseAccountSource(address) != null }
}

/** The project or repository one of Omnify's site pages hands to the app, as the link that page opens:
 *  the add page's `?url=`, or the repository link the repo page carries after its `#`. */
private fun sitePageIntent(uri: Uri): Intent? {
    if (uri.host?.lowercase() != SITE_HOST) return null
    return when (uri.path.orEmpty().removePrefix(SITE_PATH).removeSuffix(".html")) {
        "add" -> uri.getQueryParameter("url")?.trim()?.nullIfEmpty()
            ?.let { viewIntent("omnify://add?url=" + Uri.encode(it)) }
        "repo" -> uri.fragment?.trim()?.takeIf { link -> fdroidRepoScheme.any { link.startsWith("$it://", ignoreCase = true) } }
            ?.let(::viewIntent)
        else -> null
    }
}

private fun viewIntent(link: String) = Intent(Intent.ACTION_VIEW, Uri.parse(link))

class InvalidDeeplink(override val message: String?) : IllegalStateException(message)

@Suppress("NOTHING_TO_INLINE")
private inline fun invalidDeeplink(message: String): Nothing = throw InvalidDeeplink(message)

sealed interface DeeplinkType {

    class AddRepository(val address: String) : DeeplinkType

    class AppDetail(val packageName: String, val repoAddress: String? = null) : DeeplinkType

    class AppSearch(val query: String) : DeeplinkType

    /** A GitHub/GitLab/Codeberg/self-hosted project to follow as an external source, from an
     *  `omnify://add` link (its address alone) or an Obtainium one (with its settings too). Whether it
     *  names a single repo or a whole account is decided where it's acted on, by the same functions the
     *  share sheet's own route uses. */
    class AddExternalSource(val draft: SourceDraft) : DeeplinkType

    /** The code another Omnify shows to receive its data (see [com.looker.droidify.transfer.pairingCodeLink]),
     *  read from its QR code: the send dialog opens with it already typed. */
    class SendData(val code: String, val wanted: Set<BackupCategory>) : DeeplinkType

    /** The code another device shows to be paired with this one, read from its QR code: the pairing
     *  starts with it, without it being typed. */
    class PairDevice(val code: String) : DeeplinkType
}
