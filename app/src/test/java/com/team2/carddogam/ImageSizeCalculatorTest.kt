package com.team2.carddogam

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSizeCalculatorTest {

    @Test
    fun landscapeImage_scalesLongestDimensionToLimit() {
        assertEquals(ImageSize(768, 576), ImageSizeCalculator.calculate(4000, 3000, 768))
    }

    @Test
    fun portraitImage_scalesLongestDimensionToLimit() {
        assertEquals(ImageSize(512, 768), ImageSizeCalculator.calculate(2000, 3000, 768))
    }

    @Test
    fun smallImage_isNotUpscaled() {
        assertEquals(ImageSize(640, 480), ImageSizeCalculator.calculate(640, 480, 768))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidImageSize_isRejected() {
        ImageSizeCalculator.calculate(0, 480, 768)
    }
}
