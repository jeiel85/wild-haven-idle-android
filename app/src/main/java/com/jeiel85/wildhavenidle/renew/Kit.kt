package com.jeiel85.wildhavenidle.renew

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeiel85.wildhavenidle.renew.ui.theme.Haven

val CardShape = RoundedCornerShape(18.dp)

/** 가장자리가 살짝 도드라진 종이 판. */
fun Modifier.paper(radius: Dp = 18.dp, lift: Dp = 3.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return shadow(lift, shape, ambientColor = Haven.Ink, spotColor = Haven.Ink)
        .background(Brush.verticalGradient(listOf(Haven.Paper, Haven.PaperDeep)), shape)
        .border(1.dp, Haven.Line, shape)
        .clip(shape)
}

enum class Tone(val top: Color, val bottom: Color, val edge: Color, val text: Color) {
    MOSS(Color(0xFF6E9150), Haven.Moss, Haven.MossDeep, Color.White),
    GOLD(Color(0xFFFFDF8A), Color(0xFFEFB23F), Color(0xFF9A6418), Color(0xFF4A2F0B)),
    PLAIN(Haven.Paper, Haven.PaperDeep, Haven.Line, Haven.Ink),
    DANGER(Color(0xFFC75F55), Haven.Berry, Color(0xFF6E2222), Color.White),
}

/** 눌리는 두께가 있는 단추. */
@Composable
fun HavenButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.MOSS,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, label = "sink")
    val shape = RoundedCornerShape(14.dp)
    val look = if (enabled) tone else Tone.PLAIN
    Box(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.6f }
            .background(look.edge, shape)
            .clip(shape)
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = sink * 3.dp.toPx() }
                .padding(bottom = 3.dp)
                .background(Brush.verticalGradient(listOf(look.top, look.bottom)), shape)
                .heightIn(min = 45.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides look.text) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
            }
        }
    }
}

@Composable
fun Art(@DrawableRes res: Int, size: Dp, modifier: Modifier = Modifier) =
    Image(painterResource(res), null, modifier.size(size))

@Composable
fun Meter(progress: Float, modifier: Modifier = Modifier, color: Color = Haven.Leaf, content: @Composable BoxScope.() -> Unit = {}) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), label = "meter")
    Box(modifier.clip(RoundedCornerShape(50)).background(Color(0xFFD8CCAC)), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.85f), color)), RoundedCornerShape(50)))
        content()
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = Haven.InkSoft) =
    Text(text, modifier, color = color, style = MaterialTheme.typography.labelMedium)
