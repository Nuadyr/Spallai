package io.github.nuadyr.spallai

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private const val OPAQUE = 0xFF000000

private fun rgb(value: Long) = Color(OPAQUE or value)

private val light =
    lightColorScheme(
        primary = rgb(0x223D55),
        onPrimary = rgb(0xFFFFFF),
        primaryContainer = rgb(0xCFCFE7),
        onPrimaryContainer = rgb(0x193142),
        secondaryContainer = rgb(0xE9EAEC),
        onSecondaryContainer = rgb(0x2C2C30),
        background = rgb(0xF5F6F7),
        onBackground = rgb(0x111213),
        surfaceContainerHigh = rgb(0xE2E3E6),
        onSurface = rgb(0x111213),
        onSurfaceVariant = rgb(0x43444B),
        tertiary = rgb(0x4A61A6),
    )
private val dark =
    darkColorScheme(
        primary = rgb(0xBBBBDD),
        onPrimary = rgb(0x111213),
        primaryContainer = rgb(0x193142),
        onPrimaryContainer = rgb(0xCFCFE7),
        secondaryContainer = rgb(0x2C2C30),
        onSecondaryContainer = rgb(0xCDCAC1),
        background = rgb(0x111213),
        onBackground = rgb(0xCDCAC1),
        surfaceContainerHigh = rgb(0x2C2C30),
        onSurface = rgb(0xCDCAC1),
        onSurfaceVariant = rgb(0xBEBBB2),
        tertiary = rgb(0x8E90C7),
    )

private val appTypography =
    Typography().let {
        it.copy(titleLarge = it.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold))
    }

@Composable
fun SpallaiTheme(content: @Composable () -> Unit) {
    MaterialTheme(if (isSystemInDarkTheme()) dark else light, typography = appTypography, content = content)
}
