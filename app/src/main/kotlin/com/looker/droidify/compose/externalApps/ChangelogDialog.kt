package com.looker.droidify.compose.externalApps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.R
import com.looker.droidify.compose.components.AccentNavigationBarOverlay
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.DialogSystemBarIcons
import com.looker.droidify.compose.components.FullScreenDialogProperties
import com.looker.droidify.compose.components.LoadingSpinner
import com.looker.droidify.compose.components.OlderSections
import com.looker.droidify.compose.components.ScrollToTopFab
import com.looker.droidify.compose.components.TranslateAction
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvPageScroll
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.accentTopAppBarColors
import kotlinx.coroutines.delay

/**
 * The project's changelog, rendered in its own full-screen in-app page — exactly like the README, so
 * checking what's new in a release doesn't send the user out to the browser. Shows [page], with a
 * "Translate" action when [translationEnabled]. [fallbackUrl], when set, is offered in the browser if the
 * changelog can't be read here.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChangelogDialog(
    page: ChangelogPage,
    translationEnabled: Boolean,
    baseUrl: String,
    javaScriptEnabled: Boolean,
    // The project's own page, opened if the WebView's renderer process dies mid-render (see
    // ReadmeWebView's onRenderProcessGone) so there's still a way to read the changelog.
    webUrl: String,
    onDismiss: () -> Unit,
    fallbackUrl: String? = null,
) {
    val originalHtml by page.html.collectAsStateWithLifecycle()
    val unavailable by page.unavailable.collectAsStateWithLifecycle()
    val translation by page.translation.state.collectAsStateWithLifecycle()
    val olderSections by page.translation.olderSections.collectAsStateWithLifecycle()
    val html = (translation as? DescriptionTranslation.Translated)?.description ?: originalHtml
    Dialog(onDismissRequest = onDismiss, properties = FullScreenDialogProperties) {
        DialogSystemBarIcons()
        val isTelevision = LocalIsTelevision.current
        // Android TV: this dialog opens its own window with nothing else focused. The WebView content is
        // deliberately non-focusable (see ReadmeWebView), so without this the D-pad would have nowhere to
        // land at all once loaded — a remote press then times out input dispatch and kills the app. Lands
        // on the back button while loading, then on the content once it's up so "down"/"up" pages through
        // it (see tvPageScroll). No effect on touch.
        val backFocusRequester = remember { FocusRequester() }
        val contentFocusRequester = remember { FocusRequester() }
        val olderFocusRequester = remember { FocusRequester() }
        val scrollState = rememberScrollState()
        val uriHandler = LocalUriHandler.current
        // True once the WebView's own renderer process has died (see ReadmeWebView's onRendererGone) —
        // shows a link to read the changelog on its own host instead of a permanently blank dialog.
        var rendererGone by remember { mutableStateOf(false) }
        if (isTelevision) {
            LaunchedEffect(html) {
                val primary = if (html != null) contentFocusRequester else backFocusRequester
                repeat(20) {
                    if (runCatching { primary.requestFocus() }.isSuccess) return@LaunchedEffect
                    delay(50)
                }
            }
        }
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            colors = accentTopAppBarColors(),
                            expandedHeight = AccentBarHeight,
                            modifier = if (isTelevision) {
                                Modifier.tvDpadDownTo(contentFocusRequester, debugLabel = "changelog-topappbar")
                            } else {
                                Modifier
                            },
                            title = { Text(stringResource(R.string.changelog)) },
                            navigationIcon = {
                                BackButton(
                                    onDismiss,
                                    modifier = if (isTelevision) {
                                        Modifier.focusRequester(backFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                )
                            },
                            actions = {
                                originalHtml?.takeIf { translationEnabled }?.let { original ->
                                    TranslateAction(
                                        translation = translation,
                                        onTranslate = { page.translation.translate(original) },
                                        onShowOriginal = page.translation::showOriginal,
                                    )
                                }
                            },
                        )
                    },
                    floatingActionButton = { ScrollToTopFab(scrollState) },
                    bottomBar = {
                        if (olderSections != OlderSections.None) {
                            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FilledTonalButton(
                                        onClick = page.translation::translateOlder,
                                        modifier = Modifier
                                            .focusRequester(olderFocusRequester)
                                            .focusProperties { up = contentFocusRequester },
                                    ) {
                                        if (olderSections == OlderSections.Translating) {
                                            LoadingSpinner(modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(8.dp))
                                        }
                                        Text(stringResource(R.string.translate_older_versions))
                                    }
                                }
                            }
                        }
                    },
                ) { contentPadding ->
                    when {
                        html != null && !rendererGone -> {
                            val density = LocalDensity.current
                            var heightPx by remember { mutableStateOf(0) }
                            var viewportPx by remember { mutableStateOf(0) }
                            Box(
                                modifier = Modifier
                                    .padding(contentPadding.aroundScroll())
                                    .fillMaxWidth()
                                    .onSizeChanged { viewportPx = it.height }
                                    .then(
                                        if (isTelevision) {
                                            Modifier
                                                .focusRequester(contentFocusRequester)
                                                .tvPageScroll(
                                                    scrollState,
                                                    (viewportPx * 0.85f).toInt(),
                                                    debugLabel = "changelog-content",
                                                    downTarget = olderFocusRequester.takeIf {
                                                        olderSections != OlderSections.None
                                                    },
                                                    upTarget = backFocusRequester,
                                                )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    // overscrollEffect = null: this container hosts a hardware-accelerated
                                    // WebView, and Android 12+'s stretch overscroll deterministically
                                    // crashes RenderThread when it redraws that WebView at the scroll
                                    // boundary — see the same parameter in ExternalAppDetailScreen for the
                                    // full story.
                                    .verticalScroll(scrollState, overscrollEffect = null)
                                    .padding(bottom = contentPadding.calculateBottomPadding()),
                            ) {
                                ReadmeWebView(
                                    html = html,
                                    baseUrl = baseUrl,
                                    javaScriptEnabled = javaScriptEnabled,
                                    onContentHeight = { heightPx = it },
                                    scrollState = scrollState,
                                    onRendererGone = { rendererGone = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(
                                            if (heightPx > 0) {
                                                with(density) { heightPx.toDp() }
                                            } else {
                                                600.dp
                                            },
                                        ),
                                )
                            }
                        }

                        rendererGone -> Column(
                            modifier = Modifier
                                .padding(contentPadding)
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.readme_render_failed),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { runCatching { uriHandler.openUri(webUrl) } }) {
                                Text(stringResource(R.string.source_code))
                            }
                        }

                        unavailable -> Column(
                            modifier = Modifier
                                .padding(contentPadding)
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.external_no_changelog),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            fallbackUrl?.takeUnless { isTelevision }?.let { url ->
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                    Text(stringResource(R.string.open_in_browser))
                                }
                            }
                        }

                        else -> Box(
                            modifier = Modifier.padding(contentPadding).fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingSpinner(modifier = Modifier.size(36.dp))
                        }
                    }
                }
                AccentNavigationBarOverlay(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
