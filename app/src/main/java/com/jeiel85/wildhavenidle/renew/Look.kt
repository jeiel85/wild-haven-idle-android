package com.jeiel85.wildhavenidle.renew

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.core.format.NumberFormatter
import com.jeiel85.wildhavenidle.domain.haven.Facility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 나뭇가지 그늘에서 골짜기를 내다보는 빛깔. 글은 언제나 그늘 위에 놓는다. */
object Tint {
    val Deep = Color(0xFF0A1711)
    val Shade = Color(0xFF12241A)
    val Lift = Color(0xFF213B2B)
    val Mist = Color(0xFFF2F7E9)
    val Haze = Color(0xFFC2D3BC)
    val Seed = Color(0xFFFFD36B)
    val Leaf = Color(0xFF9BDB6E)
    val Water = Color(0xFF9ADCF0)
    val Blossom = Color(0xFFFFB3CF)
    val Ember = Color(0xFFFFB08A)
}

/** 화면에 쓰는 말. 한국어가 아니면 영어로 보여 준다. */
class Tongue(val korean: Boolean) {
    operator fun invoke(ko: String, en: String) = if (korean) ko else en
    fun points(v: Double) = NumberFormatter.points(v, korean)
    fun cost(v: Double) = NumberFormatter.cost(v, korean)
    fun rate(v: Double) = NumberFormatter.rate(v, korean)
    /** 남은 시간. 큰 단위 둘까지만 적는다. */
    fun span(millis: Long): String {
        val s = (millis + 999) / 1000; val d = s / 86_400; val h = s / 3600 % 24; val m = s / 60 % 60
        return if (korean) when { d > 0 -> if (h > 0) "${d}일 ${h}시간" else "${d}일"; h > 0 -> if (m > 0) "${h}시간 ${m}분" else "${h}시간"; m > 0 -> if (m < 10 && s % 60 > 0) "${m}분 ${s % 60}초" else "${m}분"; else -> "${s}초" }
        else when { d > 0 -> if (h > 0) "${d}d ${h}h" else "${d}d"; h > 0 -> if (m > 0) "${h}h ${m}m" else "${h}h"; m > 0 -> if (m < 10 && s % 60 > 0) "${m}m ${s % 60}s" else "${m}m"; else -> "${s}s" }
    }
}
val LocalTongue = staticCompositionLocalOf { Tongue(true) }

/** 받침에 맞는 조사를 붙인다. */
fun String.with(afterConsonant: String, afterVowel: String): String {
    val c = lastOrNull() ?: return this
    return this + if (c in '가'..'힣' && (c - '가') % 28 != 0) afterConsonant else afterVowel
}

private val Title = FontFamily(Font(R.font.title))
private val Body = FontFamily(Font(R.font.text, FontWeight.Medium), Font(R.font.text_bold, FontWeight.Bold))

/** 대비를 재는 시험이 글의 빛깔과 크기를 읽는 자리. */
val TextInk = SemanticsPropertyKey<Pair<Color, Float>>("TextInk")
/** 시험에서 글만 감춘 화면을 찍어 바탕을 잰다. */
val LocalHideText = staticCompositionLocalOf { false }

enum class Voice { TITLE, BOLD, BODY }

@Composable
fun Txt(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 15.sp, color: Color = Tint.Mist, voice: Voice = Voice.BODY,
    align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE,
) {
    val hide = LocalHideText.current
    BasicText(
        text, modifier.semantics { this[TextInk] = color to size.value }, maxLines = lines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = if (hide) Color.Transparent else color, fontSize = size, textAlign = align, lineHeight = if (voice == Voice.TITLE) 1.22.em else 1.42.em,
            fontFamily = if (voice == Voice.TITLE) Title else Body, fontWeight = if (voice == Voice.BOLD) FontWeight.Bold else if (voice == Voice.BODY) FontWeight.Medium else FontWeight.Normal,
            lineBreak = WHOLE_WORDS, fontFeatureSettings = "tnum",
        ),
    )
}

