package com.looker.droidify.external

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.graphics.PathParser
import androidx.core.graphics.drawable.toBitmap
import com.looker.droidify.BuildConfig
import com.looker.droidify.utility.common.SdkCheck
import kotlinx.coroutines.CancellationException

/**
 * Builds the icon Android will actually draw for a source, from the adaptive icon in its repository,
 * so a source's page shows the same thing before installing as after.
 *
 * The problem this solves: since Android 8 an app's real icon is an `<adaptive-icon>`, two layers the
 * system composes and masks itself. The flat `ic_launcher.png` a repository also ships in its mipmap folders is
 * only the fallback for Android 7 and below, it is never what a modern device draws, and because
 * nothing renders it any more it is routinely left behind at an older version of the artwork.
 * Confirmed on Victor-root/OpenMessages, whose legacy raster is a smaller, thinner, three-line bubble
 * while its adaptive icon draws a bold two-line one: picking the raster did not give a *rougher* copy
 * of the icon, it gave a different picture altogether.
 *
 * Only attempted on Android 8+, where [AdaptiveIconDrawable] both exists and is what the device would
 * really use. Below that the legacy raster is the correct answer, and is left to the existing path.
 */
internal class AdaptiveIconComposer(
    private val readFile: suspend (path: String) -> String?,
    private val readBytes: suspend (path: String) -> ByteArray?,
) {

    /**
     * Composes [treePaths]' adaptive launcher icon at [sizePx] square, the one named [declaredIcon] (the
     * manifest's `android:icon`) when there is one. [AdaptiveIconResult.Unavailable]
     * when the repository has none this can draw, or when the result would be pointless (an empty or
     * fully transparent image); [AdaptiveIconResult.ReadFailed] when one of its files couldn't be
     * downloaded, so the caller asks again later instead of settling on the fallback for good.
     */
    suspend fun compose(
        treePaths: List<String>,
        declaredIcon: String?,
        sizePx: Int = ICON_SIZE_PX,
    ): AdaptiveIconResult {
        if (!SdkCheck.isOreo) return AdaptiveIconResult.Unavailable
        return try {
            composeInternal(treePaths, declaredIcon, sizePx)?.let(AdaptiveIconResult::Composed)
                ?: AdaptiveIconResult.Unavailable
        } catch (e: UnreadableIconFile) {
            if (BuildConfig.TRACES) Log.d(TAG, "could not download ${e.path}, the icon will be composed again later")
            AdaptiveIconResult.ReadFailed
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Adaptive icon composition failed", t)
            AdaptiveIconResult.Unavailable
        }
    }

    /**
     * Downloads [path] with [read]. Every path asked for here comes from the repository's own file
     * listing, so no answer means the download failed rather than that the file doesn't exist: thrown
     * as [UnreadableIconFile] so the whole composition is retried, instead of quietly drawing the icon
     * without the layer or colour that was missing (Magisk's teal background, say).
     */
    private suspend fun <T : Any> download(path: String, read: suspend (String) -> T?): T {
        val result = try {
            read(path)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return result ?: throw UnreadableIconFile(path)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun composeInternal(treePaths: List<String>, declaredIcon: String?, sizePx: Int): Bitmap? {
        val definitionPath = findAdaptiveIconPath(treePaths, declaredIcon) ?: return null
        val definition = download(definitionPath, readFile).withoutXmlComments()
        val layers = parseAdaptiveIcon(definition) ?: return null
        if (BuildConfig.TRACES) {
            Log.d(TAG, "adaptive icon at $definitionPath -> bg=${layers.background} fg=${layers.foreground}")
        }
        // A foreground is what carries the artwork; without one there is nothing worth showing that the
        // plain raster wouldn't do just as well.
        val foregroundRef = layers.foreground ?: return null
        val foreground = resolveLayer(foregroundRef, treePaths, sizePx) ?: return null
        val background = layers.background?.let { resolveLayer(it, treePaths, sizePx) }
            ?: ColorDrawable(Color.TRANSPARENT)
        val composed = AdaptiveIconDrawable(background, foreground)
            .toBitmap(width = sizePx, height = sizePx, config = Bitmap.Config.ARGB_8888)
        if (composed.isFullyTransparent()) {
            if (BuildConfig.TRACES) Log.d(TAG, "composed icon came out empty, keeping the raster instead")
            return null
        }
        return composed
    }

    /**
     * Resolves one `@mipmap/…`, `@drawable/…` or `@color/…` layer reference to something drawable:
     * a raster file, a vector rendered here, or a flat colour. Null when the reference names nothing
     * this can read.
     */
    private suspend fun resolveLayer(
        reference: String,
        treePaths: List<String>,
        sizePx: Int,
    ): Drawable? {
        val name = reference.substringAfterLast('/')
        if (reference.startsWith("@color/") || reference.startsWith("@android:color/")) {
            return resolveColour(name, treePaths)?.let(::ColorDrawable)
        }
        // A raster wins when the repo ships one: it is the artwork itself rather than a re-drawing of it.
        rasterPathFor(name, treePaths)?.let { path ->
            val bytes = download(path, readBytes)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return BitmapDrawable(null, it) }
        }
        vectorPathFor(name, treePaths)?.let { path ->
            val xml = download(path, readFile).withoutXmlComments()
            solidShapeColour(xml, treePaths)?.let { return ColorDrawable(it) }
            renderVector(xml, sizePx)?.let { return BitmapDrawable(null, it) }
        }
        if (BuildConfig.TRACES) Log.d(TAG, "could not resolve icon layer $reference")
        return null
    }

    /**
     * A `<color name="…">#RRGGBB</color>` from a file in `res/values`, for a colour-only layer.
     *
     * `colors.xml` first, everything else after in whatever order the tree listing gave it: a
     * monorepo with several modules (each contributing its own `res/values/` folder of unrelated
     * files: attrs, dimens, styles, themes…) can easily push the one file that actually declares the
     * background colour past [MAX_COLOUR_FILES] before this ever reaches it. Confirmed on
     * topjohnwu/Magisk: `app/core/src/main/res/values/colors.xml` (the only file in the whole repo
     * with `ic_launcher_background`) sorted 14th among the repo's `res/values` XML files, behind 12
     * unrelated ones from two other modules (`app/apk-legacy`, `app/apk`) alone, so the cap cut it off
     * and the composed icon's background silently fell back to transparent instead of Magisk's actual
     * teal.
     *
     * A colour may name another instead of giving a value (`<color name="color_primary_light">@color/google_blue_600</color>`,
     * VFiles' launcher background), possibly in another file: it is followed, up to [MAX_COLOUR_ALIASES]
     * links. Left unfollowed, VFiles' blue background came out as nothing and its icon was drawn on black.
     */
    private suspend fun resolveColour(name: String, treePaths: List<String>, depth: Int = 0): Int? {
        if (depth > MAX_COLOUR_ALIASES) return null
        val colourFiles = treePaths
            .filter { it.contains("/res/values/") && it.endsWith(".xml") }
            .sortedBy { if (it.substringAfterLast('/').equals("colors.xml", ignoreCase = true)) 0 else 1 }
            .take(MAX_COLOUR_FILES)
        val pattern = Regex("""<color\s+name="${Regex.escape(name)}"\s*>\s*([^<\s]+)\s*</color>""")
        for (path in colourFiles) {
            val text = download(path, readFile)
            val value = pattern.find(text)?.groupValues?.get(1) ?: continue
            val colour = if (value.startsWith("@color/")) {
                resolveColour(value.removePrefix("@color/"), treePaths, depth + 1)
            } else {
                parseColourLiteral(value)
            }
            if (colour != null) return colour
        }
        return null
    }

    /**
     * A `<shape>` layer that is only a rectangle filled by `<solid>`, a flat colour as far as an icon is
     * concerned. Seen on Victor-root/AukDialer, whose launcher backgrounds are each one such shape: left
     * unread, its white handset was drawn on nothing. Null for any other shape, a gradient or a stroke
     * included, which this would draw wrong.
     */
    private suspend fun solidShapeColour(xml: String, treePaths: List<String>): Int? {
        if ("<shape" !in xml || "<gradient" in xml || "<stroke" in xml) return null
        val kind = xml.attr("android:shape")
        if (kind != null && kind != "rectangle") return null
        val colour = SOLID_COLOUR_REGEX.find(xml)?.groupValues?.get(1) ?: return null
        return if (colour.startsWith("@color/")) {
            resolveColour(colour.removePrefix("@color/"), treePaths)
        } else {
            parseColourLiteral(colour)
        }
    }

    private fun rasterPathFor(name: String, treePaths: List<String>): String? = treePaths
        .filter { path ->
            val file = path.substringAfterLast('/')
            val stem = file.substringBeforeLast('.')
            val ext = file.substringAfterLast('.', "").lowercase()
            stem == name && (ext == "png" || ext == "webp")
        }
        .maxByOrNull { densityOf(it) }

    private fun vectorPathFor(name: String, treePaths: List<String>): String? = treePaths
        .firstOrNull { it.substringAfterLast('/') == "$name.xml" && "/res/drawable" in it }

    private fun densityOf(path: String): Int {
        val dir = path.substringBeforeLast('/', "").substringAfterLast('/').lowercase()
        return when {
            dir.contains("xxxhdpi") -> 6
            dir.contains("xxhdpi") -> 5
            dir.contains("xhdpi") -> 4
            dir.contains("hdpi") -> 3
            dir.contains("mdpi") -> 2
            else -> 0
        }
    }
}

/** What composing a source's adaptive icon came to. */
internal sealed interface AdaptiveIconResult {
    /** The icon, as Android will draw it once the app is installed. */
    class Composed(val bitmap: Bitmap) : AdaptiveIconResult

    /** A final answer: the repository has no adaptive icon this can draw. */
    data object Unavailable : AdaptiveIconResult

    /** One of the icon's files couldn't be downloaded: worth trying again later. */
    data object ReadFailed : AdaptiveIconResult
}

private class UnreadableIconFile(val path: String) : Exception("Could not download $path")

private const val TAG = "AdaptiveIconComposer"

/** Square size the composed icon is rendered at: comfortably above the largest place it is drawn (the
 *  detail hero card) on a high-density screen, so it is never upscaled. */
internal const val ICON_SIZE_PX = 384

/** Guards the colour lookup against walking a huge tree; a repo's own colours are in the first few. */
private const val MAX_COLOUR_FILES = 12

/** How many `@color/` links a colour may go through before it is given up on, so a loop ends. */
private const val MAX_COLOUR_ALIASES = 4

/** The two drawable references an `<adaptive-icon>` is made of, as raw `@pkg/name` strings. */
private data class AdaptiveIconLayers(val background: String?, val foreground: String?)

/**
 * The repository's adaptive launcher icon definition, preferring the density-independent `anydpi`
 * folder Android itself resolves first, and `ic_launcher` over the colour aliases some apps ship
 * alongside it (an alias is one of several optional themes, not the app's own icon).
 *
 * Checked under both `mipmap-*` and `drawable-*`: an adaptive icon resolves identically under
 * either resource type (the manifest's `android:icon` names one or the other, Android doesn't care
 * which), and `mipmap` is only the Android Studio template's default, not a requirement. Confirmed on
 * topjohnwu/Magisk, whose launcher icon (`android:icon="@drawable/ic_launcher"`) lives entirely under
 * `res/drawable`/`res/drawable-v26`, no `mipmap` folder anywhere in the repo: a `mipmap`-only search
 * found neither the adaptive icon here nor a legacy raster (rankIconPaths in ExternalApi.kt already
 * checks both resource types) and fell all the way back to the source account's avatar.
 *
 * The one the manifest names ([declaredIcon]) comes first, whatever it's called (SelfPrivacy's is
 * `launcher_icon`).
 */
private fun findAdaptiveIconPath(treePaths: List<String>, declaredIcon: String?): String? {
    val declaredFile = declaredIcon?.let { "$it.xml" }
    val candidates = treePaths.filter { path ->
        val file = path.substringAfterLast('/')
        val dir = path.substringBeforeLast('/', "").substringAfterLast('/').lowercase()
        val launcherNamed = file == declaredFile || file.startsWith("ic_launcher") ||
            file.startsWith("ic_app") || file == "launcher.xml"
        file.endsWith(".xml") && (dir.startsWith("mipmap") || dir.startsWith("drawable")) && launcherNamed
    }
    if (candidates.isEmpty()) return null
    return candidates.minWithOrNull(
        compareBy<String> { if (it.substringAfterLast('/') == declaredFile) 0 else 1 }
            .thenBy { if (it.substringAfterLast('/') == "ic_launcher.xml") 0 else 1 }
            .thenBy { if ("anydpi" in it.lowercase()) 0 else 1 }
            .thenBy { it.length },
    )
}

/** Reads an `<adaptive-icon>`'s background/foreground references straight out of its XML text. */
private fun parseAdaptiveIcon(xml: String): AdaptiveIconLayers? {
    if ("<adaptive-icon" !in xml) return null
    fun layer(tag: String): String? =
        Regex("""<$tag[^>]*android:drawable\s*=\s*"([^"]+)"""").find(xml)?.groupValues?.get(1)
    val background = layer("background")
    val foreground = layer("foreground")
    if (background == null && foreground == null) return null
    return AdaptiveIconLayers(background = background, foreground = foreground)
}

private fun Bitmap.isFullyTransparent(): Boolean {
    // Sampled rather than exhaustive: a genuinely empty layer is empty everywhere, and reading every
    // pixel of a 384px bitmap for a check that nearly always passes isn't worth it.
    val step = (width / 24).coerceAtLeast(1)
    var x = 0
    while (x < width) {
        var y = 0
        while (y < height) {
            if (Color.alpha(getPixel(x, y)) != 0) return false
            y += step
        }
        x += step
    }
    return true
}

/**
 * Renders a `<vector>` drawable's XML to a bitmap.
 *
 * Android can only inflate a VectorDrawable from a compiled resource, never from XML text fetched at
 * runtime, so the small subset an adaptive-icon layer actually uses is drawn here instead: the
 * viewport, nested `<group>` transforms, and each `<path>`'s fill. Strokes and gradient fills are not
 * drawn; a layer relying on only those comes out blank, which is returned as null rather than as an
 * empty image, so the caller falls back to the raster instead of showing something half-drawn.
 */
private fun renderVector(xml: String, sizePx: Int): Bitmap? {
    val viewportWidth = xml.attr("android:viewportWidth")?.toFloatOrNull() ?: return null
    val viewportHeight = xml.attr("android:viewportHeight")?.toFloatOrNull() ?: return null
    if (viewportWidth <= 0f || viewportHeight <= 0f) return null

    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(sizePx / viewportWidth, sizePx / viewportHeight)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    // One pass over the tags in order: a <group> opens a transform that its own </group> closes, and
    // every <path> in between draws under whatever transforms are currently open.
    val tags = Regex("""<(/?)(group|path)\b([^>]*)>""").findAll(xml)
    var depth = 0
    for (tag in tags) {
        val closing = tag.groupValues[1] == "/"
        val name = tag.groupValues[2]
        val attributes = tag.groupValues[3]
        when {
            name == "group" && closing -> if (depth > 0) { canvas.restore(); depth-- }
            name == "group" -> {
                canvas.save()
                depth++
                val pivotX = attributes.attr("android:pivotX")?.toFloatOrNull() ?: 0f
                val pivotY = attributes.attr("android:pivotY")?.toFloatOrNull() ?: 0f
                canvas.translate(
                    attributes.attr("android:translateX")?.toFloatOrNull() ?: 0f,
                    attributes.attr("android:translateY")?.toFloatOrNull() ?: 0f,
                )
                canvas.rotate(
                    attributes.attr("android:rotation")?.toFloatOrNull() ?: 0f,
                    pivotX,
                    pivotY,
                )
                canvas.scale(
                    attributes.attr("android:scaleX")?.toFloatOrNull() ?: 1f,
                    attributes.attr("android:scaleY")?.toFloatOrNull() ?: 1f,
                    pivotX,
                    pivotY,
                )
            }
            // A self-closing <path .../> matches with an empty closing group, so only draw the open form.
            name == "path" && !closing -> {
                val data = attributes.attr("android:pathData") ?: continue
                val fill = attributes.attr("android:fillColor") ?: continue
                // A theme/resource reference resolves to nothing here; skipping keeps a wrong colour off
                // the canvas rather than guessing one.
                if (fill.startsWith("@") || fill.startsWith("?")) continue
                val colour = parseColourLiteral(fill) ?: continue
                val alpha = attributes.attr("android:fillAlpha")?.toFloatOrNull() ?: 1f
                val path = runCatching { PathParser.createPathFromPathData(data) }.getOrNull() ?: continue
                if (attributes.attr("android:fillType").equals("evenOdd", ignoreCase = true)) {
                    path.fillType = Path.FillType.EVEN_ODD
                }
                paint.color = colour
                paint.alpha = (Color.alpha(colour) * alpha).toInt().coerceIn(0, 255)
                canvas.drawPath(path, paint)
            }
        }
    }
    while (depth > 0) { canvas.restore(); depth-- }
    // Nothing drawn means nothing this could read: without this the blank result would be composed
    // over the background as if it were the artwork, and the icon would come out a flat coloured square.
    return bitmap.takeUnless { it.isFullyTransparent() }
}

/**
 * Reads a colour literal from a resource file, the short `#RGB` / `#ARGB` forms included.
 *
 * [Color.parseColor] handles only `#RRGGBB` and `#AARRGGBB` and throws on the short forms, which the
 * resource compiler expands when the app is built, so repositories write them freely: an
 * `android:fillColor="#fff"` (confirmed on fluxerapp/flutter_client) left every path of the foreground
 * undrawn, and its icon came out as its bare background colour. Null when the value is neither a
 * colour literal nor one of the names [Color.parseColor] knows.
 */
private fun parseColourLiteral(value: String): Int? {
    val text = value.trim()
    val expanded = if (text.startsWith("#") && (text.length == 4 || text.length == 5)) {
        // Each digit stands for a doubled pair: #f80 is #ff8800, #8f80 is #88ff8800.
        text.drop(1).fold(StringBuilder("#")) { out, digit -> out.append(digit).append(digit) }.toString()
    } else {
        text
    }
    return runCatching { Color.parseColor(expanded) }.getOrNull()
}

/** Drops `<!-- ... -->` blocks. Every scan below reads tags with a regex, and repositories routinely
 *  open these files with a licence header that quotes markup (a GPL notice's own `<http://...>` among
 *  them), which would otherwise be read as content. */
private fun String.withoutXmlComments(): String = XML_COMMENT_REGEX.replace(this, "")

private val XML_COMMENT_REGEX = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)

private val SOLID_COLOUR_REGEX = Regex("""<solid\b[^>]*android:color\s*=\s*"([^"]+)"""")

/** The value of an `android:*` attribute in a tag (or in a whole document, for the root's own). */
private fun String.attr(name: String): String? =
    Regex("""${Regex.escape(name)}\s*=\s*"([^"]*)"""").find(this)?.groupValues?.get(1)
