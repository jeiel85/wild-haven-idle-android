package com.jeiel85.wildhavenidle.renew

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.jeiel85.wildhavenidle.core.format.NumberFormatter
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.renew.ui.theme.Haven
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** 떠오르는 빛. 좌표는 모두 풍경 너비·높이에 대한 비율이다. */
private class Light(var x: Float, var y: Float, val golden: Boolean, val phase: Float, var vx: Float = 0f, var vy: Float = 0f) {
    var age = 0f
}

private class Pop(val x: Float, val y: Float, val text: String, val golden: Boolean) { var age = 0f }
private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Color) { var age = 0f }

/** 풍경 위에서 움직이는 모든 것. 저장하지 않고, 화면이 떠 있는 동안만 산다. */
@Stable
class SceneState(private val random: Random = Random.Default) {
    private val lights = ArrayList<Light>()
    private val pops = ArrayList<Pop>()
    private val sparks = ArrayList<Spark>()
    private val hops = HashMap<String, Float>()
    private val rested = HashMap<String, Float>()

    var time by mutableFloatStateOf(0f)
        private set
    var chain by mutableIntStateOf(0)
        private set
    private var chainLeft = 0f
    private var nextLight = 0.4f
    private var nextButterfly = 25f
    private var butterfly: Float? = null

    fun step(dt: Float) {
        time += dt
        if (chain > 0) { chainLeft -= dt; if (chainLeft <= 0f) chain = 0 }
        nextLight -= dt
        if (nextLight <= 0f) {
            nextLight = 0.7f + random.nextFloat() * 0.6f
            if (lights.size < MAX_LIGHTS) lights += Light(0.08f + random.nextFloat() * 0.84f, 0.46f + random.nextFloat() * 0.36f, random.nextFloat() < 0.05f, random.nextFloat() * 6f)
        }
        lights.forEach {
            it.age += dt
            it.x += (it.vx + sin(time * 0.9f + it.phase) * 0.012f) * dt
            it.y += (it.vy - 0.012f) * dt
            it.vx *= 1f - 2f * dt
            it.vy *= 1f - 2f * dt
        }
        lights.removeAll { it.age > LIGHT_LIFE }
        pops.forEach { it.age += dt }; pops.removeAll { it.age > 0.9f }
        sparks.forEach { it.age += dt; it.x += it.vx * dt; it.y += it.vy * dt; it.vy += 0.25f * dt }; sparks.removeAll { it.age > 0.7f }
        hops.entries.removeAll { time - it.value > 0.6f }
        val flying = butterfly
        if (flying != null) {
            butterfly = (flying + dt / 9f).takeIf { it < 1f }
        } else {
            nextButterfly -= dt
            if (nextButterfly <= 0f) { nextButterfly = 50f + random.nextFloat() * 40f; butterfly = 0f }
        }
    }

    private fun butterflyAt(progress: Float) = Offset(-0.08f + progress * 1.16f, 0.42f + sin(progress * 15f) * 0.07f + sin(progress * 41f) * 0.015f)

    fun touchButterfly(x: Float, y: Float, aspect: Float): Boolean {
        val at = butterfly?.let(::butterflyAt) ?: return false
        if (hypot(at.x - x, (at.y - y) * aspect) > 0.11f) return false
        butterfly = null
        burst(at.x, at.y, Haven.Gold, 26)
        return true
    }

    /** ([x], [y]) 둘레의 빛을 모은다. [collect]는 이어진 수와 금빛 여부를 받아 더해진 포인트를 돌려준다. */
    fun touchLights(x: Float, y: Float, aspect: Float, collect: (chain: Int, golden: Boolean) -> Double) {
        val caught = lights.filter { hypot(it.x - x, (it.y - y) * aspect) < 0.085f }
        caught.forEach {
            chain++
            chainLeft = CHAIN_SECONDS
            val points = collect(chain, it.golden)
            pops += Pop(it.x, it.y, "+" + NumberFormatter.points(points), it.golden)
            burst(it.x, it.y, if (it.golden) Haven.Gold else Haven.Light, if (it.golden) 18 else 7)
        }
        lights.removeAll(caught.toSet())
    }

