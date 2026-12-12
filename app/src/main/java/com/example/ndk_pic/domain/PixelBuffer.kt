package com.example.ndk_pic.domain

internal class PixelBuffer(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
) {
    init {
        require(width > 0 && height > 0) { "图片尺寸无效" }
        require(pixels.size.toLong() == width.toLong() * height.toLong()) {
            "像素数量与尺寸不一致"
        }
    }
}
