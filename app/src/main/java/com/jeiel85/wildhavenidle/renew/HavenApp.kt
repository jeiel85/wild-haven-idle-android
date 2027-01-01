package com.jeiel85.wildhavenidle.renew

import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.dailybonus.DailyBonusRules
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Families
import com.jeiel85.wildhavenidle.domain.haven.Goals
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.HavenHomes
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.domain.haven.Trails
import com.jeiel85.wildhavenidle.view.World
import com.jeiel85.wildhavenidle.world.Happening
import com.jeiel85.wildhavenidle.world.Reel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

enum class Sheet { CARE, LAND, TRAILS, BOOK, SETTINGS }

/** 지금 할 수 있는 일의 수. 아래 단추의 표시가 이것을 쓴다. */
class Chores(state: GameState, now: Long) {
    val care = state.protectedAnimals.count { a ->
        a.returnedToWildAt == null && (a.recoveryStage >= Recovery.FULL || Recovery.ready(a, now) > 0 && state.carePoint >= state.careCost(a))
    }
    val news = state.protectedAnimals.count { Families.next(state, it.animalId, HavenHomes.of(it.animalId), now)?.ready == true }
    val land = Habitat.entries.count { it.id !in state.unlockedHabitatIds && state.carePoint >= it.openCost && state.protectedAnimals.size >= it.openAnimals }
    val trails = state.expeditions.count { now >= it.endsAt } + Trails.open(state).count { it.habitat !in Trails.busy(state) }
}

internal fun definitionOf(id: String) = AnimalDefinitions.mvpAnimals.first { it.id == id }
internal fun GameState.careCost(a: ProtectedAnimal): Long = BalanceCalculator.calculateRecoverySupportCost(BalanceCalculator.getRecoveryBaseCost(definitionOf(a.animalId), unlockedHabitatIds), a.recoveryStage)
internal fun Tongue.nameOf(id: String) = definitionOf(id).let { this(it.nameKo, it.nameEn) }

/** 놀이 화면 전체. 골짜기 위에 그늘진 글과 단추만 얹는다. */
@Composable
fun HavenApp(viewModel: HavenViewModel, world: World, start: Sheet? = null, beside: String? = null, page: String? = null) {
    val tongue = Tongue(LocalConfiguration.current.locales[0].language == "ko")
    CompositionLocalProvider(LocalTongue provides tongue) {
        val state by viewModel.state.collectAsStateWithLifecycle()
        BoxWithConstraints(Modifier.fillMaxSize().background(Tint.Deep)) {
            world.Picture(Modifier.fillMaxSize())
            CompositionLocalProvider(LocalSide provides (maxWidth > maxHeight && maxWidth >= 640.dp)) { state?.let { Haven(viewModel, world, it, start, beside, page) } }
            AnimatedVisibility(state == null || !world.ready, enter = fadeIn(tween(0)), exit = fadeOut(tween(900))) { Waking() }
        }
    }
}

