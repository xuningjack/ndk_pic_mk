package com.example.ndk_pic.processing

import com.example.ndk_pic.domain.ImageProcessor
import com.example.ndk_pic.domain.PixelBuffer
import com.example.ndk_pic.domain.ProcessParams

internal class NativeImageProcessor : ImageProcessor {
    override fun process(source: PixelBuffer, params: ProcessParams): PixelBuffer {
        check(NativeImageBridge.available) { "当前设备没有加载 libndk_pic.so" }
        val output = try {
            NativeImageBridge.getImage(
                source.pixels,
                source.width,
                source.height,
                params.brightnessOffset,
                params.contrastFactor,
            )
        } catch (error: UnsatisfiedLinkError) {
            throw IllegalStateException("NDK 函数未找到", error)
        }
        check(output.size == source.pixels.size) { "NDK 返回的像素数量不正确" }
        return PixelBuffer(output, source.width, source.height)
    }
}
