package com.example.ndk_pic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF14120E)
private val Paper = Color(0xFFF3EDE3)
private val Amber = Color(0xFFE6A15C)
private val AmberInk = Color(0xFF2A1C0C)
private val Sea = Color(0xFF7EB6C9)
private val Clay = Color(0xFFE07A5F)
private val Card = Color(0xFF2A261F)

private val NdkColors = darkColorScheme(
    primary = Amber,
    onPrimary = AmberInk,
    secondary = Sea,
    tertiary = Clay,
    background = Ink,
    onBackground = Paper,
    surface = Color(0xFF1E1B16),
    onSurface = Paper,
    surfaceVariant = Card,
    onSurfaceVariant = Color(0xFFA39888),
    error = Color(0xFFE07A5F),
    onError = AmberInk,
)

@Composable
internal fun NdkPicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NdkColors,
        content = content,
    )
}
