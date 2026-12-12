package com.example.ndk_pic.domain

internal data class ProcessParams(
    val brightness: Float,
    val contrast: Float,
) {
    val brightnessOffset: Int
        get() = (brightness * 255f).toInt()

    val contrastFactor: Int
        get() = ((1f + contrast) * 65536f).toInt()

    companion object {
        const val DEFAULT_BRIGHTNESS = -0.2f
        const val DEFAULT_CONTRAST = 0.2f

        val Default = ProcessParams(DEFAULT_BRIGHTNESS, DEFAULT_CONTRAST)
    }
}