/** 골짜기를 불러오는 동안의 첫 화면. 뒤에 이미 놓인 단추가 눌리거나 읽히지 않게 덮는다. */
@Composable
private fun Waking() {
    Column(Modifier.fillMaxSize().background(Tint.Deep).still().semantics(mergeDescendants = true) {}.testTag("waking").padding(32.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Txt("WILD HAVEN", size = 34.sp, voice = Voice.TITLE, align = TextAlign.Center)
        Txt(LocalTongue.current("물이 돌아오는 골짜기", "Where the water comes back"), color = Tint.Haze, align = TextAlign.Center)
        Txt("EL Studio", Modifier.padding(top = 28.dp), size = 13.sp, color = Tint.Haze)
    }
}

/** 떠오르는 숫자 하나. */
private class Rise(val x: Float, val y: Float, val text: String, val gold: Boolean) { var age by mutableFloatStateOf(0f) }

@Composable
private fun Haven(vm: HavenViewModel, world: World, state: GameState, start: Sheet?, startBeside: String?, page: String?) {
    val t = LocalTongue.current; val side = LocalSide.current; val audio = LocalAudio.current; val view = LocalView.current; val files = LocalContext.current.filesDir
    val pending by vm.pending.collectAsStateWithLifecycle(); val moments by vm.moments.collectAsStateWithLifecycle(); val flutter by vm.flutterUntil.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(vm.now()) }; LaunchedEffect(Unit) { while (true) { delay(500); now = vm.now() } }
    var sheet by remember { mutableStateOf(start) }; var beside by remember { mutableStateOf<String?>(null) }; var step by remember { mutableIntStateOf(-1) }; var note by remember { mutableStateOf<String?>(null) }
    val rises = remember { mutableStateListOf<Rise>() }; val moment = moments.firstOrNull(); val film = moment != null && moment !is Moment.Away
    val current by rememberUpdatedState(state)

    fun sitWith(id: String?) { beside = id; if (id != null) sheet = null; world.watch(id); vm.keepCompany(id?.takeIf { a -> current.protectedAnimals.any { it.animalId == a && it.returnedToWildAt == null } }) }
    fun rise(x: Float, y: Float, text: String, gold: Boolean) { if (rises.size > 24) rises.removeAt(0); rises += Rise(x, y, text, gold) }
    LaunchedEffect(Unit) { if (startBeside != null) sitWith(startBeside) }

    // 골짜기를 저장된 상태에 맞춘다.
    LaunchedEffect(state.protectedAnimals.map { Triple(it.animalId, it.recoveryStage, it.returnedToWildAt != null) }, state.facilities, state.sanctuaryLevel, state.unlockedHabitatIds, state.families, world) { world.sync(Outlooks.of(state), !world.ready) }
    SideEffect {
        val open = beside != null || sheet == Sheet.LAND || sheet == Sheet.CARE || sheet == Sheet.TRAILS
        world.cover = if (film) 0f else if (side) 0.16f else when { beside != null -> 0.40f; open -> 0.52f; else -> 0.10f }; world.aside = if (side && (open || film)) 0.44f else 0f
        world.calm = film || sheet == Sheet.BOOK || sheet == Sheet.SETTINGS; world.resting = sheet == Sheet.BOOK || sheet == Sheet.SETTINGS
        world.tell = { h ->
            when (h) {
                is Happening.Swept -> {
                    val v = vm.collectLight(h.chain, h.golden); rise(h.x, h.y, "+" + t.points(v), h.golden)
                    audio?.play(if (h.golden) Sfx.GOLD else Sfx.LIGHT, 0.55f, 0.84f + minOf(h.chain, 18) * 0.045f); if (h.golden) audio?.buzz(view, true)
                }
                is Happening.Wings -> { vm.catchFlutter(); audio?.play(Sfx.FLUTTER); audio?.buzz(view, true); note = t("금빛 나비 · ${HavenEconomy.FLUTTER_SECONDS}초 동안 생산 ${HavenEconomy.FLUTTER_MULTIPLIER.toInt()}배", "Golden butterfly · ${HavenEconomy.FLUTTER_MULTIPLIER.toInt()}x for ${HavenEconomy.FLUTTER_SECONDS}s") }
                is Happening.Touched -> if (current.protectedAnimals.any { it.animalId == h.id }) { audio?.play(Sfx.TAP, 0.7f); sitWith(h.id) }
                is Happening.Breeze -> audio?.play(Sfx.BREEZE, 0.5f)
                is Happening.Cue -> step = h.step
                is Happening.Ended -> { step = -1; val m = vm.moments.value.firstOrNull(); vm.dismissMoment(); if (m is Moment.Joined && vm.moments.value.isEmpty()) sitWith(m.animalId) }
            }
        }
    }
    // 차례가 된 연출을 튼다.
    LaunchedEffect(moment, world) {
        if (moment == null || moment is Moment.Away) return@LaunchedEffect
        sheet = null; beside = null; vm.keepCompany(null); note = null; step = -1
        // 화면이 골짜기의 말을 들을 준비를 마친 다음 장에 시작한다.
        withFrameNanos {}
        while (!world.ready) delay(50)
        world.sync(Outlooks.of(vm.state.value ?: return@LaunchedEffect), false)
        when (moment) {
            Moment.Intro -> world.play(Reel.INTRO); Moment.Welcome -> world.play(Reel.WELCOME); Moment.Finale -> { audio?.play(Sfx.MILESTONE); world.play(Reel.FINALE) }
            is Moment.Joined -> { audio?.play(Sfx.JOIN); world.play(Reel.RESCUE, moment.animalId) }
            is Moment.Released -> { audio?.play(Sfx.RELEASE); world.play(Reel.RELEASE, moment.animalId) }
            is Moment.Opened -> { audio?.play(Sfx.MILESTONE); world.play(Reel.OPEN, moment.habitat.id) }
            is Moment.News -> { audio?.play(Sfx.JOIN, 0.8f); world.play(Reel.FAMILY, moment.animalId) }
            is Moment.Away -> Unit
        }
    }
    LaunchedEffect(Unit) {
        vm.beats.collect { b ->
            when (b) {
                is Beat.Built -> { audio?.play(if (b.milestone) Sfx.MILESTONE else Sfx.BUILD); audio?.buzz(view, b.milestone); world.gust(); if (b.milestone) note = t("${b.facility.title} 생산이 두 배가 됐어요", "${b.facility.titleEn} now makes twice as much") }
                Beat.Supported -> { audio?.play(Sfx.SUPPORT); audio?.buzz(view) }
                Beat.SanctuaryBuilt -> { audio?.play(Sfx.BUILD); world.gust() }
                is Beat.TracesFound -> { audio?.play(Sfx.TRACE); note = t("흔적을 ${b.count}개 찾았어요", if (b.count == 1) "Found 1 track" else "Found ${b.count} tracks") }
                is Beat.GoalClaimed -> { audio?.play(Sfx.GOLD); note = t("목표 보상 +${t.points(b.reward)}", "Goal reward +${t.points(b.reward)}") }
                is Beat.DailyClaimed -> { audio?.play(Sfx.AWAY); note = t("오늘의 보호 활동 +${t.points(b.reward)}", "Today's rounds +${t.points(b.reward)}") }
                is Beat.AwayDoubled -> { audio?.play(Sfx.GOLD); note = "+${t.points(b.reward)}" }
                is Beat.SightKept -> { audio?.play(Sfx.SHUTTER); audio?.buzz(view); note = t("기록했어요 · ${b.sight.ko}", "Noted · ${b.sight.en}") }
            }
        }
    }
    // 눈이 머무는 곳의 소리를 들려준다.
    LaunchedEffect(audio) {
        while (audio != null) {
            delay(150); val g = world.glance ?: continue; val wide = Outlooks.of(current).grow; val life = com.jeiel85.wildhavenidle.world.Region.life(wide, g.x)
            audio.listen(life.coerceIn(0.12f, 1f) * (if (g.x < -24f) 1f else 0.6f), g.night, life.coerceIn(0.1f, 1f))
        }
    }
    LaunchedEffect(note) { if (note != null) { delay(2_600); note = null } }
    LaunchedEffect(rises.isNotEmpty()) { var last = 0L; while (rises.isNotEmpty()) withFrameNanos { f -> val dt = if (last == 0L) 0.016f else (f - last) / 1e9f; last = f; rises.forEach { it.age += dt }; rises.removeAll { it.age > RISE } } }
    BackHandler(sheet != null || beside != null) { if (sheet != null) sheet = null else sitWith(null) }

    Box(Modifier.fillMaxSize()) {
        Valley(world, Modifier.fillMaxSize())
        val chores = remember(state, now) { Chores(state, now) }
        if (!film && sheet != Sheet.BOOK && sheet != Sheet.SETTINGS) Marks(world, state, now)
        Rises(rises)
        AnimatedVisibility(!film && sheet != Sheet.BOOK && sheet != Sheet.SETTINGS, Modifier.align(Alignment.TopCenter), fadeIn(), fadeOut()) {
            Crown(state, state.carePoint + pending, if (now < flutter) flutter - now else 0L, now, beside != null, side && (sheet != null || beside != null || moment != null), { sheet = Sheet.SETTINGS }, { sitWith(null) }, vm::claimDaily)
        }
        val open = if (film || moment is Moment.Away) null else sheet
        val edge = if (side) Alignment.CenterEnd else Alignment.BottomCenter; val enter = (if (side) slideInHorizontally { it } else slideInVertically { it }) + fadeIn(); val leave = (if (side) slideOutHorizontally { it } else slideOutVertically { it }) + fadeOut()
        AnimatedVisibility(!film && moment == null && sheet == null && beside == null, Modifier.align(Alignment.BottomCenter), slideInVertically { it } + fadeIn(), slideOutVertically { it } + fadeOut()) {
            Dock(state, chores, now, vm::claimGoal) { audio?.play(Sfx.TAP, 0.6f); sheet = it }
        }
        AnimatedVisibility(!film && moment == null && beside != null && sheet == null, Modifier.align(edge), enter, leave) {
            val id = remember { mutableStateOf(beside ?: "") }; beside?.let { id.value = it }
            if (id.value.isNotEmpty() && state.protectedAnimals.any { it.animalId == id.value }) Beside(vm, world, state, id.value, now, files)
        }
        AnimatedVisibility(open == Sheet.CARE || open == Sheet.LAND || open == Sheet.TRAILS, Modifier.align(edge), enter, leave) {
            val last = remember { mutableStateOf(open ?: Sheet.CARE) }; if (open == Sheet.CARE || open == Sheet.LAND || open == Sheet.TRAILS) last.value = open
            when (last.value) {
                Sheet.LAND -> LandSheet(vm, world, state) { sheet = null }
                Sheet.TRAILS -> TrailSheet(vm, state, now) { sheet = null }
                else -> CareSheet(vm, state, now, { sitWith(it) }) { sheet = null }
            }
        }
        AnimatedVisibility(open == Sheet.BOOK, enter = fadeIn(), exit = fadeOut()) { Notebook(state, now, files, page, { sitWith(it) }) { sheet = null } }
        AnimatedVisibility(open == Sheet.SETTINGS, enter = fadeIn(), exit = fadeOut()) { Settings({ sheet = null; vm.reset() }) { sheet = null } }
        AnimatedVisibility(moment is Moment.Away, Modifier.align(edge), enter, leave) { (moment as? Moment.Away)?.let { Returned(vm, it, chores, state) } }
        if (film) FilmWords(moment!!, step, state, { world.skip() })
        AnimatedVisibility(note != null, Modifier.align(Alignment.TopCenter), fadeIn(), fadeOut()) { val last = remember { mutableStateOf("") }; note?.let { last.value = it }; Whisper(last.value) }
    }
}

