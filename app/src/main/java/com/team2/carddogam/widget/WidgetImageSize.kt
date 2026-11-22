package com.team2.carddogam.widget

object WidgetImageSize {

    // BitmapFactory inSampleSize: halve the image until its longest side fits maxSize.
    fun sampleSize(width: Int, height: Int, maxSize: Int): Int {
        if (width <= 0 || height <= 0 || maxSize <= 0) {
            return 1
        }
        var sampleSize = 1
        while (maxOf(width, height) / sampleSize > maxSize) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
