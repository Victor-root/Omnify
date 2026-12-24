package com.looker.droidify.compose.externalApps

import android.annotation.SuppressLint
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.MutableContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.view.MotionEvent
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi

/**
 * The WebView of the last [ReadmeWebView] to leave the screen, emptied and kept for the next one. Building
 * one, then drawing it for the first time, stops the page for a tenth to a quarter of a second on a
 * mid-range phone, on every page that shows a README. Let go of as soon as the app leaves the screen or
 * the system asks for memory: with its renderer it holds tens of megabytes. Main thread only.
 */
internal object ReadmeWebViewKeeper : ComponentCallbacks2 {
    // Holds no activity: a kept WebView is given the application as its context until it is taken again.
    @SuppressLint("StaticFieldLeak")
    private var kept: NonScrollingWebView? = null
    private var listening = false

    /** The kept WebView, or a new one, for a page of [context]. */
    fun take(context: Context): NonScrollingWebView {
        val web = kept ?: return NonScrollingWebView(MutableContextWrapper(context))
        kept = null
        web.wrapper.baseContext = context
        return web
    }

    /** Takes [web] back, already out of its parent. */
    fun giveBack(web: NonScrollingWebView) {
        web.stopLoading()
        web.reset()
        web.webViewClient = IdleClient
        // Ends the page, with whatever script it ran.
        web.loadUrl("about:blank")
        val application = web.context.applicationContext
        web.wrapper.baseContext = application
        letGo()
        kept = web
        if (!listening) {
            application.registerComponentCallbacks(this)
            listening = true
        }
    }

    private fun letGo() {
        kept?.destroy()
        kept = null
    }

    override fun onTrimMemory(level: Int) = letGo()

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() = letGo()

    override fun onConfigurationChanged(newConfig: Configuration) = Unit

    /** A kept WebView's renderer may be reclaimed at any time: unanswered, it takes the app down with it. */
    private object IdleClient : WebViewClient() {
        @RequiresApi(Build.VERSION_CODES.O)
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            letGo()
            return true
        }
    }
}

private val NonScrollingWebView.wrapper get() = context as MutableContextWrapper

/**
 * A WebView sized exactly to its content (see [ReadmeWebView]'s doc): it never needs to scroll
 * itself, so a mouse wheel over it should scroll the surrounding page, not the WebView. Chromium
 * handles that fling internally regardless of touch nested-scroll settings, so on a device with a
 * mouse it grabbed the wheel and scrolled its own (non-existent) overflow, visually detaching from
 * the rest of the page. Intercepting the raw scroll axis and forwarding it to [onWheelScroll]
 * keeps the whole screen scrolling as one, matching touch behaviour.
 */
@SuppressLint("ViewConstructor")
internal class NonScrollingWebView(context: MutableContextWrapper) : WebView(context) {
    var onWheelScroll: ((Float) -> Unit)? = null

    /** Told when the page has scrolled inside the WebView, which is only so while it is shorter than its content. */
    var onInternalScroll: (() -> Unit)? = null

    /** Which page is being measured, so that the checks of one page stop once another comes in. */
    var pageGeneration = 0

    /** The document it shows, null until it is given one. */
    var shownDocument: String? = null

    /** Lets go of everything the page showing it gave it. */
    fun reset() {
        onWheelScroll = null
        onInternalScroll = null
        shownDocument = null
        pageGeneration++
        scrollTo(0, 0)
    }

    override fun onScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
        super.onScrollChanged(left, top, oldLeft, oldTop)
        if (top != 0) onInternalScroll?.invoke()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL) {
            val vscroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            if (vscroll != 0f) {
                onWheelScroll?.invoke(-vscroll * WheelScrollFactorPx)
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }
}

/** Roughly one text line per wheel notch: mirrors the platform's own View.scrollBy sizing. */
private const val WheelScrollFactorPx = 60f