/** 낱말 가운데에서 줄을 바꾸지 않는다. */
private val WHOLE_WORDS = LineBreak(LineBreak.Strategy.HighQuality, LineBreak.Strictness.Strict, LineBreak.WordBreak.Phrase)

/** 잎사귀 모양. 마주 보는 두 모서리만 뾰족하다. */
val LeafShape: Shape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 16, bottomEndPercent = 50, bottomStartPercent = 16)
/** 물가에서 닳은 조약돌. */
val PebbleShape: Shape = GenericShape { s, _ ->
    val n = 120; val w = s.width / 2; val h = s.height / 2
    for (i in 0..n) {
        val a = i * 2 * PI.toFloat() / n; val k = 1f + 0.035f * sin(a * 2 + 0.7f) + 0.02f * cos(a * 3)
        fun p(c: Float) = (if (c < 0) -1 else 1) * Math.pow(kotlin.math.abs(c).toDouble(), 0.62).toFloat()
        val x = w + w * p(cos(a)) * k * 0.955f; val y = h + h * p(sin(a)) * k * 0.955f; if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun DrawScope.leaf(at: Offset, length: Float, angle: Float, color: Color) = rotate(angle, at) { translate(at.x, at.y) { drawPath(leafPath(length), color) } }
private fun leafPath(l: Float) = Path().apply { moveTo(0f, 0f); cubicTo(l * 0.18f, -l * 0.34f, l * 0.66f, -l * 0.36f, l, 0f); cubicTo(l * 0.66f, l * 0.30f, l * 0.20f, l * 0.30f, 0f, 0f); close() }

/** 줄지어 선 잎을 한 모양으로 잇는다. */
private fun leaves(r: Random, wide: Float, root: Float, step: Float, low: Float, high: Float, spread: Float) = Path().also { all ->
    var x = -step
    while (x < wide + step) {
        val one = leafPath(low + (high - low) * r.nextFloat()); one.transform(Matrix().apply { translate(x, root); rotateZ(-90f + (r.nextFloat() - 0.5f) * spread) }); all.addPath(one); x += step * (0.65f + r.nextFloat() * 0.7f)
    }
}

/** 아래에서 올라오는 그늘. 윗가장자리([side]면 왼쪽 가장자리)는 겹겹이 선 잎과 풀줄기다. [edge]만큼이 잎의 자리다. */
fun Modifier.understory(edge: Dp = 30.dp, seed: Int = 3, side: Boolean = false): Modifier = drawWithCache {
    val wide = if (side) size.height else size.width; val tall = if (side) size.width else size.height
    val e = edge.toPx(); val r = Random(seed); val back = leaves(r, wide, e * 1.10f, e * 0.40f, e * 0.75f, e * 1.22f, 84f); val front = leaves(r, wide, e * 1.18f, e * 0.34f, e * 0.42f, e * 0.86f, 120f)
    val stems = Path(); val heads = Path()
    repeat((wide / (e * 1.7f)).toInt()) { i ->
        val x = (i + r.nextFloat()) * e * 1.7f; val lean = (r.nextFloat() - 0.5f) * e * 0.8f; val top = -e * (0.05f + r.nextFloat() * 0.38f)
        stems.moveTo(x, e * 1.1f); stems.quadraticTo(x + lean * 0.2f, e * 0.45f, x + lean, top)
        for (k in 0..3) { val q = k * e * 0.085f; heads.addOval(Rect(Offset(x + lean * (1f - k * 0.05f) + (if (k % 2 == 0) 1 else -1) * e * 0.035f, top + q), e * 0.042f)) }
    }
    // 잎의 뿌리를 덮는 물결진 둔덕. 잎과 둔덕과 그늘이 한 빛깔이라 이음매가 없다.
    val ground = Path().apply { moveTo(0f, tall); lineTo(0f, e); var x = 0f; while (x < wide) { val w = e * (1.1f + r.nextFloat()); quadraticTo(x + w / 2, e * (0.62f + r.nextFloat() * 0.3f), x + w, e); x += w }; lineTo(wide + e * 3, tall); close() }
    val fill = Brush.verticalGradient(0f to Color(0xFF10241A), 0.45f to Tint.Deep, 1f to Color(0xFF07110C), startY = 0f, endY = tall.coerceAtLeast(1f)); val line = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round)
    onDrawBehind {
        // 옆에서 들어오는 판은 같은 그림을 눕혀 왼쪽 가장자리로 쓴다.
        withTransform({ if (side) { scale(-1f, 1f, Offset.Zero); rotate(90f, Offset.Zero) }; clipRect(0f, -e, wide, tall) }) {
            drawPath(stems, Color(0xFF29513A), style = line); drawPath(heads, Color(0xFF3B6B4B)); drawPath(back, Color(0xFF1D3D2B)); drawPath(front, fill); drawPath(ground, fill)
        }
    }
}

/** 판 아래의 골짜기가 손짓을 받지 않게 한다. */
fun Modifier.still(): Modifier = pointerInput(Unit) {}

/** 가로로 눕힌 화면인가. 그때 판은 아래가 아니라 오른쪽에서 들어온다. */
val LocalSide = staticCompositionLocalOf { false }

/** 그늘진 판. 세워 든 화면에서는 아래에서, 눕힌 화면에서는 오른쪽에서 들어온다. */
@Composable
fun Shade(seed: Int, modifier: Modifier = Modifier, top: Dp = 34.dp, side: Boolean = LocalSide.current, foot: Boolean = true, most: Dp = 620.dp, content: @Composable ColumnScope.() -> Unit) {
    if (side) Column(
        modifier.width(430.dp).fillMaxHeight().understory(seed = seed, side = true).still().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)).padding(start = 46.dp, end = 18.dp, top = 12.dp, bottom = 10.dp),
        Arrangement.Bottom, content = content,
    ) else Box(modifier.fillMaxWidth().understory(seed = seed).still().windowInsetsPadding(WindowInsets.safeDrawing.only(if (foot) WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal else WindowInsetsSides.Horizontal)), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = most).fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = top, bottom = if (foot) 12.dp else 0.dp), content = content)
    }
}

