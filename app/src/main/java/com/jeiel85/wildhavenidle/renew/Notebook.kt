package com.jeiel85.wildhavenidle.renew

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.Role.Companion.Switch
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel85.wildhavenidle.BuildConfig
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.haven.Families
import com.jeiel85.wildhavenidle.domain.haven.FieldNotes
import com.jeiel85.wildhavenidle.domain.haven.HavenHomes
import java.io.File

/** 화면 가득한 그늘. 이름을 달아 두면 화면 낭독기가 열린 것을 알리고, 아래에 가려진 것은 읽지 않는다. */
@Composable
private fun Cover(tag: String, title: String, content: @Composable () -> Unit) = Box(Modifier.fillMaxSize().background(Tint.Deep.copy(alpha = 0.965f)).still().semantics { paneTitle = title }.windowInsetsPadding(WindowInsets.safeDrawing).testTag("sheet_$tag"), Alignment.TopCenter) { content() }

/** 도감. 만난 동물은 사진처럼, 아직 만나지 못한 동물은 어둑하게 보인다. */
@Composable
internal fun Notebook(state: GameState, now: Long, files: File, start: String?, onSit: (String) -> Unit, onClose: () -> Unit) {
    val t = LocalTongue.current; var open by rememberSaveable { mutableStateOf(start) }; val list = remember(state.protectedAnimals) { DomainMapping.buildWildlifeList(state) }
    // 한 마리를 펼쳐 보고 돌아와도 보던 자리에 머문다.
    val place = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    Cover("book", t("도감", "Field guide")) {
        val one = list.find { it.id == open }
        if (one != null) { BackHandler { open = null }; Page(state, one, now, files, onSit) { open = null }; return@Cover }
        LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.widthIn(max = 760.dp).fillMaxSize().padding(horizontal = 16.dp).testTag("pages"), place, contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Txt(t("도감", "Field guide"), size = 28.sp, voice = Voice.TITLE)
                        Txt(t("만난 동물 ${state.protectedAnimals.size} / ${list.size} · 기록 ${state.sights.size} / ${FieldNotes.all.size}", "Met ${state.protectedAnimals.size} / ${list.size} · notes ${state.sights.size} / ${FieldNotes.all.size}"), size = 14.sp, color = Tint.Haze)
                    }
                    Knob(t("닫기", "Close"), onClose, Modifier.testTag("close"), Tint.Lift, Glyph.close)
                }
            }
            items(list, key = { it.id }) { w ->
                val wild = w.currentStage == RecoveryStage.RETURNED_TO_WILD; val notes = FieldNotes.of(w.id).count { it.id in state.sights }; val noted = if (notes == 1) "1 note" else "$notes notes"
                Column(Modifier.clickable(role = Role.Button) { open = w.id }.testTag("page_${w.id}"), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
                    Image(painterResource(faceOf(w.id)), null, Modifier.fillMaxWidth().aspectRatio(1f).clip(PebbleShape), contentScale = ContentScale.Crop, colorFilter = if (w.isDiscovered) null else UnmetFilter)
                    Txt(if (w.isDiscovered) t(w.name, w.nameEn) else t("아직 몰라요", "Not met yet"), voice = Voice.BOLD, color = if (w.isDiscovered) Tint.Mist else Tint.Haze, align = TextAlign.Center)
                    if (w.isDiscovered) Txt(if (wild) t("야생 · 기록 $notes", "Wild · $noted") else t("${w.stage}단계 · 기록 $notes", "Stage ${w.stage} · $noted"), size = 13.sp, color = if (wild) Tint.Water else Tint.Haze, align = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun Page(state: GameState, w: WildlifeSubject, now: Long, files: File, onSit: (String) -> Unit, onBack: () -> Unit) {
    val t = LocalTongue.current; val def = definitionOf(w.id)
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).testTag("page"), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Knob(t("도감으로", "Back to the guide"), onBack, Modifier.testTag("page_back"), Tint.Lift, Glyph.back)
            Column { Txt(if (w.isDiscovered) t(w.name, w.nameEn) else t("아직 만나지 못했어요", "Not met yet"), size = 26.sp, voice = Voice.TITLE); if (w.isDiscovered) Txt(def.species, size = 14.sp, color = Tint.Haze) }
        }
        Image(painterResource(faceOf(w.id)), null, Modifier.fillMaxWidth().aspectRatio(1.25f).clip(PebbleShape), contentScale = ContentScale.Crop, colorFilter = if (w.isDiscovered) null else UnmetFilter)
        if (!w.isDiscovered) { Txt(t(w.unlockHint, w.unlockHintEn), size = 17.sp); return@Column }
        Txt(t(def.descriptionKo, def.descriptionEn), size = 17.sp)
        Txt(t(def.factKo, def.factEn), color = Tint.Haze)
        val level = state.families[w.id] ?: 0
        if (w.currentStage == RecoveryStage.RETURNED_TO_WILD) Txt(
            when (level) { 0 -> t("야생으로 돌아가 첫 소식을 기다리고 있어요", "Back in the wild; waiting for first news"); 1 -> t("야생에서 잘 지낸다는 소식이 왔어요", "Word came that it is doing well"); 2 -> t("야생에서 짝을 만났어요", "It found a mate in the wild"); else -> t("짝과 새끼와 함께 골짜기에서 지내요", "It lives in the valley with a mate and young") }, color = Tint.Water,
        ) else Txt(t(w.currentStage.label, w.currentStage.labelEn), color = Tint.Leaf)
        Txt(t("관찰 기록", "Field notes"), Modifier.padding(top = 6.dp), size = 20.sp, voice = Voice.TITLE)
        FieldNotes.of(w.id).forEach { s ->
            val kept = s.id in state.sights
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                if (kept) Photo(files, s, Modifier.size(88.dp).clip(PebbleShape)) else Box(Modifier.size(88.dp).clip(PebbleShape).background(Tint.Lift))
                Txt(if (kept) t(s.ko, s.en) else t("아직 기록하지 못했어요 · ${s.ko}", "Not noted yet · ${s.en}"), Modifier.weight(1f), color = if (kept) Tint.Mist else Tint.Haze)
            }
        }
        LeafButton({ onSit(w.id) }, Modifier.padding(top = 8.dp, bottom = 24.dp).fillMaxWidth().testTag("go_see")) { Txt(t("곁으로 가기", "Sit with it"), size = 17.sp, color = it, voice = Voice.BOLD) }
    }
}

