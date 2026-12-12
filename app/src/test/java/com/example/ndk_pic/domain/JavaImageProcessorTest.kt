package com.example.ndk_pic.domain

import com.example.ndk_pic.processing.JavaImageProcessor
import org.junit.Assert.assertEquals
import org.junit.Test

class JavaImageProcessorTest {
    @Test
    fun opaqueWhite_keepsAlphaAndAdjustsChannels() {
        val source = PixelBuffer(intArrayOf(0xFFFFFFFF.toInt()), 1, 1)
        val result = JavaImageProcessor().process(source, ProcessParams.Default)
        assertEquals(0xFFDBDBDB.toInt(), result.pixels[0])
    }

    @Test
    fun opaqueBlack_keepsAlpha() {
        val source = PixelBuffer(intArrayOf(0xFF000000.toInt()), 1, 1)
        val result = JavaImageProcessor().process(source, ProcessParams.Default)
        assertEquals(0xFF000000.toInt(), result.pixels[0])
    }
}
