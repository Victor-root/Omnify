package com.looker.droidify.compose.components

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.core.text.HtmlCompat
import com.looker.droidify.R
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.translation.TranslationManager
import com.looker.droidify.translation.splitAfterSections
import com.looker.droidify.translation.splitAtHeadingAfter
import com.looker.droidify.translation.translateHtml
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The "Translate" toggle of a whole HTML page (a README, a changelog): the translated page is carried in
 * [DescriptionTranslation.Translated.description]. [label] names the page in the log when it fails.
 *
 * With [newestFirst], a page cut into sections (a changelog's versions, newest first) has only its newest
 * versions translated, so it is readable at once however long its history: the rest stays in its
 * language until [translateOlder] is asked for ([olderSections] says whether it can be).
 */
class PageTranslation(
    private val scope: CoroutineScope,
    private val translationManager: TranslationManager,
    private val settingsRepository: SettingsRepository,
    private val context: Context,
    private val label: String,
    private val newestFirst: Boolean = false,
) {
    private val _state = MutableStateFlow<DescriptionTranslation>(DescriptionTranslation.Original)
    val state: StateFlow<DescriptionTranslation> = _state.asStateFlow()

    private val _olderSections = MutableStateFlow(OlderSections.None)
    val olderSections: StateFlow<OlderSections> = _olderSections.asStateFlow()

    /** The translated first part of a page cut by [newestFirst], and the rest as it was. */
    private var translatedHead: String? = null
    private var olderHtml: String? = null
    private var sourceLanguage: String? = null

    private var job: Job? = null

    /** Translates [html] into the device language. Never throws: a failure is reported and leaves the
     *  toggle in the "failed" state (tapping again retries). */
    fun translate(html: String) {
        if (html.isBlank()) return
        job?.cancel()
        job = scope.launch { translateNow(html, source = null, notifyError = true) }
    }

    /** When the auto-translate setting is on, translates [html], but only if it is in another language
     *  than the device's (detected on-device), so a page already in the user's language is left alone. */
    fun autoTranslate(html: String) {
        if (html.isBlank() || _state.value != DescriptionTranslation.Original) return
        job?.cancel()
        job = scope.launch {
            val settings = settingsRepository.getInitial()
            if (settings.translationEngine == TranslationEngine.NONE || !settings.autoTranslate) return@launch
            val detected = runCatching {
                translationManager.detectLanguage(htmlPlainText(html))
            }.getOrNull()
            if (detected != null && detected != "und" && detected != Locale.getDefault().language) {
                translateNow(html, source = detected, notifyError = false)
            }
        }
    }

    /**
     * Translates the next versions [newestFirst] left in their language, the page staying as it is until
     * they are done. A step at a time, however long what is left: translating a changelog of hundreds of
     * versions in one go took minutes, and the engine did not always survive it.
     */
    fun translateOlder() {
        val head = translatedHead ?: return
        val older = olderHtml ?: return
        if (_olderSections.value != OlderSections.Untranslated) return
        _olderSections.value = OlderSections.Translating
        job?.cancel()
        job = scope.launch {
            val split = splitAtHeadingAfter(older, OLDER_CHARS)
            val step = split?.first ?: older
            runCatching { translationManager.translateHtml(step, Locale.getDefault().language, sourceLanguage) }.fold(
                onSuccess = {
                    val rest = split?.second
                    translatedHead = head + it
                    olderHtml = rest
                    _state.value = DescriptionTranslation.Translated(summary = "", description = head + it + rest.orEmpty())
                    if (rest == null) clearOlder() else _olderSections.value = OlderSections.Untranslated
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "$label translation of the older sections failed", error)
                    Toast.makeText(context, R.string.translation_failed, Toast.LENGTH_SHORT).show()
                    _olderSections.value = OlderSections.Untranslated
                },
            )
        }
    }

    /** Back to the original, dropping a translation still on its way. */
    fun showOriginal() {
        job?.cancel()
        clearOlder()
        _state.value = DescriptionTranslation.Original
    }

    private fun clearOlder() {
        translatedHead = null
        olderHtml = null
        _olderSections.value = OlderSections.None
    }

    private suspend fun translateNow(html: String, source: String?, notifyError: Boolean) {
        _state.value = DescriptionTranslation.Loading
        val target = Locale.getDefault().language
        val split = if (newestFirst) splitAfterSections(html, NEWEST_SECTIONS, NEWEST_CHARS) else null
        _state.value = runCatching { translationManager.translateHtml(split?.first ?: html, target, source) }.fold(
            onSuccess = { translated ->
                if (split == null) {
                    DescriptionTranslation.Translated(summary = "", description = translated)
                } else {
                    translatedHead = translated
                    olderHtml = split.second
                    sourceLanguage = source
                    _olderSections.value = OlderSections.Untranslated
                    DescriptionTranslation.Translated(summary = "", description = translated + split.second)
                }
            },
            onFailure = { error ->
                if (error is CancellationException) throw error
                // The message the user gets can only ever say "it didn't work", so the reason has to go
                // somewhere: without this a failing engine, a missing model or a language it doesn't
                // support all look identical from outside.
                Log.w(TAG, "$label translation failed ($source -> $target)", error)
                if (notifyError) Toast.makeText(context, R.string.translation_failed, Toast.LENGTH_SHORT).show()
                DescriptionTranslation.Failed
            },
        )
    }
}

/** Whether a page translated [PageTranslation.newestFirst] still has its older sections in their language. */
enum class OlderSections { None, Untranslated, Translating }

/** [html] as plain text, for translating or detecting its language. */
fun htmlPlainText(html: String): String =
    HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()

/** How much of a changelog's newest versions is translated before the rest is asked for: up to this many
 *  versions, fewer when they already make this many characters of HTML. */
private const val NEWEST_SECTIONS = 5
private const val NEWEST_CHARS = 6000

/** How much each press of "translate older versions" takes on, in characters of HTML, up to the next heading. */
private const val OLDER_CHARS = 60_000

private const val TAG = "PageTranslation"
