package com.looker.droidify.translation

import android.os.SystemClock
import com.looker.droidify.BuildConfig
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Translates [html] (a README, an app description) while preserving its structure: only the visible
 *  text between tags is translated (code blocks are left alone), so the rendered result keeps the
 *  original's images, headings, lists and links. Any segment that can't be mapped keeps its original
 *  text. [source] is the language when the caller already knows it, otherwise worked out here. An
 *  engine that keeps the tags in place itself gets the whole of it instead
 *  ([TranslationManager.translateWholeHtml]). */
suspend fun TranslationManager.translateHtml(
    html: String,
    target: String,
    source: String? = null,
): String = withContext(Dispatchers.Default) {
    translateWholeHtml(html, target, source)?.let { return@withContext it }
    translateHtmlByText(html, target, source)
}

/** [translateHtml] cut into the runs of text between the tags, for an engine that cannot keep them in
 *  place itself, or has failed to on a part of the page. */
internal suspend fun TranslationManager.translateHtmlByText(
    html: String,
    target: String,
    source: String? = null,
): String {
    val startedAt = if (BuildConfig.DIAGNOSTICS) SystemClock.elapsedRealtime() else 0L
    // Tokenize into tags (kept verbatim) and the text runs between them.
    val tokens = mutableListOf<String>()
    val isTag = mutableListOf<Boolean>()
    var last = 0
    for (match in TAG_REGEX.findAll(html)) {
        if (match.range.first > last) {
            tokens += html.substring(last, match.range.first)
            isTag += false
        }
        tokens += match.value
        isTag += true
        last = match.range.last + 1
    }
    if (last < html.length) {
        tokens += html.substring(last)
        isTag += false
    }

    // Choose the text runs to translate: outside code/pre/script/style and containing a letter.
    val indices = mutableListOf<Int>()
    var skipDepth = 0
    for (i in tokens.indices) {
        if (isTag[i]) {
            val name = tagName(tokens[i])
            if (name != null && name in SKIP_TEXT_TAGS) {
                when {
                    tokens[i].startsWith("</") -> if (skipDepth > 0) skipDepth--
                    !tokens[i].endsWith("/>") -> skipDepth++
                }
            }
        } else if (skipDepth == 0 && tokens[i].any(Char::isLetter)) {
            indices += i
        }
    }
    if (indices.isEmpty()) return html

    val segments = indices.map { tokens[it].trim() }
    // Worked out once for the whole text, not per piece sent. An on-device engine has to settle on
    // a source language before it can translate at all, and a single run ("OK", a version number, a
    // heading of two words) gets identified as almost anything, so detecting per piece both wastes
    // the work and makes the engine swap language model between pieces of the same page.
    val language = source ?: detectLanguage(segments.joinToString(" ").take(DETECT_SAMPLE_CHARS))
        ?.takeIf { it != "und" }

    val translated = translateSegments(segments, target, language)
    if (BuildConfig.DIAGNOSTICS) {
        DiagnosticLog.log(
            "Translation: ${segments.size} pieces, ${segments.sumOf { it.length }} characters, " +
                "done in ${SystemClock.elapsedRealtime() - startedAt} ms",
        )
    }

    // Splice the translations back in, keeping each run's surrounding whitespace.
    val builder = StringBuilder(html.length)
    val translatableSet = indices.toHashSet()
    var t = 0
    for (i in tokens.indices) {
        if (i in translatableSet) {
            val original = tokens[i]
            builder.append(original.takeWhile(Char::isWhitespace))
            builder.append(translated[t])
            builder.append(original.takeLastWhile(Char::isWhitespace))
            t++
        } else {
            builder.append(tokens[i])
        }
    }
    return builder.toString()
}

/**
 * Translates [segments] in newline-joined batches (each <= [MAX_TRANSLATE_CHUNK] chars), which the
 * engines return line-for-line. On the rare batch that doesn't map 1:1, its segments are translated
 * one by one, and any segment that still fails keeps its original text.
 *
 * Except with an engine that does not keep line breaks ([TranslationManager.keepsLineBreaks]), which
 * gets each segment on its own from the start: every batch came back as one line, so each was
 * translated twice over, as a batch thrown away and then piece by piece.
 */
