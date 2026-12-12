package com.example.ndk_pic.processing

internal object NativeImageBridge {
    val available: Boolean

    init {
        available = try {
            System.loadLibrary("ndk_pic")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    @JvmStatic
    external fun getImage(
        buffer: IntArray,
        width: Int,
        height: Int,
        brightnessOffset: Int,
        contrastFactor: Int,
    ): IntArray
}
