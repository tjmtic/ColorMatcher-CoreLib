package com.abyxcz.colormatcher.core.sample

import com.abyxcz.colormatcher.core.color.Srgb
import com.abyxcz.colormatcher.core.color.WhiteBalance

/** Whether a measurement was white-balanced against a reference card, and if not, why. */
enum class BalanceStatus {
    /** Corrected against the card: the color is trustworthy. */
    BALANCED,

    /** No card was marked: the color is as the camera saw it, under unknown light. */
    NO_CARD,

    /**
     * A card was marked but could not be used: off the image, not one flat color, too dark,
     * overexposed, too far off its known color, or lit differently from the clay.
     */
    CARD_UNUSABLE,
}

/**
 * A clay's measured color, ready to match: white-balanced when [balance] is
 * [BalanceStatus.BALANCED], otherwise as sampled. [spread] is the clay patch's (see [PatchSample]);
 * [uneven] says it is too large for one color to stand for the patch.
 */
data class ClayMeasurement(val color: Srgb, val spread: Double, val balance: BalanceStatus) {
    val uneven: Boolean
        get() = spread > UNEVEN_SPREAD
}

/**
 * Measures the clay at [clay] in [buffer]. When [card] marks a reference card of known [cardColor]
 * in the same image, the clay is white-balanced against it; a card that cannot be sampled or
 * trusted leaves the clay uncorrected and says so. Null when the clay patch has no pixel to sample.
 */
fun measureClay(buffer: PixelBuffer, clay: Patch, card: Patch?, cardColor: Srgb): ClayMeasurement? =
    samplePatch(buffer, clay)?.let {
        measureAgainstCard(it.color, it.spread, buffer, card, cardColor)
    }

/**
 * A clay [color] with its [spread], white-balanced against the card at [card] in [buffer] (known
 * color [cardColor]) when one is marked and usable; the one place that decides, for a sampled patch
 * ([measureClay]) and for anything else measured in the same photo, such as a clustered part.
 *
 * The card is unusable, and the clay left as sampled, when its patch:
 * - has no pixel in the image;
 * - is not one flat color (spread past [UNEVEN_SPREAD]): half on the card and half on the table, or
 *   on a highlight, it averages to a plausible gray that is not the card's;
 * - is too dark, clipped, or too far off its known color for [WhiteBalance.fromReference];
 * - would push this clay past white ([WhiteBalance.clips]): then card and clay are not under the
 *   same light.
 */
fun measureAgainstCard(
    color: Srgb,
    spread: Double,
    buffer: PixelBuffer,
    card: Patch?,
    cardColor: Srgb,
): ClayMeasurement {
    if (card == null) return ClayMeasurement(color, spread, BalanceStatus.NO_CARD)
    val balance =
        samplePatch(buffer, card)
            ?.takeIf { it.spread <= UNEVEN_SPREAD }
            ?.let { WhiteBalance.fromReference(it.color, cardColor) }
            ?.takeUnless { it.clips(color) }
    return if (balance == null) ClayMeasurement(color, spread, BalanceStatus.CARD_UNUSABLE)
    else ClayMeasurement(balance.correct(color), spread, BalanceStatus.BALANCED)
}

/** ΔE00: past this, the patch is visibly more than one color (see Closeness.NOTICEABLE). */
private const val UNEVEN_SPREAD = 5.0
