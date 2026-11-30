package com.looker.droidify.utility.common

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What an app's icon offers as the accent colour for its detail page.
 *
 * The distinction matters because a black-and-white icon has no answer of its own: which of black or
 * white can actually be seen depends on the theme it lands in, and only the screen knows that. Keeping
 * [Monochrome] as its own case, rather than resolving it here, is what lets this stay a pure function
 * of the icon's pixels and therefore cacheable across theme changes (see [IconAccentCache]).
 */
sealed interface IconAccent {

    /** A colour genuinely present in the icon, vivid enough to carry a page. */
    data class Colour(val argb: Int) : IconAccent

    /** The icon is black, white and greys only, with no colour to take. Resolved against whatever
     *  theme is actually on screen by [com.looker.droidify.compose.theme.ScopedAccentColor]. */
    data object Monochrome : IconAccent
}

/** A pixel this opaque or more counts as icon content; the rest is the canvas around it. */
private const val OPAQUE_ALPHA_THRESHOLD = 128

/**
 * How much colour a pixel needs before it reads as a colour rather than as a shade of grey. Chosen
 * against the real icons this was built for: the plate behind a logo is neutral (a measured 0.00 on
 * ReVanced Manager's), while the logo itself sat at 0.34, so anything in between separates them.
 */
private const val MIN_SATURATION = 0.15f

/**
 * How light or dark a colour may be and still work as an accent. An accent has to stand out from a
 * white page AND a black one, and near either end it cannot: the app's own light theme is a #FFFFFF
 * surface and its AMOLED theme a #000000 one, so a near-white or near-black accent is invisible in
 * one of them whatever its hue.
 *
 * These also catch the tinted plates pure saturation misses. Saturation is measured relative to how
 * much room a colour has left at its lightness, so a barely-blue white like #F0F2F8 scores an
 * impressive 0.36 while looking exactly like white. Its lightness, 0.96, is what gives it away.
 *
 * The dark end sits a little higher than the light one: a near-black plate tinted with its logo's hue
 * (Melyxar's #2D0606, lightness 0.10, behind its red) is big enough to outweigh the logo, and as an
 * accent read as a dull brown-red the logo never shows.
 */
private const val MIN_LIGHTNESS = 0.15f
private const val MAX_LIGHTNESS = 0.90f

/**
 * Colours are counted in buckets this many bits wide per channel, so that a logo drawn as a gradient
 * or with anti-aliased edges is counted as the one colour a person sees rather than as hundreds of
 * near-identical ones, none of which would then be dominant. The colour reported back is the true
 * average of a bucket's real pixels, so the bucketing costs no precision in the answer itself.
 */
private const val BUCKET_SHIFT = 5

/**
 * Which pixels count as shades of the colour picked (see [familyColour]): within this many degrees of
 * its hue, and showing at least this share of its colour. The share is what keeps out a dull plate of
 * the same hue, Jellyfin's navy behind its blue logo, while letting in the deep shading of a logo
 * drawn in relief, Melyxar's crimson under its red.
 */
private const val FAMILY_HUE_DEGREES = 20f
private const val FAMILY_MIN_CHROMA_SHARE = 0.4f

/** What [BUCKET_SHIFT] leaves of each 8-bit channel, and the number of buckets those make. */
private const val BUCKET_BITS = 8 - BUCKET_SHIFT
private const val BUCKET_MASK = (1 shl BUCKET_BITS) - 1
private const val BUCKET_COUNT = 1 shl (3 * BUCKET_BITS)

/** This icon's accent, or null when the bitmap has no opaque pixels at all (nothing to read). */
fun Bitmap.iconAccent(): IconAccent? {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    return iconAccentOf(pixels)
}

/**
 * The accent for an icon made of [pixels] (ARGB, row by row).
 *
 * Every colour in the icon is ranked by how much of it there is, weighed by how vivid it is, and the
 * first one that can actually serve as an accent wins. Taking the most common colour outright, which is
 * what this used to do, is what made these pages white: on a logo sitting on a plate the plate is simply
 * bigger, measured at 58% white against 42% pink on a real ReVanced Manager icon, so the page took the
 * colour of the canvas instead of the colour of the app. Walking past the unusable ones costs nothing and
 * lands on the colour a person would have named.
 *
 * The weighing is for a plate dark or dull enough to pass as a colour: Sable's is a near-black navy
 * (#1A1C28) on 51% of its icon, against 46% of a bright violet logo, and the page came out navy. Counted
 * by how much colour each actually shows, the logo comes out far ahead, as it does to the eye.
 *
 * Transparency is skipped rather than filled in. The previous approach had to flatten it onto
 * something, and whatever it chose (black, white, an average) became a large fake colour competing
 * with the real ones; here a transparent pixel is simply not a vote.
 *
 * The colour picked is then widened to its shades (see [familyColour]), so a logo drawn in relief gives
 * the colour it reads as, not its brightest highlight.
 */