private suspend fun TranslationManager.translateSegments(
    segments: List<String>,
    target: String,
    source: String?,
): List<String> {
    val batched = keepsLineBreaks()
    val out = arrayOfNulls<String>(segments.size)
    var i = 0
    while (i < segments.size) {
        val start = i
        val batch = StringBuilder()
        while (i < segments.size) {
            val seg = segments[i]
            if (batch.isNotEmpty() && batch.length + 1 + seg.length > MAX_TRANSLATE_CHUNK) break
            if (batch.isNotEmpty()) batch.append('\n')
            batch.append(seg)
            i++
            if (!batched || seg.length >= MAX_TRANSLATE_CHUNK) break
        }
        val count = i - start
        val batchStartedAt = if (BuildConfig.DIAGNOSTICS) SystemClock.elapsedRealtime() else 0L
        val translated = translate(batch.toString(), target, source)
        // A single segment is taken whole: its own line breaks, if it has any, are not a batch's.
        val parts = if (count == 1) listOf(translated) else translated.split('\n')
        if (BuildConfig.DIAGNOSTICS && count > 1) {
            DiagnosticLog.log(
                "Translation: batch of $count pieces (${batch.length} characters) in " +
                    "${SystemClock.elapsedRealtime() - batchStartedAt} ms, came back as ${parts.size} lines",
            )
        }
        if (parts.size == count) {
            for (j in 0 until count) out[start + j] = parts[j]
        } else {
            for (j in 0 until count) {
                out[start + j] = runCatching {
                    translate(segments[start + j], target, source)
                }.getOrDefault(segments[start + j])
            }
        }
    }
    return out.map { it ?: "" }
}

/**
 * [html] cut after its newest versions, as the part before the cut and the part from it on: as many
 * versions as fit in [maxChars] (the first one whatever its length), and no more than [maxSections],
 * whatever stands before the first of them (a title, a notice) coming along. A version is what a heading
 * with a version number in it starts, of the highest level that has at least [MIN_SECTIONS] of them: a
 * changelog's title is a heading of its own, higher than its versions. Null when no level does, or when
 * everything fits, so a page that is not cut into versions or is short is left whole.
 */
fun splitAfterSections(html: String, maxSections: Int, maxChars: Int): Pair<String, String>? {
    for (level in 1..MAX_SECTION_HEADING) {
        val headings = Regex("<h$level[\\s>].*?</h$level>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val versions = headings.findAll(html)
            .filter { VERSION_HEADING.containsMatchIn(it.value.replace(TAG_REGEX, "")) }
            .map { it.range.first }
            .toList()
        if (versions.size < MIN_SECTIONS) continue
        for (kept in 1..maxSections) {
            if (kept >= versions.size) return null
            if (versions[kept] - versions[0] >= maxChars || kept == maxSections) {
                return html.substring(0, versions[kept]) to html.substring(versions[kept])
            }
        }
    }
    return null
}

/**
 * [html] cut at the first heading (of any level) at least [maxChars] in, as the part before the cut and the
 * part from it on, so that a long page can be taken in steps of about that size. Null when no heading comes
 * after it, the page then being taken whole.
 */
fun splitAtHeadingAfter(html: String, maxChars: Int): Pair<String, String>? {
    val cut = Regex("<h[1-6][\\s>]", RegexOption.IGNORE_CASE).findAll(html).firstOrNull { it.range.first >= maxChars }
        ?.range?.first ?: return null
    return html.substring(0, cut) to html.substring(cut)
}

/** A version number in a heading: "1.2", "v3". */
private val VERSION_HEADING = Regex("\\d+\\.\\d+|\\bv\\d+", RegexOption.IGNORE_CASE)

private const val MIN_SECTIONS = 3

private const val MAX_SECTION_HEADING = 3

private const val MAX_TRANSLATE_CHUNK = 1500

/** How much of a text is enough to tell what language it is in. Language identification is a
 *  whole-text judgement, so more text past this adds nothing but the cost of scanning it. */
private const val DETECT_SAMPLE_CHARS = 2000

private val TAG_REGEX = Regex("<[^>]+>")

/** HTML tags whose inner text must not be translated, so code stays code. */
private val SKIP_TEXT_TAGS = setOf("code", "pre", "script", "style")

/** The lowercase element name of an HTML tag token (e.g. `<a href=…>` gives "a"), or null if unreadable. */
private fun tagName(tag: String): String? =
    Regex("^</?\\s*([A-Za-z0-9]+)").find(tag)?.groupValues?.get(1)?.lowercase()
