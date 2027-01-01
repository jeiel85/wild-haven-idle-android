package com.jeiel85.wildhavenidle.renew

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Families
import com.jeiel85.wildhavenidle.domain.haven.FieldNotes
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.HavenHomes
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.domain.haven.Sight
import com.jeiel85.wildhavenidle.domain.haven.Trails
import com.jeiel85.wildhavenidle.view.World
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.world.Act
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 아래에서 올라오는 판의 틀. 위쪽 절반에는 골짜기가 그대로 보인다. */
@Composable
internal fun Underlay(title: String, tag: String, onClose: () -> Unit, steady: Boolean = false, lead: (@Composable ColumnScope.() -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    val t = LocalTongue.current; val side = LocalSide.current; val most = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height * 0.60f).toDp() }.coerceAtLeast(290.dp)
    Shade(tag.hashCode(), (if (side) Modifier else if (steady) Modifier.height(most) else Modifier.heightIn(max = most)).testTag("sheet_$tag"), foot = false) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Txt(title, Modifier.weight(1f), size = 25.sp, voice = Voice.TITLE); Knob(t("닫기", "Close"), onClose, Modifier.testTag("close"), Tint.Lift, Glyph.close) }
        lead?.invoke(this)
        Column(Modifier.weight(1f, fill = steady || side).verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).padding(bottom = 20.dp, end = 2.dp), content = body)
    }
}

/** 고르는 잎 한 줄. */
@Composable
internal fun Picks(names: List<String>, chosen: Int, tag: String, modifier: Modifier = Modifier, onPick: (Int) -> Unit) = Row(modifier, Arrangement.spacedBy(6.dp)) {
    names.forEachIndexed { i, n ->
        val on = i == chosen
        Box(Modifier.clip(LeafShape).background(if (on) Tint.Leaf else Tint.Lift).clickable(role = Role.Tab) { onPick(i) }.semantics { selected = on }.padding(horizontal = 16.dp, vertical = 13.dp).testTag("${tag}_$i"), Alignment.Center) { Txt(n, size = 14.sp, color = if (on) Tint.Deep else Tint.Mist, voice = Voice.BOLD, lines = 1) }
    }
}

// ─── 돌봄 ───

@Composable
internal fun CareSheet(vm: HavenViewModel, state: GameState, now: Long, onSit: (String) -> Unit, onClose: () -> Unit) {
    val t = LocalTongue.current
    Underlay(t("돌봄", "Care"), "care", onClose) {
        val here = state.protectedAnimals.filter { it.returnedToWildAt == null }.sortedWith(compareByDescending<ProtectedAnimal> { it.recoveryStage >= Recovery.FULL }.thenBy { Recovery.wait(it, now) > 0 }.thenBy { Recovery.wait(it, now) })
        val news = state.protectedAnimals.filter { Families.next(state, it.animalId, HavenHomes.of(it.animalId), now)?.ready == true }
        news.forEach { a ->
            Resting(a.animalId, t("${t.nameOf(a.animalId)}에게서 소식이 왔어요", "News of the ${t.nameOf(a.animalId)}"), { onSit(a.animalId) }, { }) { LeafButton({ vm.welcomeNews(a.animalId) }, Modifier.testTag("news_${a.animalId}"), Tone.SEED) { Txt(t("보러 가기", "Go see"), color = it, voice = Voice.BOLD) } }
        }
        here.forEach { a ->
            Resting(a.animalId, t.nameOf(a.animalId), { onSit(a.animalId) }, { Branch(a.recoveryStage, ready = Recovery.ready(a, now)) }) { CareButton(vm, state, a, now) }
        }
        if (here.isEmpty() && news.isEmpty()) Txt(t("지금 보호구역에서 지내는 동물은 없어요. 흔적을 따라가면 새 동물을 만나요.", "No animals are staying in the haven now. Follow tracks to meet new ones."), Modifier.padding(vertical = 18.dp), color = Tint.Haze)
    }
}

@Composable
private fun Resting(id: String, title: String, onOpen: () -> Unit, under: @Composable () -> Unit, action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().hair().padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpen).testTag("sit_$id"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Vignette(faceOf(id), 62.dp); Column(Modifier.weight(1f)) { Txt(title, size = 17.sp, voice = Voice.BOLD); under() }
        }
        action()
    }
}

