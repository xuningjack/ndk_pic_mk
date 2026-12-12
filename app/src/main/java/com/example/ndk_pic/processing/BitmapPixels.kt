package com.example.ndk_pic.processing

import android.graphics.Bitmap
import com.example.ndk_pic.domain.PixelBuffer

internal fun Bitmap.toPixelBuffer(): PixelBuffer {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    return PixelBuffer(pixels, width, height)
}

internal fun PixelBuffer.toBitmap(): Bitmap {
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}