    fun ready(animalId: String): Boolean = time - (rested[animalId] ?: -REST_SECONDS) >= REST_SECONDS
    fun hop(animalId: String): Float = hops[animalId]?.let { ((time - it) / 0.6f).coerceIn(0f, 1f) } ?: 0f

    /** 쉬던 동물을 건드리면 폴짝 뛰며 빛을 흩뿌린다. @return 빛을 내놓았으면 true */
    fun greet(animalId: String, x: Float, y: Float): Boolean {
        hops[animalId] = time
        if (!ready(animalId)) return false
        rested[animalId] = time
        repeat(4) { i -> lights += Light(x, y, random.nextFloat() < 0.08f, i.toFloat(), (i - 1.5f) * 0.16f, -0.22f - random.nextFloat() * 0.1f) }
        return true
    }

    private fun burst(x: Float, y: Float, color: Color, count: Int) = repeat(count) {
        val a = random.nextFloat() * 2f * PI.toFloat()
        val v = 0.08f + random.nextFloat() * 0.2f
        sparks += Spark(x, y, kotlin.math.cos(a) * v, sin(a) * v * 0.6f - 0.06f, color)
    }

    internal fun DrawScope.drawEverything(measurer: TextMeasurer, unit: Float) {
        // 햇살 속 꽃가루
        repeat(16) { i ->
            val x = ((i * 0.137f + time * (0.006f + i % 5 * 0.002f)) % 1f) * size.width
            val y = (0.2f + (i * 0.219f) % 0.6f + sin(time * 0.4f + i) * 0.02f) * size.height
            drawCircle(Color.White.copy(alpha = 0.28f + 0.2f * sin(time + i)), unit * (0.0025f + i % 3 * 0.001f), Offset(x, y))
        }
        lights.forEach { l ->
            val fade = (l.age / 0.4f).coerceAtMost(1f) * ((LIGHT_LIFE - l.age) / 1.2f).coerceIn(0f, 1f)
            val c = Offset(l.x * size.width, l.y * size.height)
            val r = unit * (if (l.golden) 0.036f else 0.027f) * (1f + 0.12f * sin(time * 3f + l.phase))
            // 밝은 풀밭과 하늘 위에서도 보이도록 따뜻한 빛무리를 두른다.
            val tint = if (l.golden) Haven.Gold else Color(0xFFFFD35E)
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.85f * fade), tint.copy(alpha = 0.25f * fade), Color.Transparent), c, r * 2.8f), r * 2.8f, c)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFEF2), Color(0xFFFFEDB0), tint), c, r * 0.75f), r * 0.75f, c, alpha = fade)
            if (l.golden) repeat(4) { k ->
                rotate(k * 90f + time * 40f, c) { drawLine(Color.White.copy(alpha = 0.8f * fade), c + Offset(0f, -r * 0.8f), c + Offset(0f, -r * 1.9f), unit * 0.004f) }
            }
        }
        sparks.forEach { s -> drawCircle(s.color.copy(alpha = 1f - s.age / 0.7f), unit * 0.007f * (1f - s.age), Offset(s.x * size.width, s.y * size.height)) }
        butterfly?.let { drawButterfly(butterflyAt(it), unit) }
        pops.forEach { p ->
            val a = 1f - p.age / 0.9f
            val style = TextStyle(
                color = (if (p.golden) Haven.Gold else Color.White).copy(alpha = (a * 2f).coerceAtMost(1f)),
                fontSize = if (p.golden) 22.sp else 16.sp, fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(Haven.Ink.copy(alpha = 0.8f * a), Offset(0f, 2f), 6f),
            )
            val laid = measurer.measure(p.text, style)
            val x = (p.x * size.width - laid.size.width / 2f).coerceIn(0f, (size.width - laid.size.width).coerceAtLeast(0f))
            drawText(laid, topLeft = Offset(x, p.y * size.height - unit * (0.06f + 0.1f * p.age)))
        }
    }

    private fun DrawScope.drawButterfly(at: Offset, unit: Float) {
        val c = Offset(at.x * size.width, at.y * size.height)
        val flap = 0.35f + 0.65f * abs(sin(time * 11f))
        val w = unit * 0.05f
        drawCircle(Brush.radialGradient(listOf(Haven.Gold.copy(alpha = 0.55f), Color.Transparent), c, w * 2.6f), w * 2.6f, c)
        listOf(-1f, 1f).forEach { side ->
            scale(side * flap, 1f, c) {
                val upper = Path().apply { moveTo(c.x, c.y); cubicTo(c.x + w * .3f, c.y - w * 1.3f, c.x + w * 1.5f, c.y - w * 1.2f, c.x + w * 1.15f, c.y - w * .2f); cubicTo(c.x + w * .9f, c.y + w * .15f, c.x + w * .3f, c.y + w * .1f, c.x, c.y) }
                val lower = Path().apply { moveTo(c.x, c.y); cubicTo(c.x + w * .7f, c.y + w * .05f, c.x + w * 1.05f, c.y + w * .6f, c.x + w * .6f, c.y + w * .95f); cubicTo(c.x + w * .3f, c.y + w, c.x + w * .1f, c.y + w * .5f, c.x, c.y) }
                drawPath(upper, Brush.radialGradient(listOf(Color(0xFFFFE9A8), Haven.Gold, Color(0xFFC9702A)), c, w * 1.7f))
                drawPath(lower, Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFE79A3C)), c, w * 1.1f))
                drawCircle(Color(0xFF6B3A1C), w * 0.09f, c + Offset(w * .85f, -w * .72f))
            }
        }
        drawLine(Color(0xFF4A2C1A), c - Offset(0f, w * .5f), c + Offset(0f, w * .5f), w * .16f)
    }

    companion object {
        const val MAX_LIGHTS = 9
        const val LIGHT_LIFE = 11f
        const val CHAIN_SECONDS = 1.8f
        /** 한 번 빛을 내놓은 동물이 다시 내놓기까지. */
        const val REST_SECONDS = 24f
    }
}

