package com.looker.droidify.compose.repoList

import android.util.LruCache
import androidx.compose.ui.text.AnnotatedString
import com.looker.droidify.data.model.Html
import com.looker.droidify.utility.text.toAnnotatedString

/**
 * The repositories' descriptions as their rows show them. Read from HTML and searched for links once each, by
 * [RepoListViewModel] ahead of the rows: done as a row came on screen, and again each time it came back, it
 * was a good part of what the row took to build.
 */
internal object RepoDescriptions {
    private val read = LruCache<String, AnnotatedString>(MAX_KEPT)

    fun of(description: Html): AnnotatedString =
        read[description.raw] ?: description.toAnnotatedString().also { read.put(description.raw, it) }

    private const val MAX_KEPT = 200
}