private const val RISE = 1.15f

/** 손짓을 골짜기로 보낸다. 밀면 둘러보고, 벌리면 다가가고, 누르면 바람이 인다. */
@Composable
private fun Valley(world: World, modifier: Modifier) {
    val t = LocalTongue.current
    Box(modifier.testTag("valley").semantics { contentDescription = t("골짜기. 밀어서 둘러보고, 동물을 누르면 곁으로 가요", "The valley. Drag to look around, tap an animal to sit with it") }.pointerInput(world) {
        awaitEachGesture {
            val first = awaitFirstDown(); val w = size.width.toFloat(); val h = size.height.toFloat(); val speed = VelocityTracker(); speed.addPosition(first.uptimeMillis, first.position)
            var moved = false; var pinched = false; var far = Offset.Zero
            while (true) {
                val e = awaitPointerEvent(); val down = e.changes.filter { it.pressed }
                if (down.size > 1) { val z = e.calculateZoom(); pinched = true; if (z != 1f) world.pinch(z); e.changes.forEach { it.consume() }; continue }
                val c = e.changes.firstOrNull { it.id == first.id } ?: break
                if (!c.pressed) { if (!moved && !pinched && c.uptimeMillis - first.uptimeMillis < 350) world.tap(c.position.x / w, c.position.y / h) else if (moved && !pinched) { val v = speed.calculateVelocity(); world.release(v.x / w, v.y / h) }; break }
                if (c.positionChanged() && !pinched) {
                    val d = c.position - c.previousPosition; far += d; speed.addPosition(c.uptimeMillis, c.position)
                    if (moved || far.getDistance() > viewConfiguration.touchSlop) { moved = true; world.drag(d.x / w, d.y / h, c.position.x / w, c.position.y / h) }
                    c.consume()
                }
            }
        }
    })
}

