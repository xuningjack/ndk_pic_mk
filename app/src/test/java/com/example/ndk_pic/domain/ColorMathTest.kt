package com.example.ndk_pic.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorMathTest {
    @Test
    fun defaultParams_matchFixedPointFactors() {
        val params = ProcessParams.Default
        assertEquals(-51, params.brightnessOffset)
        assertEquals(78643, params.contrastFactor)
    }

    @Test
    fun white_isDarkenedAndThenPulledBrighterByContrast() {
        assertEquals(219, ColorMath.applyChannel(255, -51, 78643))
    }

    @Test
    fun black_staysBlack() {
        assertEquals(0, ColorMath.applyChannel(0, -51, 78643))
    }

    @Test
    fun midGray_movesFurtherFromNeutral() {
        assertEquals(66, ColorMath.applyChannel(128, -51, 78643))
    }
}
