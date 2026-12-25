package io.github.nuadyr.spallai
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private fun c(v: Long) = Color(0xFF000000 or v)
private val light = lightColorScheme(
    primary = c(0x223D55), onPrimary = c(0xFFFFFF), primaryContainer = c(0xCFCFE7), onPrimaryContainer = c(0x193142),
    secondaryContainer = c(0xE9EAEC), onSecondaryContainer = c(0x2C2C30), background = c(0xF5F6F7), onBackground = c(0x111213),
    surfaceContainerHigh = c(0xE2E3E6), onSurface = c(0x111213), onSurfaceVariant = c(0x43444B), tertiary = c(0x4A61A6))
private val dark = darkColorScheme(
    primary = c(0xBBBBDD), onPrimary = c(0x111213), primaryContainer = c(0x193142), onPrimaryContainer = c(0xCFCFE7),
    secondaryContainer = c(0x2C2C30), onSecondaryContainer = c(0xCDCAC1), background = c(0x111213), onBackground = c(0xCDCAC1),
    surfaceContainerHigh = c(0x2C2C30), onSurface = c(0xCDCAC1), onSurfaceVariant = c(0xBEBBB2), tertiary = c(0x8E90C7))

@Composable
fun SpallaiTheme(content: @Composable () -> Unit) {
    val base = Typography()
    fun TextStyle() = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
    MaterialTheme(if (isSystemInDarkTheme()) dark else light, typography = base.copy(titleLarge = TextStyle()), content = content)
}