/** 지금 이 동물에게 할 수 있는 한 가지. */
@Composable
internal fun CareButton(vm: HavenViewModel, state: GameState, a: ProtectedAnimal, now: Long, modifier: Modifier = Modifier, wide: Boolean = false) {
    val t = LocalTongue.current; val id = a.animalId
    if (a.recoveryStage >= Recovery.FULL) { LeafButton({ vm.release(id) }, modifier.testTag("release_$id"), Tone.SEED) { Txt(if (wide) t("야생으로 돌려보내기", "Return to the wild") else t("돌려보내기", "Return"), size = if (wide) 17.sp else 15.sp, color = it, voice = Voice.BOLD, align = TextAlign.Center) }; return }
    val cost = state.careCost(a); val ready = Recovery.ready(a, now); val can = ready > 0 && state.carePoint >= cost
    LeafButton({ vm.support(id) }, modifier.testTag("care_$id"), enabled = can) { ink ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(if (ready == 0) t("쉬는 중", "Resting") else if (ready > 1) t("돌보기 · ${ready}번", "Care · $ready") else t("돌보기", "Care"), size = if (wide) 17.sp else 15.sp, color = ink, voice = Voice.BOLD, align = TextAlign.Center)
            Txt(if (ready == 0) t.span(Recovery.wait(a, now)) else t.cost(cost.toDouble()), size = 14.sp, color = ink, align = TextAlign.Center)
        }
    }
}

// ─── 곁에 있기 ───

/** 담은 순간의 사진이 놓이는 자리. 앱 안에만 있고 사진첩에는 가지 않는다. */
internal fun photoOf(files: File, sight: Sight) = File(files, "sights/${sight.id}.jpg")

@Composable
internal fun Photo(files: File, sight: Sight, modifier: Modifier, key: Any? = null) {
    val picture by produceState<ImageBitmap?>(null, sight.id, key) { value = withContext(Dispatchers.IO) { photoOf(files, sight).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path)?.asImageBitmap() } } }
    picture?.let { Image(it, null, modifier, contentScale = ContentScale.Crop) } ?: Image(androidx.compose.ui.res.painterResource(faceOf(sight.animalId)), null, modifier, contentScale = ContentScale.Crop)
}

/** 지나간 순간을 기록할 수 있는 시간(밀리초). */
private const val LINGER = 2_500L
/** 남은 탐사 시간이 이보다 길 때만 광고로 줄이기를 권한다. */
private const val WORTH_AN_AD = 90_000L