/** 위에서 드리운 그늘. 아래로 갈수록 옅어지고, 두 귀퉁이에 잔가지가 늘어진다. */
fun Modifier.canopy(seed: Int = 8): Modifier = drawWithCache {
    val u = 15.dp.toPx(); val r = Random(seed); val h = size.height
    val fade = Brush.verticalGradient(0f to Tint.Deep.copy(alpha = 0.92f), 0.60f to Tint.Deep.copy(alpha = 0.78f), 0.80f to Tint.Deep.copy(alpha = 0.58f), 0.97f to Color.Transparent, 1f to Color.Transparent)
    val twig = Path(); val leaf = Path()
    for (side in 0..1) for (b in 0..1) {
        val dir = if (side == 0) 1f else -1f; val x0 = if (side == 0) 0f else size.width; val y0 = h * (0.34f + b * 0.24f); val far = u * (4.4f - b * 1.5f + r.nextFloat()); val drop = h * (0.26f + r.nextFloat() * 0.10f)
        twig.moveTo(x0, y0); twig.quadraticTo(x0 + dir * far * 0.55f, y0 + drop * 0.15f, x0 + dir * far, y0 + drop)
        for (i in 1..9) {
            val k = i / 9f; val x = x0 + dir * far * (1.1f * k * (1 - k) + k * k); val y = y0 + drop * (0.3f * k * (1 - k) + k * k); val one = leafPath(u * (1.25f - k * 0.45f)); val down = (if (i % 2 == 0) 1f else -1f) * (38f + r.nextFloat() * 22f)
            one.transform(Matrix().apply { translate(x, y); rotateZ((if (side == 0) 28f + 30f * k else 152f - 30f * k) + down) }); leaf.addPath(one)
        }
    }
    onDrawBehind { drawPath(leaf, Color(0xFF0E2117).copy(alpha = 0.90f)); drawPath(twig, Color(0xFF0E2117), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        // 그러데이션의 맨 끝 줄은 기기에 따라 첫 빛깔과 섞여 가로줄이 된다. 끝에 닿기 전에 멈춘다.
        drawRect(fade, size = Size(size.width, h * 0.985f)) }
}

enum class Tone { SEED, LEAF, PLAIN }

/** 잎사귀 단추. 누를 수 없을 때도 글은 또렷하다. */
@Composable
fun LeafButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.LEAF, enabled: Boolean = true, pad: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
    content: @Composable RowScope.(Color) -> Unit,
) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState()
    val fill = when { !enabled -> Tint.Lift; tone == Tone.SEED -> Tint.Seed; tone == Tone.LEAF -> Tint.Leaf; else -> Color(0xFF2C4D38) }
    val ink = when { !enabled -> Tint.Haze; tone == Tone.PLAIN -> Tint.Mist; else -> Tint.Deep }
    Row(
        modifier.scale(if (pressed && enabled) 0.96f else 1f).clip(LeafShape).background(fill).clickable(touch, null, enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp).padding(pad),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) { content(ink) }
}