internal fun iconAccentOf(pixels: IntArray): IconAccent? {
    // Counted in arrays, one slot per bucket, rather than in maps: a map boxed every pixel's bucket and
    // count, tens of thousands of times per icon.
    val populations = IntArray(BUCKET_COUNT)
    val sums = LongArray(BUCKET_COUNT * 3)
    val firstSeen = IntArray(BUCKET_COUNT)
    var distinct = 0
    var opaque = 0
    for (pixel in pixels) {
        if (pixel ushr 24 < OPAQUE_ALPHA_THRESHOLD) continue
        opaque++
        val red = pixel shr 16 and 0xFF
        val green = pixel shr 8 and 0xFF
        val blue = pixel and 0xFF
        val bucket = (red shr BUCKET_SHIFT shl (2 * BUCKET_BITS)) or
            (green shr BUCKET_SHIFT shl BUCKET_BITS) or
            (blue shr BUCKET_SHIFT)
        if (populations[bucket]++ == 0) firstSeen[distinct++] = bucket
        sums[bucket * 3] += red
        sums[bucket * 3 + 1] += green
        sums[bucket * 3 + 2] += blue
    }
    if (opaque == 0) return null

    // Buckets of equal weight rank in the iteration order of a HashMap keyed by the bucket's channels at
    // bits 16/8/0, the map this used to count into. Filling one with the same keys in the same
    // first-seen order rebuilds that order exactly, so ties still break the way they always have.
    val ranking = HashMap<Int, Int>()
    for (index in 0 until distinct) {
        val bucket = firstSeen[index]
        val key = (bucket shr (2 * BUCKET_BITS) shl 16) or
            (bucket shr BUCKET_BITS and BUCKET_MASK shl 8) or
            (bucket and BUCKET_MASK)
        ranking[key] = bucket
    }
    val accent = ranking.values
        .map { bucket ->
            val colour = averageColour(sums, bucket, populations[bucket])
            colour to populations[bucket] * chroma(colour)
        }
        .sortedByDescending { (_, weight) -> weight }
        .map { (colour, _) -> colour }
        .firstOrNull(::isUsableAccent)
    return if (accent != null) IconAccent.Colour(familyColour(pixels, accent)) else IconAccent.Monochrome
}

/**
 * [seed] as the eye takes it in across the icon: the average of every opaque pixel of its hue family
 * (see [FAMILY_HUE_DEGREES]), each weighed by how much colour it shows. A logo shaded from red down to
 * crimson reads as one deeper red, while its brightest bucket alone, which is what [seed] is, looked
 * lighter beside it on the page. A flat logo is its own family and comes back unchanged.
 */
private fun familyColour(pixels: IntArray, seed: Int): Int {
    val seedHue = hueOf(seed)
    val floor = FAMILY_MIN_CHROMA_SHARE * chroma(seed)
    var weight = 0.0
    var red = 0.0
    var green = 0.0
    var blue = 0.0
    for (pixel in pixels) {
        if (pixel ushr 24 < OPAQUE_ALPHA_THRESHOLD) continue
        val share = chroma(pixel)
        if (share == 0f || share < floor) continue
        val gap = abs(hueOf(pixel) - seedHue)
        if (minOf(gap, 360f - gap) > FAMILY_HUE_DEGREES) continue
        weight += share
        red += (pixel shr 16 and 0xFF) * share
        green += (pixel shr 8 and 0xFF) * share
        blue += (pixel and 0xFF) * share
    }
    if (weight == 0.0) return seed
    val family = (0xFF shl 24) or
        ((red / weight).roundToInt() shl 16) or
        ((green / weight).roundToInt() shl 8) or
        (blue / weight).roundToInt()
    return family.takeIf(::isUsableAccent) ?: seed
}

/** [argb]'s hue, in degrees from 0 to 360; 0 for a grey, which has none. */
private fun hueOf(argb: Int): Float {
    val red = (argb shr 16 and 0xFF) / 255f
    val green = (argb shr 8 and 0xFF) / 255f
    val blue = (argb and 0xFF) / 255f
    val high = maxOf(red, green, blue)
    val range = high - minOf(red, green, blue)
    if (range == 0f) return 0f
    val sector = when (high) {
        red -> ((green - blue) / range).mod(6f)
        green -> (blue - red) / range + 2f
        else -> (red - green) / range + 4f
    }
    return sector * 60f
}

/** A bucket's real colour: the mean of every pixel counted into it, not the bucket's own coordinates. */
private fun averageColour(sums: LongArray, bucket: Int, count: Int): Int {
    val red = (sums[bucket * 3] / count).toInt()
    val green = (sums[bucket * 3 + 1] / count).toInt()
    val blue = (sums[bucket * 3 + 2] / count).toInt()
    return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}

/** How much colour [argb] shows, from 0 (a grey) to 1 (a pure hue): its brightest channel minus its
 *  darkest. */
private fun chroma(argb: Int): Float {
    val red = argb shr 16 and 0xFF
    val green = argb shr 8 and 0xFF
    val blue = argb and 0xFF
    return (maxOf(red, green, blue) - minOf(red, green, blue)) / 255f
}

/** Whether [argb] has a real hue and sits far enough from both white and black to be seen on either. */
private fun isUsableAccent(argb: Int): Boolean {
    val red = (argb shr 16 and 0xFF) / 255f
    val green = (argb shr 8 and 0xFF) / 255f
    val blue = (argb and 0xFF) / 255f
    val high = maxOf(red, green, blue)
    val low = minOf(red, green, blue)
    val lightness = (high + low) / 2f
    if (lightness < MIN_LIGHTNESS || lightness > MAX_LIGHTNESS) return false
    val chroma = high - low
    if (chroma == 0f) return false
    // The lightness bounds above keep this denominator well clear of zero.
    val saturation = chroma / (1f - abs(2f * lightness - 1f))
    return saturation >= MIN_SATURATION
}
