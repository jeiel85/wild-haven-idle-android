package com.jeiel85.wildhavenidle.renew

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeiel85.wildhavenidle.BuildConfig
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.core.format.NumberFormatter
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.Trail
import com.jeiel85.wildhavenidle.domain.haven.Trails
import com.jeiel85.wildhavenidle.renew.ui.theme.Haven
import kotlinx.coroutines.delay

fun clockText(seconds: Long): String = when {
    seconds >= 3_600 -> "${seconds / 3_600}시간 ${seconds % 3_600 / 60}분"
    seconds >= 60 -> "${seconds / 60}분 ${seconds % 60}초"
    else -> "${seconds}초"
}

@Composable
private fun PriceTag(cost: Double) {
    Art(R.drawable.wh_icon_care, 20.dp)
    Text(NumberFormatter.cost(cost), maxLines = 1)
}

// ---------------------------------------------------------------- 가꾸기

@Composable
fun TendPanel(state: GameState, habitat: Habitat, points: Double, onUpgrade: (Facility, Int) -> Unit, onSanctuary: () -> Unit) {
    var bulk by rememberSaveable { mutableIntStateOf(1) }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${habitat.title} 가꾸기", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            listOf(1 to "1", 10 to "10", 0 to "최대").forEach { (n, label) ->
                val on = bulk == n
                Text(
                    label,
                    Modifier.clip(RoundedCornerShape(50)).background(if (on) Haven.Moss else Haven.PaperDeep).clickable { bulk = n }.padding(horizontal = 14.dp, vertical = 9.dp).testTag("bulk_$n"),
                    color = if (on) Color.White else Haven.InkSoft, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Facility.entries.filter { it.habitat == habitat }) { facility ->
                FacilityRow(state, facility, points, bulk, onUpgrade)
            }
            if (habitat == Habitat.FOREST) item {
                val cost = BalanceCalculator.calculateSanctuaryUpgradeCost(state.sanctuaryLevel).toDouble()
                Row(Modifier.fillMaxWidth().paper().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Art(R.drawable.wh_icon_gate, 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text("보호구역 울타리", style = MaterialTheme.typography.titleMedium)
                        Label("레벨 ${state.sanctuaryLevel} · 초당 +${state.sanctuaryLevel}")
                    }
                    HavenButton(onSanctuary, Modifier.width(112.dp).testTag("upgrade_sanctuary"), enabled = points >= cost) { PriceTag(cost) }
                }
            }
        }
    }
}

