package com.example.ndk_pic.domain

internal interface ImageProcessor {
    fun process(source: PixelBuffer, params: ProcessParams): PixelBuffer
}