/** 돌볼 수 있는 동물과 소식이 있는 동물 머리 위의 표시. */
@Composable
private fun Marks(world: World, state: GameState, now: Long) {
    val kinds = remember(state, now) {
        state.protectedAnimals.associate { a ->
            a.animalId to when {
                a.returnedToWildAt != null -> if (Families.next(state, a.animalId, HavenHomes.of(a.animalId), now)?.ready == true) 3 else 0
                a.recoveryStage >= Recovery.FULL -> 2
                Recovery.ready(a, now) > 0 && state.carePoint >= state.careCost(a) -> 1
                else -> 0
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val g = world.glance ?: return@Canvas; val beat = System.nanoTime() / 1_000_000 % 100_000 / 1000f
        for (m in g.marks) {
            if (m.id == g.watched) continue
            val k = kinds[m.id] ?: 0; if (k == 0) continue
            val c = Offset(m.x * size.width, m.y * size.height - 15.dp.toPx() - sin(beat * 2.4f + m.x * 9f) * 2.5.dp.toPx()); val r = 12.dp.toPx(); val color = if (k == 3) Tint.Water else Tint.Seed
            val drop = Path().apply { moveTo(c.x, c.y + r * 1.55f); cubicTo(c.x - r * 1.5f, c.y + r * 0.2f, c.x - r, c.y - r, c.x, c.y - r); cubicTo(c.x + r, c.y - r, c.x + r * 1.5f, c.y + r * 0.2f, c.x, c.y + r * 1.55f); close() }
            drawPath(drop, Tint.Deep.copy(alpha = 0.55f), style = Stroke(3.dp.toPx())); drawPath(drop, color)
            when (k) { 1 -> drawPath(Path().apply { moveTo(c.x - r * .42f, c.y + r * .35f); cubicTo(c.x - r * .5f, c.y - r * .55f, c.x + r * .1f, c.y - r * .6f, c.x + r * .5f, c.y - r * .5f); cubicTo(c.x + r * .55f, c.y + r * .2f, c.x + r * .05f, c.y + r * .6f, c.x - r * .42f, c.y + r * .35f); close() }, Tint.Deep); 2 -> { drawCircle(Tint.Deep, r * .5f, c); drawCircle(color, r * .2f, c) }; else -> for (i in -1..1) drawCircle(Tint.Deep, r * .15f, c + Offset(i * r * .42f, 0f)) }
        }
    }
}

@Composable
private fun Rises(list: List<Rise>) {
    val measure = rememberTextMeasurer(24); val family = remember { FontFamily(Font(R.font.title)) }
    Canvas(Modifier.fillMaxSize()) {
        list.forEach { r ->
            val k = r.age / RISE; val layout = measure.measure(r.text, TextStyle(color = if (r.gold) Tint.Seed else Tint.Mist, fontSize = if (r.gold) 24.sp else 17.sp, fontFamily = family, shadow = Shadow(Tint.Deep, Offset.Zero, 9f)), softWrap = false, maxLines = 1)
            val x = (r.x * size.width - layout.size.width / 2f).coerceIn(4f, (size.width - layout.size.width - 4f).coerceAtLeast(4f)); val at = Offset(x, r.y * size.height - layout.size.height - k * 54.dp.toPx())
            val a = (1f - (k - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f); drawText(layout, topLeft = at, alpha = a); drawText(layout, topLeft = at, alpha = a)
        }
    }
}

/** 위쪽 그늘: 보호 포인트와 초당 생산. */
@Composable
private fun Crown(state: GameState, points: Double, flutter: Long, now: Long, watching: Boolean, shaded: Boolean, onSettings: () -> Unit, onLeave: () -> Unit, onDaily: () -> Unit) {
    val t = LocalTongue.current; val rate = HavenEconomy.production(state)
    Box(Modifier.fillMaxWidth().canopy().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 40.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (watching) Knob(t("골짜기로 돌아가기", "Back to the valley"), onLeave, Modifier.padding(end = 10.dp).testTag("leave"), draw = Glyph.back)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}.testTag("points")) {
                Txt(t.points(points), size = 30.sp, voice = Voice.TITLE, lines = 1)
                Txt(
                    if (flutter > 0) t("초당 +${t.rate(rate * HavenEconomy.FLUTTER_MULTIPLIER)} · 나비 ${flutter / 1000 + 1}초", "+${t.rate(rate * HavenEconomy.FLUTTER_MULTIPLIER)}/s · butterfly ${flutter / 1000 + 1}s") else t("초당 +${t.rate(rate)}", "+${t.rate(rate)}/s"),
                    size = 14.sp, color = if (flutter > 0) Tint.Seed else Tint.Haze, lines = 1,
                )
            }
            // 오른쪽에서 판이 들어와 있으면 그 아래에 깔리는 단추는 치운다.
            if (!watching && !shaded && DailyBonusRules.isEligible(state.lastDailyBonusClaimedAtMillis, now) && state.lightsCollected >= 5)
                LeafButton(onDaily, Modifier.padding(end = 8.dp).widthIn(max = 170.dp).testTag("daily"), Tone.SEED) { Txt(t("오늘의 활동", "Today's rounds"), size = 14.sp, color = it, voice = Voice.BOLD, align = TextAlign.Center) }
            if (!watching && !shaded) Knob(t("설정", "Settings"), onSettings, Modifier.testTag("settings"), draw = Glyph.settings)
        }
    }
}