/** 그늘 위의 둥근 그림 단추. */
@Composable
fun Knob(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, fill: Color = Tint.Deep.copy(alpha = 0.72f), draw: DrawScope.() -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).background(fill).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, Alignment.Center) { Canvas(Modifier.size(22.dp)) { draw() } }
}

object Glyph {
    private fun DrawScope.pen(w: Float = 0.105f) = Stroke(size.width * w, cap = StrokeCap.Round)
    val close: DrawScope.() -> Unit = { val a = size.width * 0.2f; val b = size.width * 0.8f; drawLine(Tint.Mist, Offset(a, a), Offset(b, b), size.width * 0.11f, StrokeCap.Round); drawLine(Tint.Mist, Offset(b, a), Offset(a, b), size.width * 0.11f, StrokeCap.Round) }
    val back: DrawScope.() -> Unit = { val s = size.width; drawPath(Path().apply { moveTo(s * 0.62f, s * 0.18f); lineTo(s * 0.30f, s * 0.5f); lineTo(s * 0.62f, s * 0.82f) }, Tint.Mist, style = pen()) }
    val settings: DrawScope.() -> Unit = {
        val s = size.width; for (i in 0..2) { val y = s * (0.22f + i * 0.28f); drawLine(Tint.Mist, Offset(s * 0.1f, y), Offset(s * 0.9f, y), s * 0.085f, StrokeCap.Round); drawCircle(Tint.Seed, s * 0.13f, Offset(s * (if (i == 1) 0.66f else 0.32f), y)) }
    }
    val camera: DrawScope.() -> Unit = {
        val s = size.width; drawRoundRect(Tint.Deep, Offset(s * 0.06f, s * 0.26f), Size(s * 0.88f, s * 0.6f), androidx.compose.ui.geometry.CornerRadius(s * 0.14f)); drawRoundRect(Tint.Deep, Offset(s * 0.32f, s * 0.14f), Size(s * 0.36f, s * 0.2f), androidx.compose.ui.geometry.CornerRadius(s * 0.06f))
        drawCircle(Tint.Seed, s * 0.19f, Offset(s * 0.5f, s * 0.56f)); drawCircle(Tint.Deep, s * 0.10f, Offset(s * 0.5f, s * 0.56f))
    }
}

