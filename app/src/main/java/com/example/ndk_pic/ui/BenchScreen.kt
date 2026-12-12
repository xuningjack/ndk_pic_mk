package com.example.ndk_pic.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun BenchScreen(viewModel: BenchViewModel = viewModel()) {
    val state = viewModel.uiState
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(state)
            PreviewFrame(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 180.dp),
            )
            StatusCard(state)
            ParameterSliders(state, viewModel)
            ActionRow(state, viewModel)
        }
    }
}

@Composable
private fun Header(state: BenchUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "亮度与对比度",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "API ${state.apiLevel} · ${state.abi}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewFrame(state: BenchUiState, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0E0C0A))
            .border(1.dp, Color(0xFF3A332A), shape)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (state.mode == ProcessMode.Compare &&
            state.preview != null &&
            state.secondaryPreview != null
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LabeledBitmap("Java", state.preview, Modifier.weight(1f))
                LabeledBitmap("NDK", state.secondaryPreview, Modifier.weight(1f))
            }
        } else if (state.preview != null) {
            BitmapImage(
                bitmap = state.preview,
                contentDescription = "当前图片",
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (state.running) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun LabeledBitmap(label: String, bitmap: Bitmap, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
        BitmapImage(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

@Composable
private fun BitmapImage(
    bitmap: Bitmap,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun StatusCard(state: BenchUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = statusTitle(state),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = statusDetail(state),
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.titleLarge,
        )
        state.error?.let { message ->
            Text(text = message, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun ParameterSliders(state: BenchUiState, viewModel: BenchViewModel) {
    Column {
        PercentSlider(
            label = "亮度",
            valueText = signedPercent(state.brightness),
            value = state.brightness,
            range = -0.4f..0.4f,
            enabled = !state.running,
            onChange = viewModel::setBrightness,
        )
        PercentSlider(
            label = "对比度",
            valueText = "+${(state.contrast * 100).roundToInt()}%",
            value = state.contrast,
            range = 0f..0.8f,
            enabled = !state.running,
            onChange = viewModel::setContrast,
        )
    }
}

@Composable
private fun PercentSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = valueText,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Monospace,
        )
    }
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        enabled = enabled,
    )
}

@Composable
private fun ActionRow(state: BenchUiState, viewModel: BenchViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BenchButton("原图", Modifier.weight(1f), state.running, viewModel::showOriginal)
        BenchButton("Java", Modifier.weight(1f), state.running, viewModel::processJava)
        BenchButton(
            label = "NDK",
            modifier = Modifier.weight(1f),
            running = state.running,
            onClick = viewModel::processNative,
            enabled = state.nativeAvailable,
        )
        BenchButton(
            label = "对照",
            modifier = Modifier.weight(1f),
            running = state.running,
            onClick = viewModel::compare,
            enabled = state.nativeAvailable,
            container = MaterialTheme.colorScheme.primary,
            content = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun BenchButton(
    label: String,
    modifier: Modifier,
    running: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled && !running,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.4f),
            disabledContentColor = content.copy(alpha = 0.4f),
        ),
    ) {
        Text(text = label, textAlign = TextAlign.Center)
    }
}

private fun statusTitle(state: BenchUiState): String {
    return when (state.mode) {
        ProcessMode.Original -> "原图解码"
        ProcessMode.Java -> "Java 处理"
        ProcessMode.Native -> "NDK 处理"
        ProcessMode.Compare -> when (state.pixelsMatch) {
            true -> "像素一致"
            false -> "像素不一致"
            null -> "对照"
        }
    }
}

private fun statusDetail(state: BenchUiState): String {
    val primary = state.primaryElapsedMs
    val secondary = state.secondaryElapsedMs
    if (state.mode == ProcessMode.Compare && primary != null && secondary != null) {
        val speed = if (secondary > 0 && primary > secondary) {
            String.format(Locale.US, " · NDK 快 %.1f 倍", primary.toDouble() / secondary)
        } else {
            ""
        }
        return "Java ${primary} ms · NDK ${secondary} ms$speed"
    }
    return if (primary == null) "—" else "${primary} ms"
}

private fun signedPercent(value: Float): String {
    val percent = (value * 100).roundToInt()
    return if (percent > 0) "+$percent%" else "$percent%"
}
