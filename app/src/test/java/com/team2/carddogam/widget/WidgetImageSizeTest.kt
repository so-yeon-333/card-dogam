package com.team2.carddogam.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetImageSizeTest {

    @Test
    fun smallImage_isNotScaled() {
        assertEquals(1, WidgetImageSize.sampleSize(300, 400, 400))
    }

    @Test
    fun largeImage_isHalvedUntilItFits() {
        // 1600 -> 800 -> 400
        assertEquals(4, WidgetImageSize.sampleSize(1200, 1600, 400))
    }

    @Test
    fun invalidSize_returnsOne() {
        assertEquals(1, WidgetImageSize.sampleSize(-1, -1, 400))
    }
}