/** 아래쪽 그늘: 지금의 목표와 네 갈래 길. 눕힌 화면에서는 골짜기를 덜 가리게 한 줄로 늘어선다. */
@Composable
private fun Dock(state: GameState, chores: Chores, now: Long, onGoal: () -> Unit, open: (Sheet) -> Unit) {
    val flat = LocalSide.current
    Shade(3, top = if (flat) 26.dp else 32.dp, side = false, most = if (flat) 900.dp else 620.dp) {
        if (flat) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { GoalLine(state, Modifier.weight(1f), onGoal); Ways(state, chores, now, Modifier.weight(1.5f), open) }
        else { GoalLine(state, Modifier.padding(bottom = 10.dp), onGoal); Ways(state, chores, now, Modifier, open) }
    }
}

@Composable
private fun GoalLine(state: GameState, modifier: Modifier, onGoal: () -> Unit) {
    val t = LocalTongue.current; val g = Goals.current(state) ?: return Spacer(modifier.height(0.dp)); val met = g.isMet(state); val part = (g.progress(state) / g.target).toFloat()
    Row(modifier.fillMaxWidth().testTag("goal"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Txt(t(g.text, g.textEn), voice = Voice.BOLD, lines = 2); Flow(part, color = if (met) Tint.Seed else Tint.Leaf) }
        if (met) LeafButton(onGoal, Modifier.testTag("claim"), Tone.SEED) { Txt(t("받기", "Claim"), color = it, voice = Voice.BOLD) }
        else Txt("${t.points(minOf(g.progress(state), g.target))} / ${t.points(g.target)}", size = 14.sp, color = Tint.Haze)
    }
}

