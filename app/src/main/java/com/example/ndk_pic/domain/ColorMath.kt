package com.example.ndk_pic.domain

/**
 * Integer brightness and contrast shared by the Kotlin path.
 * native_image.c duplicates this formula and must be updated together.
 */
internal object ColorMath {
    fun applyChannel(channel: Int, brightnessOffset: Int, contrastFactor: Int): Int {
        val brightened = (channel + brightnessOffset).coerceIn(0, 255)
        val product = (brightened - 128).toLong() * contrastFactor.toLong()
        val shifted = (product shr 16).toInt()
        return (shifted + 128).coerceIn(0, 255)
    }
}