@Composable
internal fun Beside(vm: HavenViewModel, world: World, state: GameState, id: String, now: Long, files: File) {
    val t = LocalTongue.current; val a = state.protectedAnimals.first { it.animalId == id }; val wild = a.returnedToWildAt != null
    val act by remember(id) { derivedStateOf { world.glance?.takeIf { it.watched == id }?.act } }
    // 날갯짓처럼 짧은 순간도 누를 수 있게 단추는 잠시 더 머문다.
    val present = act?.let { FieldNotes.now(state, id, it.name.lowercase()) }; var late by remember(id) { mutableStateOf<Sight?>(null) }
    LaunchedEffect(present) { if (present != null) late = present else { kotlinx.coroutines.delay(LINGER); late = null } }
    val moment = present ?: late?.takeIf { it.id !in state.sights }; var flash by remember { mutableIntStateOf(0) }
    val side = LocalSide.current
    val snap: @Composable (Modifier) -> Unit = { m ->
        if (moment != null) LeafButton({ world.snap(photoOf(files, moment)) { flash++ }; vm.keepSight(moment) }, m.testTag("snap"), Tone.SEED) { ink -> androidx.compose.foundation.Canvas(Modifier.size(24.dp)) { Glyph.camera(this) }; Txt(t("이 순간 기록하기", "Note this moment"), color = ink, voice = Voice.BOLD) }
    }
    Column(horizontalAlignment = Alignment.End) {
        if (!side) snap(Modifier.padding(end = 18.dp, bottom = 10.dp))
        Shade(id.hashCode(), Modifier.testTag("beside"), top = 36.dp) {
          Column(if (side) Modifier.fillMaxHeight().verticalScroll(rememberScrollState()) else Modifier, Arrangement.spacedBy(8.dp, Alignment.Bottom)) {
            if (side) snap(Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt(t.nameOf(id), size = 26.sp, voice = Voice.TITLE)
                    val ready = Recovery.ready(a, now)
                    Txt(
                        when {
                            wild -> t("야생에서 지내요", "Living in the wild")
                            a.recoveryStage >= Recovery.FULL -> t("돌아갈 준비가 됐어요", "Ready to return")
                            ready > 0 -> t("회복 ${a.recoveryStage}단계 · 다 쉬었어요", "Stage ${a.recoveryStage} · rested")
                            else -> t("회복 ${a.recoveryStage}단계 · 곁에 있으면 열 배 빨리 쉬어요", "Stage ${a.recoveryStage} · rests 10x faster beside you")
                        },
                        size = 14.sp, color = Tint.Haze,
                    )
                }
            }
            if (!wild) { Branch(a.recoveryStage, ready = Recovery.ready(a, now)); CareButton(vm, state, a, now, Modifier.fillMaxWidth(), wide = true) } else WildNews(vm, state, id, now)
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(12.dp)) {
                FieldNotes.of(id).forEach { s ->
                    val kept = s.id in state.sights
                    Column(Modifier.weight(1f).testTag("sight_${s.act}"), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                        if (kept) Photo(files, s, Modifier.size(52.dp).clip(PebbleShape), flash) else Box(Modifier.size(52.dp).clip(PebbleShape).background(Tint.Lift), Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(20.dp)) { drawCircle(Tint.Haze, size.width * 0.34f, style = androidx.compose.ui.graphics.drawscope.Stroke(size.width * 0.09f)); drawCircle(Tint.Haze, size.width * 0.10f) } }
                        Txt(t(s.ko, s.en), size = 13.sp, color = if (kept) Tint.Mist else Tint.Haze, align = TextAlign.Center)
                    }
                }
            }
          }
        }
    }
    // 아직 담지 못한 순간은 기다리면 찾아온다.
    LaunchedEffect(id, state.sights) { val left = FieldNotes.of(id).filter { it.id !in state.sights }; var i = 0; while (left.isNotEmpty()) { kotlinx.coroutines.delay(if (i == 0) 9_000 else 16_000); world.invite(id, Act.valueOf(left[i % left.size].act.uppercase())); i++ } }
}

/** 돌아간 동물의 다음 소식까지 남은 일. */
@Composable
private fun WildNews(vm: HavenViewModel, state: GameState, id: String, now: Long) {
    val t = LocalTongue.current; val home = HavenHomes.of(id); val next = Families.next(state, id, home, now)
    when {
        next == null -> Txt(t("소식을 모두 받았어요. 골짜기에서 가족과 지내요.", "All its news has come. It lives in the valley with its family."), color = Tint.Mist)
        next.ready -> LeafButton({ vm.welcomeNews(id) }, Modifier.fillMaxWidth().testTag("news_$id"), Tone.SEED) { Txt(t("소식 듣기", "Hear the news"), size = 17.sp, color = it, voice = Voice.BOLD) }
        else -> {
            val need = Families.restorationNeeded(next.level); val part = HavenEconomy.restoration(state, home)
            if (next.waitMillis > 0) Txt(t("다음 소식까지 ${t.span(next.waitMillis)}", "Next news in ${t.span(next.waitMillis)}"))
            if (home.id !in state.unlockedHabitatIds) Txt(t("${home.title.with("을", "를")} 열면 소식이 와요", "News comes once the ${home.titleEn} is open"))
            else if (next.restorationShort) { Txt(t("${home.title.with("을", "를")} ${(need * 100).toInt()}%까지 가꾸면 소식이 와요 · 지금 ${(part * 100).toInt()}%", "News comes once the ${home.titleEn} is ${(need * 100).toInt()}% restored · now ${(part * 100).toInt()}%")); Flow(part / need, color = Tint.Water) }
        }
    }
}

// ─── 가꾸기 ───