@Composable
fun HavenScene(
    habitat: Habitat,
    restoration: Float,
    wildlife: List<WildlifeSubject>,
    scene: SceneState,
    onCollect: (chain: Int, golden: Boolean) -> Double,
    onButterfly: () -> Unit,
    onGreet: () -> Unit,
    onAnimal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val here = remember(wildlife, habitat) {
        wildlife.filter { it.isDiscovered }.mapNotNull { w -> HavenArt.poses[w.id]?.takeIf { it.habitat == habitat }?.let { w to it } }
            // 먼 곳부터 그려 가까운 동물이 앞에 온다. 돌아간 동물은 먼발치에 있다.
            .sortedBy { (w, pose) -> if (w.currentStage == RecoveryStage.RETURNED_TO_WILD) FAR_Y else pose.y }
    }
    val images = here.associate { (w, pose) -> w.id to (ImageBitmap.imageResource(pose.art) to pose.rest?.let { ImageBitmap.imageResource(it) }) }
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val collect by rememberUpdatedState(onCollect)
    val animals by rememberUpdatedState(here)

    LaunchedEffect(scene) {
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L) scene.step(((now - last) / 1e9f).coerceIn(0f, 0.05f))
            last = now
        }
    }

    Box(
        modifier.testTag("scene").pointerInput(scene) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val aspect = size.height.toFloat() / size.width
                fun sweep(p: Offset) {
                    val x = p.x / size.width
                    val y = p.y / size.height
                    if (scene.touchButterfly(x, y, aspect)) onButterfly()
                    scene.touchLights(x, y, aspect) { chain, golden -> collect(chain, golden) }
                }
                val before = scene.chain
                sweep(down.position)
                var moved = scene.chain != before
                var last = down.position
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    // 빠르게 훑어도 사이의 빛을 놓치지 않도록 지나온 길을 나눠 살핀다.
                    val steps = ((change.position - last).getDistance() / (size.width * 0.06f)).toInt() + 1
                    for (i in 1..steps) sweep(last + (change.position - last) * (i / steps.toFloat()))
                    last = change.position
                }
                if (!moved) {
                    val hit = animals.lastOrNull { (w, pose) ->
                        val box = frameOf(w, pose, Size(size.width.toFloat(), size.height.toFloat()))
                        abs(down.position.x - box.x) < box.width * 0.55f && down.position.y in (box.y - box.width)..(box.y + box.width * 0.1f)
                    }
                    if (hit != null) {
                        val pose = hit.second
                        val away = hit.first.currentStage == RecoveryStage.RETURNED_TO_WILD
                        if (!away && scene.greet(hit.first.id, pose.x, pose.y - pose.width / aspect * 0.5f)) onGreet() else onAnimal(hit.first.id)
                    }
                }
            }
        },
    ) {
        // 가로 화면은 맨 아래 풀숲 대신 물가가 보이게 자른다.
        val crop = if (LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }) BiasAlignment(0f, 0.3f) else Alignment.BottomCenter
        val art = HavenArt.scenes(habitat)
        val step = restoration * (art.size - 1)
        art.forEachIndexed { i, res ->
            // 다음 풍경이 앞 풍경 위로 서서히 배어 나온다.
            val alpha = if (i == 0) 1f else (step - (i - 1)).coerceIn(0f, 1f)
            if (alpha > 0f && step < i + 1f) {
                Image(painterResource(res), null, Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }, contentScale = ContentScale.Crop, alignment = crop)
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val unit = sceneUnit(size)
            here.forEach { (w, pose) ->
                val (stand, rest) = images.getValue(w.id)
                drawAnimal(w, pose, stand, rest, scene)
            }
            with(scene) { drawEverything(measurer, unit) }
        }
    }
}