@Composable
private fun Ways(state: GameState, chores: Chores, now: Long, modifier: Modifier, open: (Sheet) -> Unit) = Row(modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
    val t = LocalTongue.current; val met = state.protectedAnimals; val next = met.filter { it.returnedToWildAt == null }.minByOrNull { Recovery.wait(it, now) }?.animalId ?: met.last().animalId
    val signal = Trails.open(state).firstOrNull()?.animalId; val build = Facility.entries.filter { it.habitat.id in state.unlockedHabitatIds }.maxByOrNull { (state.facilities[it.id] ?: 0) * 1000 + it.ordinal } ?: Facility.SHRUB
    Way(t("돌봄", "Care"), faceOf(next), chores.care + chores.news, "care", Modifier.weight(1f)) { open(Sheet.CARE) }
    Way(t("가꾸기", "Restore"), placeOf(build), chores.land, "land", Modifier.weight(1f)) { open(Sheet.LAND) }
    Way(t("흔적", "Tracks"), faceOf(signal ?: met.lastOrNull { it.animalId != next }?.animalId ?: next), if (signal == null) 0 else chores.trails, "trails", Modifier.weight(1f), unmet = signal != null) { open(Sheet.TRAILS) }
    Way(t("도감", "Field guide"), faceOf(met.firstOrNull { it.animalId != next }?.animalId ?: next), 0, "book", Modifier.weight(1f)) { open(Sheet.BOOK) }
}

