package com.jeiel85.wildhavenidle.renew.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val scheme = lightColorScheme(
    primary = Haven.Moss,
    onPrimary = Color.White,
    secondary = Haven.Ochre,
    background = Haven.Paper,
    onBackground = Haven.Ink,
    surface = Haven.Paper,
    onSurface = Haven.Ink,
    surfaceVariant = Haven.PaperDeep,
    onSurfaceVariant = Haven.InkSoft,
    outline = Haven.Line,
    error = Haven.Berry,
)

/** 배경 그림이 낮 풍경 하나라 시스템 다크 모드와 상관없이 밝은 배색을 쓴다. */
@Composable
fun HavenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = HavenTypography, content = content)
}