@Composable
internal fun LandSheet(vm: HavenViewModel, world: World, state: GameState, onClose: () -> Unit) {
    val t = LocalTongue.current
    val first = remember { val x = world.glance?.x ?: 0f; if (x > 15.5f) 1 else if (x < -14.5f) 2 else 0 }
    var chosen by rememberSaveable { mutableIntStateOf(first) }; var times by rememberSaveable { mutableIntStateOf(0) }; val habitat = Habitat.entries[chosen]
    Underlay(t("가꾸기", "Restore"), "land", onClose, steady = true, {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), Arrangement.SpaceBetween) {
            Picks(Habitat.entries.map { t(it.title, it.titleEn) }, chosen, "habitat", Modifier.weight(1f, fill = false)) { chosen = it; world.glide(Outlooks.centerOf(Habitat.entries[it])) }
        }
    }) {
        if (habitat.id !in state.unlockedHabitatIds) { Closed(vm, state, habitat); return@Underlay }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Txt(t("되살아난 정도 ${(HavenEconomy.restoration(state, habitat) * 100).toInt()}%", "${(HavenEconomy.restoration(state, habitat) * 100).toInt()}% restored"), Modifier.weight(1f), size = 14.sp, color = Tint.Haze)
            Picks(listOf("×1", "×10", t("최대", "Max")), times, "times") { times = it }
        }
        Facility.entries.filter { it.habitat == habitat }.forEach { f -> Plot(vm, world, state, f, times) }
        if (habitat == Habitat.FOREST) Haven(vm, state)
    }
}

@Composable
private fun Closed(vm: HavenViewModel, state: GameState, habitat: Habitat) {
    val t = LocalTongue.current; val name = t(habitat.title, habitat.titleEn); val met = state.protectedAnimals.size
    Txt(t("안개에 덮여 있어요. 열면 새로운 구조 신호를 따라갈 수 있어요.", "Covered in mist. Open it to follow new rescue signals."), Modifier.padding(top = 10.dp, bottom = 12.dp))
    Txt(t("구조 동물 $met / ${habitat.openAnimals}마리", "Rescued animals $met / ${habitat.openAnimals}"), size = 14.sp, color = Tint.Haze); Flow(met / habitat.openAnimals.toFloat(), Modifier.padding(top = 6.dp, bottom = 12.dp))
    Txt(t("보호 포인트 ${t.points(state.carePoint)} / ${t.cost(habitat.openCost)}", "Care points ${t.points(state.carePoint)} / ${t.cost(habitat.openCost)}"), size = 14.sp, color = Tint.Haze); Flow((state.carePoint / habitat.openCost).toFloat(), Modifier.padding(top = 6.dp, bottom = 16.dp))
    LeafButton({ vm.openHabitat(habitat) }, Modifier.fillMaxWidth().testTag("open_${habitat.ordinal}"), Tone.SEED, met >= habitat.openAnimals && state.carePoint >= habitat.openCost) { Txt(t("$name 열기", "Open the $name"), size = 17.sp, color = it, voice = Voice.BOLD) }
}

@Composable
private fun Plot(vm: HavenViewModel, world: World, state: GameState, f: Facility, times: Int) {
    val t = LocalTongue.current; val level = state.facilities[f.id] ?: 0; val can = f.affordable(level, state.carePoint)
    val n = when (times) { 0 -> 1; 1 -> 10; else -> can.coerceAtLeast(1) }; val cost = f.cost(level, n); val next = Facility.nextMilestone(level)
    Row(Modifier.fillMaxWidth().hair().padding(vertical = 10.dp).testTag("plot_${f.id}"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Vignette(placeOf(f), 62.dp, Modifier.dim(level == 0))
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Txt("${t(f.title, f.titleEn)} $level", size = 17.sp, voice = Voice.BOLD)
            Txt(if (level == 0) t(f.effect, f.effectEn) else t("초당 +${t.rate(f.rate(level))}", "+${t.rate(f.rate(level))}/s"), size = 14.sp, color = Tint.Haze)
            if (next != null && level > 0) { Flow((level - Facility.previousMilestone(level)) / (next - Facility.previousMilestone(level)).toFloat(), Modifier.padding(top = 3.dp)); Txt(t("${next}레벨에 두 배", "Doubles at level $next"), size = 13.sp, color = Tint.Haze) }
        }
        LeafButton({ vm.upgrade(f, n); world.glide(Outlooks.placeOf(f)) }, Modifier.widthIn(min = 92.dp, max = 132.dp).testTag("build_${f.id}"), enabled = state.carePoint >= cost) { ink ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (n == 1) t("가꾸기", "Tend") else t("${n}번", "x$n"), size = 14.sp, color = ink, voice = Voice.BOLD, align = TextAlign.Center); Txt(t.cost(cost), size = 14.sp, color = ink, align = TextAlign.Center) }
        }
    }
}