@Composable
private fun Way(label: String, picture: Int, count: Int, tag: String, modifier: Modifier, unmet: Boolean = false, onClick: () -> Unit) {
    val touch = modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp).testTag("way_$tag")
    if (LocalSide.current) Row(touch, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Box { Vignette(picture, 46.dp, unmet = unmet); Badge(count) }
        Txt(label, size = 14.sp, voice = Voice.BOLD, lines = 2)
    } else Column(touch, Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
        Box { Vignette(picture, 58.dp, unmet = unmet); Badge(count) }
        Txt(label, size = 14.sp, voice = Voice.BOLD, align = TextAlign.Center, lines = 2)
    }
}

/** 잠깐 스쳐 가는 한 줄. */
@Composable
private fun BoxScope.Whisper(text: String) {
    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).padding(top = 92.dp, start = 24.dp, end = 24.dp).widthIn(max = 420.dp).background(Tint.Deep.copy(alpha = 0.90f), LeafShape).padding(horizontal = 22.dp, vertical = 11.dp).testTag("note")) { Txt(text, voice = Voice.BOLD, align = TextAlign.Center) }
}

/** 다녀온 동안 모인 것과 기다리는 일. */
@Composable
private fun Returned(vm: HavenViewModel, away: Moment.Away, chores: Chores, state: GameState) {
    val t = LocalTongue.current; val audio = LocalAudio.current; LaunchedEffect(Unit) { audio?.play(Sfx.AWAY) }
    Shade(5, Modifier.testTag("away"), top = 44.dp) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val limit = BalanceCalculator.offlineLimitMillis(state.sanctuaryLevel)
        Txt(t("${t.span(away.millis)} 만에 돌아왔어요", "Back after ${t.span(away.millis)}"), color = Tint.Haze)
        Txt("+${t.points(away.points)}", size = 40.sp, color = Tint.Seed, voice = Voice.TITLE)
        if (away.millis > limit) Txt(t("자리를 비운 동안은 ${t.span(limit)}까지 모여요", "Points gather for up to ${t.span(limit)} while away"), size = 14.sp, color = Tint.Haze)
        val waits = listOfNotNull(
            if (chores.care > 0) t("돌볼 수 있는 동물 ${chores.care}마리", if (chores.care == 1) "1 animal ready for care" else "${chores.care} animals ready for care") else null,
            if (chores.news > 0) t("야생에서 온 소식 ${chores.news}개", if (chores.news == 1) "1 piece of news from the wild" else "${chores.news} pieces of news from the wild") else null,
            if (state.expeditions.any { vm.now() >= it.endsAt }) t("찾아 놓은 흔적", "Tracks waiting to be seen") else null,
        )
        waits.forEach { Txt("·  $it", Modifier.padding(top = 2.dp), voice = Voice.BOLD) }
        LeafButton(vm::dismissMoment, Modifier.padding(top = 12.dp).fillMaxWidth().testTag("away_ok")) { Txt(t("받기", "Collect"), color = it, voice = Voice.BOLD, size = 17.sp) }
        ExtraButton(t("한 번 더 받기", "Collect once more"), "away_double") { vm.doubleAway() }
    } }
}