private const val FAR_Y = 0.475f

/** 동물과 빛의 크기를 재는 자. 가로 화면에서는 높이에 맞춰 키운다. */
private fun sceneUnit(size: Size): Float =
    if (size.width > size.height) size.height * 0.85f else minOf(size.width, size.height * 0.6f)

private class Frame(val x: Float, val y: Float, val width: Float)

private fun frameOf(w: WildlifeSubject, pose: Pose, size: Size): Frame {
    val unit = sceneUnit(size)
    return if (w.currentStage == RecoveryStage.RETURNED_TO_WILD) {
        Frame(pose.x * size.width, (FAR_Y + pose.y * 0.03f) * size.height, pose.width * unit * 0.42f)
    } else {
        Frame(pose.x * size.width, pose.y * size.height, pose.width * unit)
    }
}

private fun DrawScope.drawAnimal(w: WildlifeSubject, pose: Pose, stand: ImageBitmap, rest: ImageBitmap?, scene: SceneState) {
    val frame = frameOf(w, pose, size)
    val away = w.currentStage == RecoveryStage.RETURNED_TO_WILD
    val seed = pose.x * 37f + pose.y * 11f
    // 쉬는 그림이 있는 동물은 몇십 초마다 자세를 바꾼다.
    val image = if (rest != null && !away && ((scene.time + seed * 3f) / 21f).toInt() % 2 == 1) rest else stand
    val height = frame.width * image.height / image.width
    val breath = 1f + 0.012f * sin(scene.time * 1.7f + seed)
    val hop = sin(scene.hop(w.id) * PI.toFloat())
    val foot = Offset(frame.x, frame.y)

    drawOval(
        Brush.radialGradient(listOf(Haven.Ink.copy(alpha = 0.34f), Color.Transparent), foot, frame.width * 0.5f),
        foot - Offset(frame.width * 0.5f, frame.width * 0.09f), Size(frame.width, frame.width * 0.18f), alpha = 1f - 0.4f * hop,
    )
    translate(0f, -hop * frame.width * 0.2f) {
        scale(1f, breath, foot) {
            drawImage(
                image,
                dstOffset = IntOffset((foot.x - frame.width / 2f).toInt(), (foot.y - height + frame.width * 0.03f).toInt()),
                dstSize = IntSize(frame.width.toInt(), height.toInt()),
                alpha = if (away) 0.85f else 1f,
            )
        }
    }
    if (!away && scene.ready(w.id)) {
        // 빛을 품고 있다는 표시
        repeat(3) { i ->
            val p = (scene.time * 0.35f + i / 3f + seed) % 1f
            val c = foot + Offset((if (i % 2 == 0) -1f else 1f) * frame.width * (0.46f + 0.08f * sin(p * 6f + i)), -height * (0.1f + p * 0.95f))
            val a = sin(p * PI.toFloat())
            val r = frame.width * 0.045f
            drawCircle(Brush.radialGradient(listOf(Haven.Light.copy(alpha = a), Color.Transparent), c, r * 1.9f), r * 1.9f, c, blendMode = BlendMode.Screen)
            drawCircle(Color.White.copy(alpha = a), r * 0.35f, c)
        }
    }
}