/** 보호구역 전체를 정비한다. 자리를 비운 동안 모이는 시간이 늘어난다. */
@Composable
private fun Haven(vm: HavenViewModel, state: GameState) {
    val t = LocalTongue.current; val cost = BalanceCalculator.calculateSanctuaryUpgradeCost(state.sanctuaryLevel).toDouble()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("plot_haven"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Txt(t("보호구역 정비 ${state.sanctuaryLevel}", "Upkeep ${state.sanctuaryLevel}"), size = 17.sp, voice = Voice.BOLD)
            Txt(t("자리를 비운 동안 ${t.span(BalanceCalculator.offlineLimitMillis(state.sanctuaryLevel))}까지 모여요 · 다섯 번마다 20분 더", "Gathers for ${t.span(BalanceCalculator.offlineLimitMillis(state.sanctuaryLevel))} while away · 20m more every 5 levels"), size = 14.sp, color = Tint.Haze)
        }
        LeafButton(vm::upgradeSanctuary, Modifier.widthIn(min = 92.dp, max = 132.dp).testTag("build_haven"), enabled = state.carePoint >= cost) { ink -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(t("정비", "Tend"), size = 14.sp, color = ink, voice = Voice.BOLD); Txt(t.cost(cost), size = 14.sp, color = ink) } }
    }
}

// ─── 흔적 ───

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrailSheet(vm: HavenViewModel, state: GameState, now: Long, onClose: () -> Unit) {
    val t = LocalTongue.current; val open = Trails.open(state)
    Underlay(t("흔적", "Tracks"), "trails", onClose) {
        open.forEach { trail ->
            val out = state.expeditions.find { it.animalId == trail.animalId }; val found = state.traces[trail.animalId] ?: 0; val home = t(trail.habitat.title, trail.habitat.titleEn)
            Column(Modifier.fillMaxWidth().hair().padding(vertical = 12.dp).testTag("trail_${trail.animalId}"), Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Vignette(faceOf(trail.animalId), 72.dp, unmet = true)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                        Txt(t("${home}에서 온 구조 신호", "A rescue signal from the $home"), size = 17.sp, voice = Voice.BOLD)
                        Flow(found / trail.traces.toFloat(), color = Tint.Water); Txt(t("흔적 $found / ${trail.traces}", "Tracks $found / ${trail.traces}"), size = 14.sp, color = Tint.Haze)
                    }
                }
                when {
                    out == null -> FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) {
                        listOf(false to t("둘러보기", "Look around"), true to t("꼼꼼히 찾기", "Search closely")).forEach { (careful, name) ->
                            LeafButton({ vm.explore(trail.animalId, careful) }, Modifier.weight(1f).testTag("go_${trail.animalId}_$careful"), if (careful) Tone.LEAF else Tone.PLAIN) { ink ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(name, color = ink, voice = Voice.BOLD, align = TextAlign.Center); Txt(t("${t.span(Trails.seconds(trail, careful) * 1000L)} · 흔적 ${Trails.found(careful)}개", "${t.span(Trails.seconds(trail, careful) * 1000L)} · ${Trails.found(careful)} found"), size = 14.sp, color = ink, align = TextAlign.Center) }
                            }
                        }
                    }
                    now >= out.endsAt -> LeafButton({ vm.finishExpedition(trail.animalId) }, Modifier.fillMaxWidth().testTag("found_${trail.animalId}"), Tone.SEED) { Txt(t("찾은 흔적 보기", "See what was found"), size = 17.sp, color = it, voice = Voice.BOLD) }
                    else -> {
                        val all = Trails.seconds(trail, out.careful) * 1000f
                        Txt(t("찾고 있어요 · ${t.span(out.endsAt - now)}", "Searching · ${t.span(out.endsAt - now)}")); Flow(1f - (out.endsAt - now) / all)
                        // 광고보다 먼저 끝날 탐사에는 광고를 권하지 않는다.
                        if (LocalStore.current?.extras?.free == true || out.endsAt - now > WORTH_AN_AD) ExtraButton(t("남은 시간 절반으로", "Halve the time left"), "halve_${trail.animalId}") { vm.shortenExpedition(trail.animalId, now) }
                    }
                }
            }
        }
        val closed = Habitat.entries.firstOrNull { it.id !in state.unlockedHabitatIds }
        if (open.isEmpty()) Txt(if (closed == null) t("골짜기의 동물을 모두 만났어요.", "You have met every animal of the valley.") else t("${closed.title.with("을", "를")} 열면 새 신호가 잡혀요.", "Open the ${closed.titleEn} to hear new signals."), Modifier.padding(vertical = 18.dp), color = Tint.Haze)
    }
}