/** 연출 위에 얹는 글. */
@Composable
private fun BoxScope.FilmWords(moment: Moment, step: Int, state: GameState, onSkip: () -> Unit) {
    val t = LocalTongue.current; val ended = when (moment) { Moment.Intro -> 7; Moment.Welcome -> 2; is Moment.Joined -> 2; is Moment.Released -> 9; is Moment.Opened -> 4; is Moment.News -> 0; Moment.Finale -> 3; is Moment.Away -> 0 }
    AnimatedVisibility(step >= ended, Modifier.align(if (LocalSide.current) Alignment.CenterEnd else Alignment.BottomCenter), fadeIn(tween(700)), fadeOut()) {
        Shade(11, Modifier.testTag("film"), top = 42.dp) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val name = when (moment) { is Moment.Joined -> moment.animalId; is Moment.Released -> moment.animalId; is Moment.News -> moment.animalId; else -> null }?.let { definitionOf(it) }
            @Composable fun Small(x: String) = Txt(x, color = Tint.Seed, voice = Voice.BOLD)
            @Composable fun Big(x: String) = Txt(x, size = 34.sp, voice = Voice.TITLE)
            @Composable fun More(x: String) = Txt(x, size = 16.sp, color = Tint.Haze)
            when (moment) {
                Moment.Intro -> { Big(t("와일드 헤이븐", "Wild Haven")); More(t("불이 지나가고 물이 마른 골짜기예요. 다친 멧토끼 한 마리가 남아 있어요.", "A valley the fire went through and the water left. One hurt hare is still here.")) }
                Moment.Welcome -> { Small(t("새로워진 보호구역", "Your haven, made new")); Big(t("골짜기가 살아났어요", "The valley has come alive")); More(t("모은 포인트와 가꾼 곳, 만난 동물이 그대로 있어요. 밀어서 둘러보고, 동물을 누르면 곁에 앉을 수 있어요.", "Your points, places and animals are all here. Drag to look around, and tap an animal to sit with it.")) }
                is Moment.Joined -> { Small(t("구조했어요", "Rescued")); Big(t(name!!.nameKo, name.nameEn)); More(t(name.descriptionKo, name.descriptionEn)) }
                is Moment.Released -> { Small(t("야생으로", "Back to the wild")); Big(t(name!!.nameKo.with("이", "가") + " 돌아갔어요", "The ${name.nameEn} is home")); More(t("보호구역 전체 생산 ${HavenEconomy.RETURN_BONUS}배", "The whole haven makes ${HavenEconomy.RETURN_BONUS}x as much")) }
                is Moment.News -> {
                    Small(t("야생에서 온 소식", "News from the wild"))
                    Big(when (moment.level) { 1 -> t(name!!.nameKo.with("이", "가") + " 잘 지내요", "The ${name.nameEn} is doing well"); 2 -> t("짝을 만났어요", "It has found a mate"); else -> t("새끼가 태어났어요", "A young one was born") })
                    More(t("보호구역 전체 생산 ${Families.FAMILY_BONUS}배", "The whole haven makes ${Families.FAMILY_BONUS}x as much"))
                }
                is Moment.Opened -> { Small(t("새 서식지", "A new habitat")); Big(t(moment.habitat.title.with("이", "가") + " 열렸어요", "The ${moment.habitat.titleEn} is open")); More(t("새 구조 신호가 잡혀요. 마른 땅을 가꾸면 물이 돌아와요.", "New rescue signals are coming in. Restore the dry land and the water returns.")) }
                Moment.Finale -> { Small(t("열일곱 마리 모두 야생으로", "All seventeen are home")); Big(t("골짜기가 제 모습을 찾았어요", "The valley is itself again")); More(t("모은 씨앗 ${t.points(state.lightsCollected.toDouble())}개, 관찰 기록 ${state.sights.size}개. 돌아간 동물의 소식은 계속 와요.", "${t.points(state.lightsCollected.toDouble())} seeds gathered, ${state.sights.size} field notes. News from the wild keeps coming.")) }
                is Moment.Away -> Unit
            }
            LeafButton(onSkip, Modifier.padding(top = 12.dp).fillMaxWidth().testTag("film_ok")) { Txt(if (moment == Moment.Intro) t("시작하기", "Begin") else if (moment is Moment.Joined) t("곁으로 가기", "Sit with it") else t("계속", "Continue"), size = 17.sp, color = it, voice = Voice.BOLD) }
        } }
    }
    if (step in 0 until ended) Box(Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(12.dp).clickable(role = Role.Button, onClick = onSkip).background(Tint.Deep.copy(alpha = 0.80f), LeafShape).padding(horizontal = 18.dp, vertical = 13.dp).testTag("film_skip")) { Txt(t("건너뛰기", "Skip"), size = 14.sp) }
}