fun faceOf(animalId: String): Int = when (animalId) {
    "rabbit_001" -> R.drawable.face_rabbit; "fox_001" -> R.drawable.face_fox; "deer_001" -> R.drawable.face_deer; "owl_001" -> R.drawable.face_owl; "lynx_001" -> R.drawable.face_lynx
    "hedgehog_001" -> R.drawable.face_hedgehog; "squirrel_001" -> R.drawable.face_squirrel; "raccoondog_001" -> R.drawable.face_raccoondog; "mandarin_001" -> R.drawable.face_mandarin
    "otter_001" -> R.drawable.face_otter; "kingfisher_001" -> R.drawable.face_kingfisher; "heron_001" -> R.drawable.face_heron; "waterdeer_001" -> R.drawable.face_waterdeer
    "crane_001" -> R.drawable.face_crane; "marten_001" -> R.drawable.face_marten; "goral_001" -> R.drawable.face_goral; "bear_001" -> R.drawable.face_bear
    else -> error("얼굴 그림이 없는 동물: $animalId")
}
fun placeOf(f: Facility): Int = when (f) {
    Facility.SHRUB -> R.drawable.place_shrub; Facility.PATH -> R.drawable.place_path; Facility.CLINIC -> R.drawable.place_clinic; Facility.REED -> R.drawable.place_reed; Facility.WATERWAY -> R.drawable.place_waterway
    Facility.HIDE -> R.drawable.place_hide; Facility.AZALEA -> R.drawable.place_azalea; Facility.CASCADE -> R.drawable.place_cascade; Facility.RIDGE -> R.drawable.place_ridge
}

/** 아직 만나지 못한 동물은 밤처럼 어둡게만 보인다. */
internal val UnmetFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(.10f, .12f, .04f, 0f, 6f, .10f, .16f, .05f, 0f, 14f, .08f, .13f, .05f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)))

@Composable
fun Vignette(picture: Int, size: Dp, modifier: Modifier = Modifier, unmet: Boolean = false, shape: Shape = PebbleShape) =
    Image(painterResource(picture), null, modifier.size(size).clip(shape), contentScale = ContentScale.Crop, colorFilter = if (unmet) UnmetFilter else null)

/** 회복 단계만큼 잎이 돋은 가지. */
@Composable
fun Branch(stage: Int, modifier: Modifier = Modifier, full: Int = 20, ready: Int = 0) {
    val t = LocalTongue.current
    Canvas(modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = t("회복 $full 단계 가운데 $stage", "Recovery stage $stage of $full") }) {
        val w = size.width; val h = size.height; val l = minOf(w / full * 1.5f, h * 0.52f)
        fun y(x: Float) = h * 0.52f + sin(x / w * PI.toFloat() * 1.6f) * h * 0.07f
        val stem = Path().apply { moveTo(0f, y(0f)); for (i in 1..24) { val x = w * i / 24f; lineTo(x, y(x)) } }; drawPath(stem, Color(0xFF6B5A3E), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0 until full) {
            val x = w * (i + 0.35f) / full; val up = i % 2 == 0; val on = i < stage; val soon = !on && i < stage + ready
            val color = if (on) androidx.compose.ui.graphics.lerp(Color(0xFF7CC65A), Tint.Seed, (i / full.toFloat()).let { it * it }) else if (soon) Tint.Mist.copy(alpha = 0.55f) else Color(0xFF3A5243)
            leaf(Offset(x, y(x)), l * (if (on) 1f else 0.78f), if (up) -52f else 46f, color)
        }
    }
}

/** 가는 물줄기처럼 차오르는 막대. */
@Composable
fun Flow(part: Float, modifier: Modifier = Modifier, color: Color = Tint.Leaf) = Canvas(modifier.fillMaxWidth().height(6.dp)) {
    val r = size.height / 2; drawLine(Color(0xFF35503F), Offset(r, r), Offset(size.width - r, r), size.height, StrokeCap.Round)
    val k = part.coerceIn(0f, 1f); if (k > 0.004f) drawLine(color, Offset(r, r), Offset(r + (size.width - 2 * r) * k, r), size.height, StrokeCap.Round)
}

/** 새로 할 일이 있다는 표시. */
@Composable
fun BoxScope.Badge(count: Int) { if (count > 0) Box(Modifier.align(Alignment.TopEnd).defaultMinSize(22.dp, 22.dp).clip(RoundedCornerShape(11.dp)).background(Tint.Seed).padding(horizontal = 6.dp), Alignment.Center) { Txt("$count", size = 13.sp, color = Tint.Deep, voice = Voice.BOLD) } }

fun Modifier.dim(on: Boolean) = if (on) alpha(0.5f) else this
fun Modifier.hair() = drawBehind { drawLine(Color(0xFF2A4434), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
