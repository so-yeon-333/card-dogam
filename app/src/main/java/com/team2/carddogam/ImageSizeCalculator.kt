package com.team2.carddogam

import kotlin.math.roundToInt

data class ImageSize(val width: Int, val height: Int)

object ImageSizeCalculator {

    fun calculate(width: Int, height: Int, maxDimension: Int): ImageSize {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        require(maxDimension > 0) { "Maximum dimension must be positive" }

        val longestDimension = maxOf(width, height)
        if (longestDimension <= maxDimension) {
            return ImageSize(width, height)
        }

        val scale = maxDimension.toFloat() / longestDimension
        return ImageSize(
            width = (width * scale).roundToInt().coerceAtLeast(1),
            height = (height * scale).roundToInt().coerceAtLeast(1),
        )
    }
}