@Composable
private fun FacilityRow(state: GameState, facility: Facility, points: Double, bulk: Int, onUpgrade: (Facility, Int) -> Unit) {
    val level = state.facilities[facility.id] ?: 0
    val count = if (bulk == 0) facility.affordable(level, points).coerceAtLeast(1) else bulk
    val cost = facility.cost(level, count)
    // 배수까지 모두 셈한, 실제로 늘어날 초당 생산.
    val gain = remember(state, count) {
        HavenEconomy.production(state.copy(facilities = state.facilities + (facility.id to level + count))) - HavenEconomy.production(state)
    }
    val next = Facility.nextMilestone(level)
    val from = Facility.previousMilestone(level)
    Row(Modifier.fillMaxWidth().paper().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Art(HavenArt.icon(facility), 58.dp)
            Text(
                "$level", Modifier.background(Haven.MossDeep, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 1.dp),
                color = Color.White, style = MaterialTheme.typography.labelMedium,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(facility.title, style = MaterialTheme.typography.titleMedium)
            Label("초당 +${NumberFormatter.rate(gain)}", color = Haven.Moss)
            if (next != null) {
                Meter((level - from) / (next - from).toFloat(), Modifier.fillMaxWidth().height(7.dp), Haven.Gold)
                Text("${next}레벨에 2배", maxLines = 1, color = Haven.InkSoft, style = MaterialTheme.typography.labelSmall)
            }
        }
        HavenButton({ onUpgrade(facility, count) }, Modifier.width(112.dp).testTag("upgrade_${facility.id}"), enabled = points >= cost) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { PriceTag(cost) }
                if (count > 1) Text("×$count", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// ---------------------------------------------------------------- 동물

@Composable
fun AnimalsPanel(
    wildlife: List<WildlifeSubject>,
    traces: Map<String, Int>,
    points: Double,
    selected: String?,
    onSelect: (String) -> Unit,
    onSupport: (String) -> Unit,
    onRelease: (String) -> Unit,
) {
    val focus = wildlife.find { it.id == selected } ?: DomainMapping.showcaseAnimal(wildlife) ?: return
    val list = rememberLazyListState()
    LaunchedEffect(focus.id) { list.animateScrollToItem((focus.observationNumber - 2).coerceAtLeast(0)) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("관찰 기록", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Label("${wildlife.count { it.isDiscovered }} / ${wildlife.size}종")
        }
        LazyRow(state = list, contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(wildlife, key = { it.id }) { w ->
                val on = w.id == focus.id
                Box(
                    Modifier.size(66.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFFDDE8C6) else Haven.PaperDeep)
                        .border(if (on) 2.dp else 1.dp, if (on) Haven.Moss else Haven.Line, RoundedCornerShape(14.dp))
                        .clickable(onClickLabel = if (w.isDiscovered) w.name else "아직 만나지 못한 동물") { onSelect(w.id) }.padding(6.dp).testTag("animal_${w.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimalArt(w, 54.dp)
                    if (w.currentStage == RecoveryStage.READY_TO_RETURN) Box(Modifier.align(Alignment.TopEnd).size(11.dp).background(Haven.Gold, RoundedCornerShape(50)).border(1.dp, Haven.Ochre, RoundedCornerShape(50)))
                }
            }
        }
        Row(Modifier.padding(horizontal = 12.dp).fillMaxWidth().paper().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimalArt(focus, 116.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!focus.isDiscovered) {
                    val trail = Trails.of(focus.id)
                    Text("아직 만나지 못했습니다", style = MaterialTheme.typography.titleMedium)
                    Text(focus.unlockHint, color = Haven.InkSoft, style = MaterialTheme.typography.bodyMedium)
                    if (trail != null) Label("${trail.habitat.title} · 흔적 ${traces[focus.id] ?: 0}/${trail.traces}", color = Haven.Ochre)
                } else {
                    // 좁은 화면이나 큰 글씨에서는 상태가 이름 아래로 내려간다.
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(focus.name, style = MaterialTheme.typography.headlineSmall)
                        Label(focus.currentStage.label, color = if (focus.currentStage == RecoveryStage.READY_TO_RETURN) Haven.Ochre else Haven.Moss)
                    }
                    Text(focus.rescueStory, color = Haven.InkSoft, style = MaterialTheme.typography.bodyMedium)
                    if (focus.currentStage != RecoveryStage.RETURNED_TO_WILD) {
                        Meter(focus.currentRecovery / 100f, Modifier.fillMaxWidth().height(18.dp)) {
                            Text("회복 ${focus.stage}/20", Modifier.align(Alignment.Center), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        if (focus.isDiscovered) Box(Modifier.fillMaxWidth().padding(12.dp)) {
            when (focus.currentStage) {
                RecoveryStage.RETURNED_TO_WILD -> Label("전체 생산 ×${HavenEconomy.RETURN_BONUS}이 계속 더해집니다", Modifier.align(Alignment.Center))
                RecoveryStage.READY_TO_RETURN -> HavenButton({ onRelease(focus.id) }, Modifier.fillMaxWidth().testTag("release"), Tone.GOLD) {
                    Art(R.drawable.wh_icon_gate, 26.dp)
                    Text("야생으로 돌려보내기 · 전체 생산 ×${HavenEconomy.RETURN_BONUS}")
                }
                else -> HavenButton({ onSupport(focus.id) }, Modifier.fillMaxWidth().testTag("support"), enabled = points >= focus.supportCost) {
                    Text("회복 지원 · 전체 생산 +2%")
                    PriceTag(focus.supportCost.toDouble())
                }
            }
        }
    }
}

@Composable
fun AnimalArt(w: WildlifeSubject, size: Dp, modifier: Modifier = Modifier) = Image(
    painterResource(HavenArt.poses.getValue(w.id).art),
    if (w.isDiscovered) w.name else null,
    modifier.size(size),
    contentScale = ContentScale.Fit,
    colorFilter = if (w.isDiscovered) null else ColorFilter.tint(Color(0xFFB8AB88)),
)

// ---------------------------------------------------------------- 구조 신호

@Composable
fun TrailsPanel(state: GameState, points: Double, now: () -> Long, onExplore: (String, Boolean) -> Unit, onShorten: () -> Unit, onFinish: () -> Unit, onOpen: (Habitat) -> Unit) {
    var time by remember { mutableLongStateOf(now()) }
    LaunchedEffect(Unit) { while (true) { time = now(); delay(500) } }
    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("구조 신호", Modifier.padding(start = 4.dp, bottom = 4.dp), style = MaterialTheme.typography.titleLarge) }
        items(Trails.open(state), key = { it.animalId }) { trail -> TrailCard(state, trail, time, onExplore, onShorten, onFinish) }
        items(Habitat.entries.filter { it.id !in state.unlockedHabitatIds }.take(1)) { h ->
            Box(Modifier.fillMaxWidth().height(148.dp).clip(CardShape).border(1.dp, Haven.Line, CardShape)) {
                Image(painterResource(HavenArt.scenes(h).first()), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Haven.Ink.copy(alpha = 0.45f)))
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("새 서식지 · ${h.title}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Label("구조 동물 ${state.protectedAnimals.size}/${h.openAnimals}마리", color = Color.White)
                    }
                    HavenButton({ onOpen(h) }, Modifier.fillMaxWidth().testTag("open_${h.id}"), Tone.GOLD, enabled = points >= h.openCost && state.protectedAnimals.size >= h.openAnimals) {
                        Text("서식지 열기"); PriceTag(h.openCost)
                    }
                }
            }
        }
        if (Trails.open(state).isEmpty()) item { Label("지금 열린 서식지의 신호는 모두 확인했습니다", Modifier.padding(8.dp)) }
    }
}

@Composable
private fun TrailCard(state: GameState, trail: Trail, time: Long, onExplore: (String, Boolean) -> Unit, onShorten: () -> Unit, onFinish: () -> Unit) {
    val found = state.traces[trail.animalId] ?: 0
    val out = state.expedition
    Column(Modifier.fillMaxWidth().paper().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // 흔적을 모을수록 모습이 드러난다.
            Box(Modifier.size(72.dp)) {
                val art = painterResource(HavenArt.poses.getValue(trail.animalId).art)
                Image(art, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(Color(0xFFA79A78)))
                Image(art, null, Modifier.fillMaxSize(), alpha = 0.55f * found / trail.traces)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${trail.habitat.title}에서 온 신호", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(trail.traces) { i -> Image(painterResource(R.drawable.wh_icon_tracks), null, Modifier.size(20.dp), alpha = if (i < found) 1f else 0.22f) }
                }
                Label("흔적 $found/${trail.traces}", Modifier, Haven.Ochre)
            }
        }
        if (out != null && out.animalId == trail.animalId) {
            val left = ((out.endsAt - time + 999) / 1_000).coerceAtLeast(0)
            if (left <= 0) {
                HavenButton(onFinish, Modifier.fillMaxWidth().testTag("finish_expedition"), Tone.GOLD) { Text("찾은 흔적 살펴보기") }
            } else {
                Meter(1f - left / Trails.seconds(trail, out.careful).toFloat(), Modifier.fillMaxWidth().height(30.dp)) {
                    Text("찾는 중 · ${clockText(left)}", Modifier.align(Alignment.Center), style = MaterialTheme.typography.labelMedium)
                }
                // 광고 한 편보다 짧게 남았으면 권하지 않는다.
                if (left >= 60) ExtraButton("남은 시간 절반으로", "extra_expedition", onShorten)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "빠르게", true to "꼼꼼히").forEach { (careful, label) ->
                    HavenButton({ onExplore(trail.animalId, careful) }, Modifier.weight(1f).testTag("explore_${if (careful) "careful" else "quick"}_${trail.habitat.id}"), if (careful) Tone.MOSS else Tone.PLAIN, enabled = out == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$label · 흔적 ${Trails.found(careful)}")
                            Text(clockText(Trails.seconds(trail, careful).toLong()), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 설정

@Composable
fun SettingsPanel(onReset: () -> Unit) {
    val audio = LocalAudio.current
    var asking by rememberSaveable { mutableStateOf(false) }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("처음부터 다시 할까요?") },
        text = { Text("포인트, 동물, 시설이 모두 지워집니다. 기록은 이 기기에만 있어 되돌릴 수 없습니다.") },
        confirmButton = { TextButton({ asking = false; onReset() }, Modifier.testTag("reset_confirm")) { Text("지우기", color = Haven.Berry) } },
        dismissButton = { TextButton({ asking = false }) { Text("취소") } },
        containerColor = Haven.Paper,
    )
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("설정", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleLarge)
        Toggle("효과음", audio?.soundOn ?: true) { audio?.soundOn = it }
        Toggle("음악", audio?.musicOn ?: true) { audio?.musicOn = it }
        Toggle("진동", audio?.hapticsOn ?: true) { audio?.hapticsOn = it }
        StoreRows()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("기록 지우기", style = MaterialTheme.typography.titleMedium)
                Label("처음부터 다시 시작합니다")
            }
            HavenButton({ asking = true }, Modifier.width(96.dp).testTag("reset"), Tone.DANGER) { Text("지우기") }
        }
        Label("Wild Haven Idle ${BuildConfig.VERSION_NAME}", Modifier.padding(vertical = 8.dp))
    }
}

@Composable
private fun Toggle(title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Haven.Moss))
    }
}