/** 소리와 진동, 광고 제거, 개인정보, 처음부터 다시 하기. */
@Composable
internal fun Settings(onReset: () -> Unit, onClose: () -> Unit) {
    val t = LocalTongue.current; val audio = LocalAudio.current; var asking by remember { mutableStateOf(false) }
    Cover("settings", t("설정", "Settings")) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t("설정", "Settings"), Modifier.weight(1f), size = 28.sp, voice = Voice.TITLE); Knob(t("닫기", "Close"), onClose, Modifier.testTag("close"), Tint.Lift, Glyph.close) }
            Toggle(t("효과음", "Sound effects"), "sound", audio?.soundOn ?: true) { audio?.soundOn = it }
            Toggle(t("음악", "Music"), "music", audio?.musicOn ?: true) { audio?.musicOn = it }
            Toggle(t("골짜기 소리", "Valley sounds"), "nature", audio?.natureOn ?: true) { audio?.natureOn = it }
            Toggle(t("진동", "Vibration"), "haptics", audio?.hapticsOn ?: true) { audio?.hapticsOn = it }
            StoreRows()
            if (!asking) LeafButton({ asking = true }, Modifier.padding(top = 18.dp).testTag("reset"), Tone.PLAIN) { Txt(t("처음부터 다시 하기", "Start over"), color = it) }
            else Column(Modifier.padding(top = 18.dp).testTag("reset_ask"), Arrangement.spacedBy(10.dp)) {
                Txt(t("모은 포인트와 동물, 가꾼 곳, 기록이 모두 지워지고 되돌릴 수 없어요. 구매한 광고 제거는 그대로 남아요.", "Your points, animals, places and notes will be erased and cannot be recovered. Removed ads stay removed."), color = Tint.Ember)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { LeafButton({ asking = false }, Modifier.weight(1f).testTag("reset_no")) { Txt(t("그대로 두기", "Keep it"), color = it, voice = Voice.BOLD, align = TextAlign.Center) }; LeafButton(onReset, Modifier.weight(1f).testTag("reset_yes"), Tone.PLAIN) { Txt(t("지우기", "Erase"), color = it, voice = Voice.BOLD, align = TextAlign.Center) } }
            }
            Txt("Wild Haven ${BuildConfig.VERSION_NAME}", Modifier.padding(top = 26.dp), size = 14.sp, color = Tint.Haze)
            Txt(t("만든 곳 EL Studio", "Made by EL Studio"), size = 14.sp, color = Tint.Haze)
            Txt(t("글꼴 Paperlogy, Pretendard (SIL Open Font License 1.1)", "Typefaces: Paperlogy, Pretendard (SIL Open Font License 1.1)"), Modifier.padding(bottom = 28.dp), size = 14.sp, color = Tint.Haze)
        }
    }
}

@Composable
private fun Toggle(name: String, tag: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().hair().clickable(role = Switch) { set(!on) }.semantics { toggleableState = ToggleableState(on) }.padding(vertical = 14.dp).testTag("toggle_$tag"), verticalAlignment = Alignment.CenterVertically) {
        Txt(name, Modifier.weight(1f), size = 17.sp)
        androidx.compose.foundation.Canvas(Modifier.size(52.dp, 28.dp)) {
            val r = size.height / 2; drawRoundRect(if (on) Tint.Leaf else androidx.compose.ui.graphics.Color(0xFF3A5243), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r)); drawCircle(if (on) Tint.Deep else Tint.Haze, r * 0.72f, androidx.compose.ui.geometry.Offset(if (on) size.width - r else r, r))
        }
    }
}
