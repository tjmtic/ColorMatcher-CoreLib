package com.abyxcz.colormatcher.core.color

/**
 * A white balance: per-channel gains in linear light, von Kries style in linear sRGB. Made from a
 * reference card in the frame: [fromReference] takes how the camera saw the card and the card's
 * known color, and [correct] applies the same gains to anything else in that frame.
 */
data class WhiteBalance(val red: Double, val green: Double, val blue: Double) {
    /** [color] as it would look under the light the reference was measured for. */
    fun correct(color: Srgb): Srgb =
        Srgb(
            linearToSrgb(srgbToLinear(color.r) * red),
            linearToSrgb(srgbToLinear(color.g) * green),
            linearToSrgb(srgbToLinear(color.b) * blue),
        )

    /**
     * Whether correcting [color] pushes a channel past white, where [correct] can only clip it to
     * 255 and the true color is lost. A clay brighter than white under the card's light is not lit
     * like the card.
     */
    fun clips(color: Srgb): Boolean =
        srgbToLinear(color.r) * red > 1.0 ||
            srgbToLinear(color.g) * green > 1.0 ||
            srgbToLinear(color.b) * blue > 1.0

    companion object {
        /** Changes nothing: for a frame with no reference card. */
        val NONE = WhiteBalance(1.0, 1.0, 1.0)

        /**
         * The balance that turns [observed] (the card as the camera saw it) into [reference] (the
         * card's known color). Null when the observation cannot be trusted: a channel too dark to
         * divide by (under 1% linear light — the card is not in frame), clipped at 255
         * (overexposed, so its true value is unknown), or more than [MAX_GAIN] times off its known
         * value either way. A card that far off is not lit like the scene (in shadow, or in a
         * highlight), and its gains would amplify noise or push the clay past white: a shadowed
         * card at 26 against a gray of 119 asked for ×17.8.
         */
        fun fromReference(observed: Srgb, reference: Srgb): WhiteBalance? {
            val channels = listOf(observed.r, observed.g, observed.b)
            val usable = channels.all { srgbToLinear(it) >= MIN_LINEAR && it < CLIPPED }
            if (!usable) return null
            val balance =
                WhiteBalance(
                    red = srgbToLinear(reference.r) / srgbToLinear(observed.r),
                    green = srgbToLinear(reference.g) / srgbToLinear(observed.g),
                    blue = srgbToLinear(reference.b) / srgbToLinear(observed.b),
                )
            val gains = listOf(balance.red, balance.green, balance.blue)
            return balance.takeIf { gains.all { it in (1.0 / MAX_GAIN)..MAX_GAIN } }
        }

        /** Two stops: the most a channel's gain may be, up or down. */
        const val MAX_GAIN = 4.0

        private const val MIN_LINEAR = 0.01
        private const val CLIPPED = 255
    }
}
