package com.example.jetpackshop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(primary = Color(0xFF2E7D32), secondary = Color(0xFFF57C00), tertiary = Color(0xFF1565C0))
private val Dark = darkColorScheme(primary = Color(0xFF81C784), secondary = Color(0xFFFFB74D), tertiary = Color(0xFF90CAF9))

/** MaterialTheme provides colors, typography and shapes to every composable below it. */
@Composable
fun JetpackShopTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Dark else Light, content = content)
}
