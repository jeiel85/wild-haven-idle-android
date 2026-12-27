package com.jeiel85.wildhavenidle.renew

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.core.format.NumberFormatter
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.dailybonus.DailyBonusRules
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Goals
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.renew.ui.theme.Haven
import com.jeiel85.wildhavenidle.shop.LocalStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

enum class Panel(val title: String, val icon: Int) {
    TEND("가꾸기", R.drawable.wh_icon_basket),
    ANIMALS("동물", R.drawable.wh_icon_notebook),
    TRAILS("구조 신호", R.drawable.wh_icon_binoculars),
    SETTINGS("설정", R.drawable.wh_icon_settings),
}

@Composable
fun HavenApp(viewModel: HavenViewModel, scene: SceneState = remember { SceneState() }) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    if (state == null) { Box(Modifier.fillMaxSize().background(Haven.PaperDeep)); return }
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val moments by viewModel.moments.collectAsStateWithLifecycle()
    val flutterUntil by viewModel.flutterUntil.collectAsStateWithLifecycle()
    val audio = LocalAudio.current
    val view = LocalView.current

    var habitat by rememberSaveable { mutableStateOf(Habitat.FOREST) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    if (habitat.id !in state.unlockedHabitatIds) habitat = Habitat.FOREST

    val points = state.carePoint + pending
    val wildlife = remember(state.protectedAnimals) { DomainMapping.buildWildlifeList(state) }
    val rate = remember(state.protectedAnimals, state.facilities, state.sanctuaryLevel) { HavenEconomy.production(state) }

    fun open(target: Panel?) { panel = if (panel == target) null else target; audio?.play(Sfx.TAP, 0.6f) }

    LaunchedEffect(viewModel) {
        viewModel.beats.collect { beat ->
            when (beat) {
                is Beat.Built -> {
                    audio?.play(if (beat.milestone) Sfx.MILESTONE else Sfx.BUILD, 0.8f)
                    audio?.buzz(view, beat.milestone)
                    if (beat.milestone) toast = "${beat.facility.title} 생산 2배"
                }
                Beat.SanctuaryBuilt -> audio?.play(Sfx.BUILD, 0.8f)
                Beat.Supported -> { audio?.play(Sfx.SUPPORT, 0.8f); audio?.buzz(view) }
                is Beat.TracesFound -> { audio?.play(Sfx.TRACE); toast = "흔적 ${beat.count}개를 찾았습니다" }
                is Beat.GoalClaimed -> { audio?.play(Sfx.MILESTONE); toast = "목표 달성 +${NumberFormatter.points(beat.reward)}" }
                is Beat.AwayDoubled -> { audio?.play(Sfx.MILESTONE); toast = "한 번 더 +${NumberFormatter.points(beat.reward)}" }
                is Beat.DailyClaimed -> { audio?.play(Sfx.MILESTONE); toast = "오늘의 바구니 +${NumberFormatter.points(beat.reward)}" }
            }
        }
    }
    LaunchedEffect(toast) { if (toast != null) { delay(2_200); toast = null } }
    BackHandler(panel != null) { panel = null }

    BoxWithConstraints(Modifier.fillMaxSize().background(Haven.PaperDeep)) {
        val wide = maxWidth > maxHeight
        val panelHeight = maxHeight * 0.56f

        Crossfade(habitat, Modifier.fillMaxSize(), tween(700), label = "habitat") { shown ->
            HavenScene(
                shown, HavenEconomy.restoration(state, shown), wildlife, scene,
                onCollect = { chain, golden ->
                    audio?.play(if (golden) Sfx.GOLD else Sfx.LIGHT, 0.7f, 1f + min(chain - 1, 12) * 0.06f)
                    audio?.buzz(view, golden)
                    viewModel.collectLight(chain, golden)
                },
                onButterfly = { viewModel.catchFlutter(); audio?.play(Sfx.FLUTTER); audio?.buzz(view, true) },
                onGreet = { audio?.play(Sfx.SUPPORT, 0.5f, 1.25f) },
                onAnimal = { selected = it; panel = Panel.ANIMALS; audio?.play(Sfx.TAP, 0.6f) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxWidth().height(190.dp).background(Brush.verticalGradient(listOf(Haven.Paper.copy(alpha = 0.75f), Color.Transparent))))

        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TopBar(points, rate, flutterUntil, viewModel::now) { open(Panel.SETTINGS) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GoalChip(state, Modifier.weight(1f)) { viewModel.claimGoal() }
                    if (DailyBonusRules.isEligible(state.lastDailyBonusClaimedAtMillis, viewModel.now())) {
                        Box(
                            Modifier.size(52.dp).paper(16.dp).clickable { viewModel.claimDaily() }.semantics { contentDescription = "오늘의 바구니 받기" }.testTag("daily"),
                            contentAlignment = Alignment.Center,
                        ) { Art(R.drawable.wh_icon_flowers, 42.dp) }
                    }
                }
                if (state.unlockedHabitatIds.size > 1) HabitatTabs(state, habitat) { habitat = it; audio?.play(Sfx.TAP, 0.6f) }
            }
            ChainCounter(scene, Modifier.align(Alignment.CenterEnd).padding(end = 18.dp))
            if (state.lightsCollected < 5 && panel == null && moments.isEmpty()) {
                Text(
                    "떠다니는 빛을 손가락으로 훑어 모으세요",
                    Modifier.align(Alignment.Center).padding(bottom = 60.dp).background(Haven.Ink.copy(alpha = 0.72f), RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 10.dp),
                    color = Color.White, style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        val shape = if (wide) RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp) else RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        AnimatedVisibility(
            panel != null,
            Modifier.align(if (wide) Alignment.CenterEnd else Alignment.BottomCenter),
            enter = (if (wide) slideInHorizontally { it } else slideInVertically { it }) + fadeIn(),
            exit = (if (wide) slideOutHorizontally { it } else slideOutVertically { it }) + fadeOut(),
        ) {
            // 닫히는 동안에도 마지막 내용을 그대로 보여 준다.
            var last by remember { mutableStateOf(panel ?: Panel.TEND) }
            panel?.let { last = it }
            Column(
                (if (wide) Modifier.width(400.dp).fillMaxHeight() else Modifier.widthIn(max = 620.dp).fillMaxWidth().height(panelHeight + 84.dp))
                    .clip(shape).background(Haven.Paper).border(1.dp, Haven.Line, shape)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .then(if (wide) Modifier.safeDrawingPadding() else Modifier.navigationBarsPadding().padding(bottom = 76.dp)),
            ) {
                Box(Modifier.fillMaxWidth().height(24.dp).clickable(onClickLabel = "닫기") { panel = null }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(44.dp, 4.dp).background(Haven.Line, RoundedCornerShape(50)))
                }
                when (last) {
                    Panel.TEND -> TendPanel(state, habitat, points, viewModel::upgrade, viewModel::upgradeSanctuary)
                    Panel.ANIMALS -> AnimalsPanel(wildlife, state.traces, points, selected, { selected = it }, viewModel::support) { panel = null; viewModel.release(it) }
                    Panel.TRAILS -> TrailsPanel(state, points, viewModel::now, viewModel::explore, viewModel::shortenExpedition, viewModel::finishExpedition) { panel = null; viewModel.openHabitat(it) }
                    Panel.SETTINGS -> SettingsPanel { panel = null; habitat = Habitat.FOREST; viewModel.reset() }
                }
            }
        }

        BottomBar(state, panel, wildlife, viewModel.now(), Modifier.align(if (wide) Alignment.BottomStart else Alignment.BottomCenter).navigationBarsPadding().padding(10.dp)) { open(it) }

        AnimatedVisibility(toast != null, Modifier.align(Alignment.Center).padding(bottom = 220.dp), enter = fadeIn() + slideInVertically { it }, exit = fadeOut()) {
            var last by remember { mutableStateOf("") }
            toast?.let { last = it }
            Text(last, Modifier.background(Haven.MossDeep.copy(alpha = 0.94f), RoundedCornerShape(50)).padding(horizontal = 22.dp, vertical = 12.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }

        moments.firstOrNull()?.let { moment ->
            LaunchedEffect(moment) {
                if (moment is Moment.Opened) habitat = moment.habitat
                audio?.play(when (moment) { is Moment.Away -> Sfx.AWAY; is Moment.Released -> Sfx.RELEASE; else -> Sfx.JOIN })
                audio?.buzz(view, true)
            }
            MomentView(moment, wildlife, viewModel::doubleAway, viewModel::dismissMoment)
        }
    }
}

@Composable
private fun TopBar(points: Double, rate: Double, flutterUntil: Long, now: () -> Long, onSettings: () -> Unit) {
    val target by rememberUpdatedState(points)
    var shown by remember { mutableDoubleStateOf(points) }
    var left by remember { mutableDoubleStateOf(0.0) }
    val until by rememberUpdatedState(flutterUntil)
    LaunchedEffect(Unit) {
        while (true) withFrameNanos {
            // 숫자가 뚝뚝 끊기지 않고 굴러 오르게 한다.
            val gap = target - shown
            shown = if (abs(gap) < 0.5) target else shown + gap * 0.14
            left = ((until - now()) / 1_000.0).coerceAtLeast(0.0)
        }
    }
    val boost = if (left > 0) HavenEconomy.FLUTTER_MULTIPLIER else 1.0
    Row(Modifier.fillMaxWidth().paper(20.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Art(R.drawable.wh_icon_care, 42.dp)
        Column(Modifier.weight(1f)) {
            Text(NumberFormatter.points(shown), Modifier.testTag("points"), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
            Label(
                "초당 +${NumberFormatter.rate(rate * boost)}" + if (left > 0) " · 나비 ×5 ${left.toInt() + 1}초" else "",
                color = if (left > 0) Haven.Ochre else Haven.Moss,
            )
        }
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onSettings).semantics { contentDescription = "설정" }.testTag("settings"), contentAlignment = Alignment.Center) {
            Art(R.drawable.wh_icon_settings, 34.dp)
        }
    }
}

@Composable
private fun GoalChip(state: GameState, modifier: Modifier, onClaim: () -> Unit) {
    val goal = Goals.current(state)
    if (goal == null) { Spacer(modifier); return }
    val met = goal.isMet(state)
    val value = goal.progress(state)
    Row(
        modifier.height(52.dp).paper(16.dp).then(if (met) Modifier.background(Haven.Gold.copy(alpha = 0.55f)) else Modifier)
            .clickable(enabled = met, onClick = onClaim).padding(horizontal = 10.dp).testTag("goal"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Art(R.drawable.wh_icon_acorn, 32.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(goal.text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (!met) Meter((value / goal.target).toFloat(), Modifier.fillMaxWidth().height(7.dp), Haven.Gold)
        }
        Text(if (met) "받기" else "${value.toLong()}/${goal.target.toLong()}", color = if (met) Haven.Ink else Haven.InkSoft, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun HabitatTabs(state: GameState, current: Habitat, onSelect: (Habitat) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Habitat.entries.filter { it.id in state.unlockedHabitatIds }.forEach { h ->
            val on = h == current
            Row(
                Modifier.height(44.dp).clip(RoundedCornerShape(50)).background(if (on) Haven.Moss else Haven.Paper.copy(alpha = 0.92f))
                    .border(1.dp, if (on) Haven.MossDeep else Haven.Line, RoundedCornerShape(50)).clickable { onSelect(h) }.padding(start = 8.dp, end = 14.dp).testTag("habitat_${h.id}"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Art(HavenArt.icon(h), 26.dp)
                Text(h.title, color = if (on) Color.White else Haven.Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ChainCounter(scene: SceneState, modifier: Modifier) {
    val chain = scene.chain
    if (chain < 3) return
    val pop = remember { Animatable(1f) }
    LaunchedEffect(chain) { pop.snapTo(1.3f); pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy)) }
    Column(modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }, horizontalAlignment = Alignment.End) {
        val shadow = Shadow(Haven.Ink, Offset(0f, 3f), 10f)
        Text("$chain", color = Haven.Gold, style = MaterialTheme.typography.displaySmall.copy(shadow = shadow))
        Text("이어 모으기 ×%.1f".format(HavenEconomy.chainMultiplier(chain)), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(shadow = shadow))
    }
}

@Composable
private fun BottomBar(state: GameState, open: Panel?, wildlife: List<WildlifeSubject>, now: Long, modifier: Modifier, onOpen: (Panel) -> Unit) {
    Row(modifier.widthIn(max = 460.dp).fillMaxWidth().paper(24.dp, 8.dp).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(Panel.TEND, Panel.ANIMALS, Panel.TRAILS).forEach { p ->
            val on = open == p
            val dot = when (p) {
                Panel.ANIMALS -> wildlife.any { it.currentStage == RecoveryStage.READY_TO_RETURN }
                Panel.TRAILS -> state.expedition?.let { now >= it.endsAt } ?: false
                else -> false
            }
            Box(
                Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(18.dp)).background(if (on) Color(0xFFDDE8C6) else Color.Transparent)
                    .clickable { onOpen(p) }.testTag("nav_${p.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Art(p.icon, 36.dp)
                    Text(p.title, color = if (on) Haven.MossDeep else Haven.Ink, style = MaterialTheme.typography.labelMedium)
                }
                if (dot) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(12.dp).background(Haven.Gold, RoundedCornerShape(50)).border(1.dp, Haven.Ochre, RoundedCornerShape(50)))
            }
        }
    }
}

@Composable
private fun MomentView(moment: Moment, wildlife: List<WildlifeSubject>, onDouble: () -> Unit, onClose: () -> Unit) {
    val rise = remember(moment) { Animatable(0f) }
    val walk = remember(moment) { Animatable(0f) }
    LaunchedEffect(moment) {
        launch { rise.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        if (moment is Moment.Released) { delay(500); walk.animateTo(1f, tween(3_200, easing = FastOutSlowInEasing)) }
    }
    fun animal(id: String) = wildlife.firstOrNull { it.id == id }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = rise.value }.background(Haven.Ink.copy(alpha = 0.72f)).clickable(remember { MutableInteractionSource() }, null) {}.testTag("moment"),
        contentAlignment = Alignment.Center,
    ) {
        if (moment is Moment.Released) {
            Image(painterResource(HavenArt.scenes(HavenArt.poses.getValue(moment.animalId).habitat).last()), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Haven.Light.copy(alpha = 0.35f), Color.Transparent, Haven.Ink.copy(alpha = 0.8f)))))
            // 앞에서 뒤로 걸어 들어가며 작아진다.
            animal(moment.animalId)?.let {
                AnimalArt(it.copy(isDiscovered = true), 230.dp, Modifier.graphicsLayer {
                    val s = 1f - 0.72f * walk.value
                    scaleX = s; scaleY = s
                    translationY = (170.dp * (1f - walk.value) - 20.dp).toPx() + -abs(kotlin.math.sin(walk.value * 22f)) * 8.dp.toPx() * s
                    alpha = 1f - 0.35f * walk.value
                })
            }
        } else {
            Rays(rise.value)
        }
        Column(
            Modifier.then(if (moment is Moment.Released) Modifier.align(Alignment.BottomCenter) else Modifier).safeDrawingPadding().padding(22.dp).widthIn(max = 380.dp).fillMaxWidth()
                .graphicsLayer { translationY = (1f - rise.value) * 60.dp.toPx() }.paper(26.dp, 12.dp).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (moment) {
                is Moment.Away -> {
                    Art(R.drawable.wh_icon_night, 110.dp)
                    Text("${clockText(moment.millis / 1_000)} 만에 돌아왔습니다", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text("+${NumberFormatter.points(moment.points)}", color = Haven.Moss, style = MaterialTheme.typography.displaySmall)
                    Label("자리를 비운 동안 최대 8시간까지 쌓입니다")
                }
                is Moment.Joined -> animal(moment.animalId)?.let {
                    Label("새로 구조한 동물", color = Haven.Ochre)
                    AnimalArt(it.copy(isDiscovered = true), 190.dp)
                    Text(it.name, style = MaterialTheme.typography.displaySmall)
                    Text(it.rescueStory, color = Haven.InkSoft, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
                is Moment.Released -> {
                    val name = AnimalDefinitions.mvpAnimals.first { it.id == moment.animalId }.nameKo
                    Text(name, style = MaterialTheme.typography.displaySmall)
                    Text("야생으로 돌아갔습니다", style = MaterialTheme.typography.titleMedium)
                    Text("전체 생산 ×${HavenEconomy.RETURN_BONUS}", color = Haven.Ochre, style = MaterialTheme.typography.titleLarge)
                }
                is Moment.Opened -> {
                    Image(painterResource(HavenArt.scenes(moment.habitat).first()), null, Modifier.fillMaxWidth().height(220.dp).clip(CardShape), contentScale = ContentScale.Crop)
                    Text("${moment.habitat.title} 서식지", style = MaterialTheme.typography.displaySmall)
                    Text("새 시설과 새 구조 신호가 열렸습니다", color = Haven.InkSoft, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (moment is Moment.Away) ExtraButton("한 번 더 받기", "extra_away", onDouble)
            HavenButton(onClose, Modifier.fillMaxWidth().testTag("moment_close"), Tone.GOLD) { Text(if (moment is Moment.Away) "받기" else "확인") }
        }
    }
}

@Composable
private fun Rays(progress: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val c = center
        val r = size.maxDimension
        drawCircle(Brush.radialGradient(listOf(Haven.Light.copy(alpha = 0.75f * progress), Haven.Gold.copy(alpha = 0.18f * progress), Color.Transparent), c, r * 0.55f), r * 0.55f, c)
    }
}
