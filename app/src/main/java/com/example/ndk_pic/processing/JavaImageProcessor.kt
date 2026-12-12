package com.example.ndk_pic.processing

import com.example.ndk_pic.domain.ColorMath
import com.example.ndk_pic.domain.ImageProcessor
import com.example.ndk_pic.domain.PixelBuffer
import com.example.ndk_pic.domain.ProcessParams

internal class JavaImageProcessor : ImageProcessor {
    override fun process(source: PixelBuffer, params: ProcessParams): PixelBuffer {
        val input = source.pixels
        val output = IntArray(input.size)
        val brightnessOffset = params.brightnessOffset
        val contrastFactor = params.contrastFactor
        for (index in input.indices) {
            output[index] = adjust(input[index], brightnessOffset, contrastFactor)
        }
        return PixelBuffer(output, source.width, source.height)
    }

    private fun adjust(color: Int, brightnessOffset: Int, contrastFactor: Int): Int {
        val alpha = color ushr 24
        val red = ColorMath.applyChannel((color ushr 16) and 0xFF, brightnessOffset, contrastFactor)
        val green = ColorMath.applyChannel((color ushr 8) and 0xFF, brightnessOffset, contrastFactor)
        val blue = ColorMath.applyChannel(color and 0xFF, brightnessOffset, contrastFactor)
        return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }
}
