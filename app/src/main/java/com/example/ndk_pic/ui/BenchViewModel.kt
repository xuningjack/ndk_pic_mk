package com.example.ndk_pic.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ndk_pic.R
import com.example.ndk_pic.domain.PixelBuffer
import com.example.ndk_pic.domain.ProcessParams
import com.example.ndk_pic.processing.JavaImageProcessor
import com.example.ndk_pic.processing.NativeImageBridge
import com.example.ndk_pic.processing.NativeImageProcessor
import com.example.ndk_pic.processing.toBitmap
import com.example.ndk_pic.processing.toPixelBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class ProcessMode {
    Original,
    Java,
    Native,
    Compare,
}

internal data class BenchUiState(
    val mode: ProcessMode = ProcessMode.Original,
    val preview: Bitmap? = null,
    val secondaryPreview: Bitmap? = null,
    val primaryElapsedMs: Long? = null,
    val secondaryElapsedMs: Long? = null,
    val pixelsMatch: Boolean? = null,
    val running: Boolean = false,
    val nativeAvailable: Boolean = false,
    val brightness: Float = ProcessParams.DEFAULT_BRIGHTNESS,
    val contrast: Float = ProcessParams.DEFAULT_CONTRAST,
    val error: String? = null,
    val apiLevel: Int = Build.VERSION.SDK_INT,
    val abi: String = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
)

internal class BenchViewModel(application: Application) : AndroidViewModel(application) {
    var uiState by mutableStateOf(BenchUiState())
        private set

    private val javaProcessor = JavaImageProcessor()
    private val nativeProcessor = NativeImageProcessor()
    private var source = PixelBuffer(IntArray(1), 1, 1)
    private var originalBitmap: Bitmap? = null
    private var decodeMs: Long = 0
    private var work: Job? = null

    init {
        val nativeAvailable = NativeImageBridge.available
        val start = System.nanoTime()
        val bitmap = decodeSample()
        decodeMs = elapsedMs(start)
        originalBitmap = bitmap
        source = bitmap.toPixelBuffer()
        uiState = BenchUiState(
            mode = ProcessMode.Original,
            preview = bitmap,
            primaryElapsedMs = decodeMs,
            nativeAvailable = nativeAvailable,
        )
    }

    fun setBrightness(value: Float) {
        uiState = uiState.copy(brightness = value.coerceIn(-0.4f, 0.4f))
    }

    fun setContrast(value: Float) {
        uiState = uiState.copy(contrast = value.coerceIn(0f, 0.8f))
    }

    fun showOriginal() = launchWork {
        uiState.copy(
            mode = ProcessMode.Original,
            preview = originalBitmap,
            secondaryPreview = null,
            primaryElapsedMs = decodeMs,
            secondaryElapsedMs = null,
            pixelsMatch = null,
            error = null,
        )
    }

    fun processJava() = launchWork {
        val params = currentParams()
        val (buffer, ms) = withContext(Dispatchers.Default) {
            timed { javaProcessor.process(source, params) }
        }
        uiState.copy(
            mode = ProcessMode.Java,
            preview = buffer.toBitmap(),
            secondaryPreview = null,
            primaryElapsedMs = ms,
            secondaryElapsedMs = null,
            pixelsMatch = null,
            error = null,
        )
    }

    fun processNative() = launchWork {
        if (!uiState.nativeAvailable) {
            return@launchWork uiState.copy(error = "当前 ABI 没有可用的 NDK 库")
        }
        val params = currentParams()
        val (buffer, ms) = withContext(Dispatchers.Default) {
            timed { nativeProcessor.process(source, params) }
        }
        uiState.copy(
            mode = ProcessMode.Native,
            preview = buffer.toBitmap(),
            secondaryPreview = null,
            primaryElapsedMs = ms,
            secondaryElapsedMs = null,
            pixelsMatch = null,
            error = null,
        )
    }

    fun compare() = launchWork {
        if (!uiState.nativeAvailable) {
            return@launchWork uiState.copy(error = "当前 ABI 没有可用的 NDK 库")
        }
        val params = currentParams()
        val outcome = withContext(Dispatchers.Default) {
            val (javaBuffer, javaMs) = timed { javaProcessor.process(source, params) }
            val (nativeBuffer, nativeMs) = timed { nativeProcessor.process(source, params) }
            CompareOutcome(
                javaBuffer = javaBuffer,
                nativeBuffer = nativeBuffer,
                javaMs = javaMs,
                nativeMs = nativeMs,
                pixelsMatch = javaBuffer.pixels.contentEquals(nativeBuffer.pixels),
            )
        }
        uiState.copy(
            mode = ProcessMode.Compare,
            preview = outcome.javaBuffer.toBitmap(),
            secondaryPreview = outcome.nativeBuffer.toBitmap(),
            primaryElapsedMs = outcome.javaMs,
            secondaryElapsedMs = outcome.nativeMs,
            pixelsMatch = outcome.pixelsMatch,
            error = null,
        )
    }

    private fun launchWork(block: suspend () -> BenchUiState) {
        work?.cancel()
        work = viewModelScope.launch {
            uiState = uiState.copy(running = true, error = null)
            try {
                val next = block()
                uiState = next.copy(running = false)
            } catch (cancelled: CancellationException) {
                uiState = uiState.copy(running = false)
                throw cancelled
            } catch (error: Throwable) {
                uiState = uiState.copy(
                    running = false,
                    error = error.message ?: "处理失败",
                )
            }
        }
    }

    private fun currentParams(): ProcessParams {
        return ProcessParams(uiState.brightness, uiState.contrast)
    }

    private fun decodeSample(): Bitmap {
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(
            getApplication<Application>().resources,
            R.drawable.sample_photo,
            options,
        ) ?: error("无法解码示例图")
    }

    private inline fun <T> timed(block: () -> T): Pair<T, Long> {
        val start = System.nanoTime()
        val value = block()
        return value to elapsedMs(start)
    }

    private fun elapsedMs(startNanos: Long): Long {
        return (System.nanoTime() - startNanos) / 1_000_000L
    }

    private data class CompareOutcome(
        val javaBuffer: PixelBuffer,
        val nativeBuffer: PixelBuffer,
        val javaMs: Long,
        val nativeMs: Long,
        val pixelsMatch: Boolean,
    )
}
