package com.jeiel85.wildhavenidle.renew.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme =
  lightColorScheme(
    primary = ArtisticOlive,
    secondary = ArtisticSage,
    tertiary = ArtisticTerraCotta,
    background = ArtisticIvory,
    surface = LightSurface,
    onPrimary = Color.White,
    onSecondary = ArtisticCharcoal,
    onBackground = ArtisticCharcoal,
    onSurface = ArtisticCharcoal,
    surfaceVariant = ArtisticEarthySand,
    onSurfaceVariant = ArtisticCharcoal
  )

/**
 * 밝은 배색 하나만 쓴다. 화면의 카드·배경·글자색 대부분이 밝은 배색 기준 고정값이라, 시스템 다크 모드를
 * 따라가면 흰 카드 위에 밝은 글자가 놓여 읽을 수 없었다. 다크 배색을 다시 넣으려면 고정 색부터
 * colorScheme 기준으로 옮겨야 한다.
 */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = LightColorScheme, typography = Typography, content = content)
}
