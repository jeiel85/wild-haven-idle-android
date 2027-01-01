package com.jeiel85.wildhavenidle.renew

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Expedition
import com.jeiel85.wildhavenidle.domain.haven.FieldNotes
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.domain.haven.Trails
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.Extras
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.shop.Offer
import com.jeiel85.wildhavenidle.shop.Shop
import com.jeiel85.wildhavenidle.shop.Store
import com.jeiel85.wildhavenidle.shop.Why
import com.jeiel85.wildhavenidle.view.StillWorld
import com.jeiel85.wildhavenidle.world.Act
import com.jeiel85.wildhavenidle.world.Glance
import com.jeiel85.wildhavenidle.world.Mark
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

private const val T0 = 1_700_000_000_000L
private const val PHONE = "ko-w411dp-h891dp-normal-long-notround-port-420dpi-keyshidden-nonav"

private class MemoryStore(state: GameState) : GameStateStore {
    override val gameState = MutableStateFlow(state)
    override suspend fun load() = gameState.value
    var saveMillis = 0L
    override suspend fun save(gameState: GameState) { delay(saveMillis); this.gameState.value = gameState }
}

private class FakeShop(override val offer: Offer) : Shop {
    override fun buy(activity: Activity) = Unit
    override fun ask() = Unit
}

/** 광고 대신 시험이 끝을 정한다. */
private class FakeExtras(override val free: Boolean = false) : Extras {
    override var ready by mutableStateOf(true)
    override val left = 7
    override val consentCanChange = true
    var give: (() -> Unit)? = null
    override fun earn(give: () -> Unit) { this.give = give }
    override fun changeConsent() = Unit
}

/** 실제 그리는 코드로 미리 그려 둔 골짜기(tools/desk, `live`)를 뒤에 깐다. 놀이는 [StillWorld]와 같다. */
private class PaintedWorld(name: String) : StillWorld() {
    private fun load(name: String) = ScreenGalleryTest::class.java.getResourceAsStream("/valley/$name.jpg")!!.use { BitmapFactory.decodeStream(it) }.asImageBitmap()
    private var picture by mutableStateOf(load(name))
    fun turn(name: String) { picture = load(name) }
    @Composable override fun Picture(modifier: Modifier) = Image(picture, null, modifier, contentScale = ContentScale.Crop)
}

/**
 * 실제 저장소 규칙 위에서 화면을 열어 그리고, 그때마다 보이는 모든 글의 대비를 잰다.
 * 그림은 app/build/outputs/screens 에, 잰 값은 contrast.txt 에 남는다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// CI의 자바 17에서 돌 수 있는 가장 높은 SDK.
@Config(qualifiers = PHONE, sdk = [35])
class ScreenGalleryTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var now = T0
    private val clock = TimeProvider { now }
    private lateinit var store: MemoryStore
    private lateinit var world: StillWorld
    private var hideText by mutableStateOf(false)
    private val weak = ArrayList<String>()

    @After fun everyWordCanBeRead() = assertEquals("읽기 어려운 글", emptyList<String>(), weak)

    private fun animals(count: Int, returned: Int = 0) = AnimalDefinitions.mvpAnimals.take(count).mapIndexed { i, d ->
        if (i < returned) ProtectedAnimal(d.id, 20, T0, T0 - 86_400_000L * 9) else ProtectedAnimal(d.id, if (i == returned) 20 else 3 + i % 9, T0, restFrom = if (i % 3 == 0) T0 - 60_000 else T0 - 86_400_000)
    }

    private val late = GameState.initial(T0).copy(
        carePoint = 4.2e8, sanctuaryLevel = 9, protectedAnimals = animals(17, 2), valleySeen = true,
        unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), lightsCollected = 900, goalIndex = 22, sights = FieldNotes.all.take(8).map { it.id }.toSet(), families = mapOf("rabbit_001" to 2),
        facilities = mapOf("shrub" to 60, "path" to 40, "clinic" to 26, "reed" to 45, "waterway" to 38, "hide" to 30, "azalea" to 40, "cascade" to 36, "ridge" to 40),
    )

    private fun show(state: GameState, sold: Store? = null, back: String = "day", start: Sheet? = null, beside: String? = null, page: String? = null): HavenViewModel {
        rule.mainClock.autoAdvance = false
        store = MemoryStore(state); world = PaintedWorld(back)
        val viewModel = HavenViewModel(GameRepository(store, clock), clock)
        rule.setContent { CompositionLocalProvider(LocalStore provides sold, LocalHideText provides hideText) { HavenApp(viewModel, world, start, beside, page) } }
        run(2_500)
        return viewModel
    }

    // 화면 시계와 안드로이드 메인 루퍼(뷰모델의 지연)를 함께 흘린다.
    private fun run(millis: Long) { repeat((millis / 250).toInt().coerceAtLeast(1)) { Snapshot.sendApplyNotifications(); rule.mainClock.advanceTimeBy(250); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250)) } }
    private fun tap(tag: String) { rule.onNodeWithTag(tag).performClick(); run(1_000) }
    /** 도감을 그 동물이 보일 때까지 민다. */
    private fun page(id: String) { repeat(8) { if (!has("page_$id")) { rule.onNodeWithTag("pages").performTouchInput { swipeUp(durationMillis = 400) }; run(1_500) } }; rule.onNodeWithTag("page_$id").performScrollTo(); run(800); tap("page_$id") }
    private fun has(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun picture(): Bitmap {
        val view = rule.activity.window.decorView; val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(rule.activity.window, b, {}, Handler(Looper.getMainLooper())); shadowOf(Looper.getMainLooper()).idle(); return b
    }

    /** 화면을 남기고, 글만 감춘 같은 화면에서 글자마다 뒤에 깔린 빛깔을 읽어 대비를 잰다. */
    private fun shot(name: String) {
        val seen = picture(); File("build/outputs/screens").apply { mkdirs() }.resolve("$name.png").outputStream().use { seen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(TextInk), useUnmergedTree = true).fetchSemanticsNodes().map { Triple(it.boundsInRoot, it.config[TextInk], it) }
        for ((_, _, node) in texts) node.config.getOrNull(SemanticsProperties.Text).orEmpty().filter { ONE_BUT_MANY.containsMatchIn(it.text) }.forEach { weak += "$name: 하나인데 복수형 (${it.text})" }
        hideText = true; run(250); val bare = picture(); hideText = false; run(250)
        for ((box, ink, _) in texts) {
            val (color, size) = ink; val x0 = box.left.toInt().coerceAtLeast(0); val x1 = box.right.toInt().coerceAtMost(bare.width); val y0 = box.top.toInt().coerceAtLeast(0); val y1 = box.bottom.toInt().coerceAtMost(bare.height)
            if (x1 - x0 < 4 || y1 - y0 < 4) continue
            val all = ArrayList<Float>(); val front = color.luminance()
            for (y in y0 until y1 step 3) for (x in x0 until x1 step 3) { val back = androidx.compose.ui.graphics.Color(bare.getPixel(x, y)).luminance(); all += (maxOf(front, back) + 0.05f) / (minOf(front, back) + 0.05f) }
            // 가장 나쁜 자리 2%를 본다. 점 하나의 튐으로 판단하지 않는다.
            val worst = all.sorted()[all.size / 50]; val need = if (size >= 24f) 3.0f else 4.5f
            measured += Triple(name, worst / need, "%.2f (필요 %.1f) %s sp".format(worst, need, size))
            if (worst < need) weak += "$name: 대비 %.2f < %.1f (글 크기 %s, 자리 %s)".format(worst, need, size, box)
        }
    }

    @Test
    fun firstMinutes() {
        val vm = show(GameState.initial(T0), back = "dry")
        shot("01_intro"); assertEquals(Moment.Intro, vm.moments.value.single())
        tap("film_ok"); assertTrue(store.gameState.value.valleySeen); shot("02_start")
        tap("way_care"); shot("03_care_start"); tap("close")
        tap("way_land"); shot("04_land_start"); tap("habitat_1"); shot("05_land_closed"); tap("close")
        tap("way_trails"); shot("06_trails_start"); tap("go_hedgehog_001_false"); shot("07_searching")
        assertEquals("hedgehog_001", store.gameState.value.expeditions.single().animalId)
        now += 20_000; run(1_000); tap("found_hedgehog_001"); shot("08_found"); assertEquals(1, store.gameState.value.traces["hedgehog_001"])
    }

    @Test
    fun sweepingCollectsLights() {
        val vm = show(late.copy(goalIndex = 0))
        rule.onNodeWithTag("valley").performTouchInput { down(Offset(width * 0.5f, height * 0.5f)); up() }
        rule.mainClock.advanceTimeBy(300); assertTrue(vm.pending.value > 0.0); shot("09_gathered")
        run(1_000)
        assertEquals(901L, store.gameState.value.lightsCollected)
        tap("claim"); shot("10_goal_claimed"); assertEquals(1, store.gameState.value.goalIndex)
    }

    /** 앞의 빛을 저장하는 사이에 모은 빛도, 더 모으지 않아도 저장된다. */
    @Test
    fun lightsGatheredDuringASlowSaveAreSaved() {
        val viewModel = show(late)
        store.saveMillis = 400
        viewModel.collectLight(1, false)
        run(400)
        viewModel.collectLight(1, false)
        run(4_000)
        assertEquals(902L, store.gameState.value.lightsCollected)
        assertEquals(0.0, viewModel.pending.value, 1e-3)
    }

    /** 사흘째쯤의 보호구역. 시설과 기록은 봇(tools/world/Pacing.kt)이 거쳐 간 값이다. */
    private fun thirdDay(): GameState {
        val wild = listOf("rabbit_001", "hedgehog_001", "fox_001", "squirrel_001", "owl_001"); val inCare = listOf("deer_001" to 20, "lynx_001" to 7, "raccoondog_001" to 16, "mandarin_001" to 14, "otter_001" to 12, "kingfisher_001" to 10, "heron_001" to 8, "crane_001" to 4)
        val s = GameState.initial(T0).copy(
            protectedAnimals = wild.map { ProtectedAnimal(it, 20, T0, T0 - 86_400_000L * 2) } + inCare.map { (id, stage) -> ProtectedAnimal(id, stage, T0, restFrom = T0 - 86_400_000) }, valleySeen = true, lastDailyBonusClaimedAtMillis = T0,
            discoveredAnimalIds = (wild + inCare.map { it.first }).toSet(), unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), lightsCollected = 1900, goalIndex = 25, families = wild.associateWith { 3 }, traces = mapOf("waterdeer_001" to 2),
            sights = FieldNotes.all.filter { it.animalId in wild }.dropLast(2).map { it.id }.toSet() + setOf("deer_001.lie", "raccoondog_001.dig", "raccoondog_001.drink", "mandarin_001.swim", "otter_001.swim", "lynx_001.drink"),
            facilities = mapOf("shrub" to 80, "path" to 69, "clinic" to 63, "reed" to 46, "waterway" to 42, "hide" to 36, "azalea" to 16, "cascade" to 11, "ridge" to 2),
        )
        return s.copy(carePoint = HavenEconomy.production(s) * 340, expeditions = listOf(Expedition(Trails.open(s).first { it.habitat == Habitat.MOUNTAIN }.animalId, true, T0 + 260_000)))
    }

    /** 스토어 등록정보에 올릴 화면(9:16). store-graphics/screenshots.py가 가져간다. */
    private fun storeShots(tongue: String) {
        assertEquals(if (tongue == "ko") "와일드 헤이븐" else "Wild Haven", rule.activity.getString(R.string.app_name))
        show(thirdDay(), back = "store_home"); val painted = world as PaintedWorld
        fun turn(name: String) { painted.turn("store_$name"); run(500) }
        world.glance = Glance(listOf(Mark("deer_001", .30f, .27f, Act.STAND, false, .1f), Mark("fox_001", .61f, .40f, Act.SIT, true, .1f)), 0f, 9f, 0, null, 0f, null, null, 0f); run(500); shot("store_${tongue}_1")
        turn("land"); world.glance = Glance(emptyList(), 0f, 9f, 0, null, 0f, null, null, 0f); tap("way_land"); shot("store_${tongue}_4"); tap("close")
        turn("night"); shot("store_${tongue}_6"); turn("wet"); tap("way_trails"); shot("store_${tongue}_7"); tap("close"); tap("way_book"); shot("store_${tongue}_5"); tap("close")
        turn("lynx"); tap("way_care"); tap("sit_lynx_001")
        world.glance = Glance(emptyList(), 0f, 9f, 2, null, 0f, "lynx_001", Act.SIT, -30f); run(500); shot("store_${tongue}_2"); tap("leave")
        turn("return"); tap("way_care"); tap("release_deer_001"); shot("store_${tongue}_3")
    }
    @Test @Config(qualifiers = "ko-w411dp-h732dp-normal-long-notround-port-420dpi-keyshidden-nonav") fun storeKorean() = storeShots("ko")
    @Test @Config(qualifiers = "en-w411dp-h732dp-normal-long-notround-port-420dpi-keyshidden-nonav") fun storeEnglish() = storeShots("en")

    private fun marks() { world.glance = Glance(listOf(Mark("deer_001", .3f, .42f, Act.STAND, false, .2f), Mark("rabbit_001", .62f, .5f, Act.STAND, true, .2f), Mark("owl_001", .8f, .36f, Act.PERCH, false, .2f)), 0f, 9f, 0, null, 0f, null, null, 0f) }

    @Test fun homeByDay() { show(late); marks(); run(500); shot("11_home_day") }
    @Test fun homeByNight() { show(late, back = "night"); marks(); run(500); shot("12_home_night") }
    @Test fun homeAtDusk() { show(late, back = "dusk"); shot("13_home_dusk") }

    @Test
    fun sheetsByDay() {
        show(late, back = "wet")
        tap("way_care"); shot("14_care"); tap("close")
        tap("way_land"); shot("15_land"); tap("habitat_1"); tap("times_1"); shot("16_land_wet"); tap("habitat_2"); tap("times_2"); shot("17_land_hill"); tap("close")
        tap("way_trails"); shot("18_trails_all"); tap("close")
        tap("way_book"); shot("19_book"); tap("page_rabbit_001"); shot("20_page"); tap("page_back"); page("bear_001"); shot("21_page_bear")
    }

    @Test
    fun sheetsByNight() {
        show(late.copy(protectedAnimals = animals(9, 1)), back = "night")
        tap("way_care"); shot("22_care_night"); tap("close"); tap("way_land"); shot("23_land_night"); tap("close"); tap("way_trails"); shot("24_trails_night"); tap("close")
        tap("way_book"); page("goral_001"); shot("25_page_unmet")
    }

    /** 골짜기를 그리지 못해 그림 한 장으로 도는 기기에서도 순간을 기록할 수 있다. */
    @Test
    fun stillPictureKeepsSightsToo() {
        show(late.copy(sights = emptySet()), back = "hill", beside = "lynx_001"); assertFalse(has("snap"))
        for (s in FieldNotes.of("lynx_001")) { repeat(20) { if (!has("snap")) run(1_000) }; tap("snap"); run(300); assertTrue(s.id in store.gameState.value.sights) }
        run(20_000); assertFalse(has("snap"))
    }

    @Test
    fun sittingBeside() {
        show(late, back = "hill", beside = "lynx_001")
        world.glance = Glance(emptyList(), 0f, 9f, 2, null, 0f, "lynx_001", Act.SIT, -30f); run(500); shot("26_beside"); assertTrue(has("snap"))
        tap("snap"); assertTrue("lynx_001.sit" in store.gameState.value.sights); shot("27_noted")
        tap("leave"); assertTrue(has("way_care"))
    }

    @Test
    fun besideAtNightAndReadyToGo() {
        val vm = show(late, back = "night", beside = "deer_001"); shot("28_ready_to_return")
        tap("release_deer_001"); shot("29_released"); assertTrue(vm.moments.value.first() is Moment.Released); assertTrue(store.gameState.value.protectedAnimals[2].returnedToWildAt != null)
        tap("film_ok"); assertTrue(vm.moments.value.isEmpty())
    }

    @Test
    fun newsFromTheWild() {
        show(late, beside = "fox_001"); shot("30_wild_news"); tap("news_fox_001"); shot("31_news"); assertEquals(1, store.gameState.value.families["fox_001"])
        tap("film_ok"); tap("way_care"); shot("32_after_news")
    }

    @Test fun besideFarFromNews() { show(late.copy(protectedAnimals = listOf(ProtectedAnimal("heron_001", 20, T0, T0 - 3_600_000)), facilities = mapOf("reed" to 4)), back = "wet", beside = "heron_001"); shot("33_wild_waiting") }

    @Test
    fun meetingAndOpening() {
        val vm = show(late.copy(protectedAnimals = animals(8), unlockedHabitatIds = setOf("forest_001", "wetland_001"), traces = mapOf("mandarin_001" to 2), expeditions = listOf(Expedition("mandarin_001", true, T0)), carePoint = 9e10), back = "wet")
        tap("way_trails"); shot("34_trails_ready"); tap("found_mandarin_001"); shot("35_joined")
        assertTrue(store.gameState.value.protectedAnimals.any { it.animalId == "mandarin_001" }); tap("film_ok"); assertTrue("만난 동물 곁으로 간다", has("beside"))
        store.gameState.value = store.gameState.value.copy(protectedAnimals = animals(11)); run(500); while (vm.moments.value.isNotEmpty()) tap("film_ok")
        if (has("leave")) tap("leave"); tap("way_land"); tap("habitat_2"); shot("36_hill_closed"); tap("open_2"); shot("37_opened"); assertTrue("mountain_001" in store.gameState.value.unlockedHabitatIds)
    }

    @Test
    fun welcomeAndFinale() {
        val last = late.copy(valleySeen = false, protectedAnimals = animals(17, 16).mapIndexed { i, a -> if (i == 16) a.copy(recoveryStage = 20) else a })
        val vm = show(last); shot("38_welcome"); tap("film_ok"); assertTrue(store.gameState.value.valleySeen)
        vm.release("bear_001"); run(500); tap("film_ok"); assertEquals(Moment.Finale, vm.moments.value.single()); shot("39_finale"); tap("film_ok"); assertTrue(vm.moments.value.isEmpty())
    }

    /** 덤은 광고를 끝까지 본 뒤에만, 한 번만 더해지고, 광고가 없으면 권하지 않는다. */
    @Test
    fun awayRewardIsDoubledOnlyWhenEarned() {
        val extras = FakeExtras()
        val viewModel = show(late.copy(lastSavedAt = T0 - 3 * 3_600_000L), Store(FakeShop(Offer.Open("₩3,900")), extras))
        rule.runOnIdle { kotlinx.coroutines.MainScope().launch { viewModel.runWhileVisible() } }
        run(2_000); shot("40_away")
        val away = viewModel.moments.value.filterIsInstance<Moment.Away>().single()
        tap("away_double")
        assertEquals(1, viewModel.moments.value.size)
        val before = store.gameState.value.carePoint
        extras.give!!()
        run(300)
        assertTrue(viewModel.moments.value.isEmpty())
        // 큰 수끼리의 뺄셈이라 끝자리 반올림만큼은 다를 수 있다.
        assertEquals(1.0, (store.gameState.value.carePoint - before) / away.points, 1e-3)
        viewModel.doubleAway()
        val after = store.gameState.value.carePoint
        run(300)
        assertTrue(store.gameState.value.carePoint - after < away.points / 2)
    }

    @Test
    fun expeditionExtraAndStoreRows() {
        val extras = FakeExtras()
        show(late.copy(protectedAnimals = animals(8), expeditions = listOf(Expedition("mandarin_001", true, T0 + 300_000))), Store(FakeShop(Offer.Open("₩3,900")), extras))
        tap("way_trails"); shot("41_trails_extra")
        tap("halve_mandarin_001")
        extras.give!!()
        run(300)
        assertEquals(T0 + 150_000, store.gameState.value.expeditions.single().endsAt)
        extras.ready = false
        run(300)
        assertTrue(!has("halve_mandarin_001"))
        tap("close"); tap("settings"); shot("42_settings_store"); rule.onNodeWithTag("reset").performScrollTo(); run(800); tap("reset"); rule.onNodeWithTag("reset_ask").performScrollTo(); run(800); shot("43_reset_ask"); tap("reset_no"); assertEquals(900L, store.gameState.value.lightsCollected)
    }

    /** 광고보다 먼저 끝날 탐사에는 광고를 권하지 않는다. 광고를 지운 사람의 덤은 그대로 쓸 수 있다. */
    @Test
    fun noAdForAnExpeditionNearlyBack() {
        val soon = late.copy(protectedAnimals = animals(8), expeditions = listOf(Expedition("mandarin_001", true, T0 + 60_000)))
        show(soon, Store(FakeShop(Offer.Open("₩3,900")), FakeExtras())); tap("way_trails"); assertTrue(!has("halve_mandarin_001"))
    }
    @Test
    fun ownerMayHalveAnyExpedition() {
        val soon = late.copy(protectedAnimals = animals(8), expeditions = listOf(Expedition("mandarin_001", true, T0 + 60_000)))
        show(soon, Store(FakeShop(Offer.Owned), FakeExtras(free = true))); tap("way_trails"); assertTrue(has("halve_mandarin_001"))
    }

    @Test
    fun ownerSettings() {
        show(late, Store(FakeShop(Offer.Owned), FakeExtras(free = true)), back = "night")
        tap("settings"); shot("44_settings_owner")
        assertTrue(!has("buy"))
    }

    @Test fun shopCannotBeReached() { show(late, Store(FakeShop(Offer.Closed(Why.NoAnswer)), FakeExtras())); tap("settings"); shot("45_settings_closed"); assertTrue(has("restore")) }

    @Test
    fun startingOverForgetsEverythingAndBeginsAgain() {
        val vm = show(late); tap("settings"); rule.onNodeWithTag("reset").performScrollTo(); run(800); tap("reset"); rule.onNodeWithTag("reset_yes").performScrollTo(); run(800); tap("reset_yes")
        assertEquals(1, store.gameState.value.protectedAnimals.size); assertEquals(Moment.Intro, vm.moments.value.single()); tap("film_ok"); assertTrue(has("way_care"))
    }

    @Test
    fun extrasAreCountedByDay() {
        val kept = rule.activity.getSharedPreferences("count", Context.MODE_PRIVATE)
        var day = 100L
        val count = DailyCount(kept) { day }
        repeat(DailyCount.PER_DAY) { count.take() }
        assertEquals(0, count.left)
        assertEquals(0, DailyCount(kept) { day }.left)
        day++
        count.refresh()
        assertEquals(DailyCount.PER_DAY, count.left)
    }

    @Test
    @Config(qualifiers = "ko-w914dp-h411dp-normal-long-notround-land-420dpi-keyshidden-nonav")
    fun landscape() { val vm = show(late); shot("46_wide"); tap("way_land"); shot("47_wide_land"); tap("close"); tap("way_care"); tap("sit_deer_001"); shot("66_wide_beside"); tap("release_deer_001"); shot("67_wide_film"); tap("film_ok"); assertTrue(vm.moments.value.isEmpty()); tap("way_book"); shot("48_wide_book") }

    @Test
    @Config(qualifiers = "ko-w320dp-h568dp-small-notlong-notround-port-320dpi-keyshidden-nonav")
    fun smallPhone() { show(late); shot("49_small"); tap("way_land"); shot("50_small_land"); tap("close"); tap("way_care"); shot("51_small_care"); tap("sit_owl_001"); shot("52_small_beside") }

    @Test
    @Config(qualifiers = "ko-w800dp-h1280dp-xlarge-notlong-notround-port-240dpi-keyshidden-nonav")
    fun tablet() { show(late); shot("53_tablet"); tap("way_book"); shot("54_tablet_book") }

    @Test
    @Config(qualifiers = PHONE, fontScale = 2.0f)
    fun largestLetters() { show(late); shot("55_large"); tap("way_care"); shot("56_large_care"); tap("close"); tap("way_land"); shot("57_large_land"); tap("close"); tap("way_trails"); shot("58_large_trails"); tap("close"); tap("settings"); shot("59_large_settings") }

    @Test
    @Config(qualifiers = "en-w411dp-h891dp-normal-long-notround-port-420dpi-keyshidden-nonav")
    fun english() {
        show(late, Store(FakeShop(Offer.Open("$2.99")), FakeExtras())); shot("60_en_home"); tap("way_care"); shot("61_en_care"); tap("close"); tap("way_land"); shot("62_en_land"); tap("close"); tap("way_book"); shot("63_en_book"); tap("page_deer_001"); shot("64_en_page"); tap("go_see"); shot("65_en_beside")
    }

    companion object {
        private val measured = ArrayList<Triple<String, Float, String>>()
        private val ONE_BUT_MANY = Regex("(?<![\\d.,])1 (notes|animals)\\b")
        @JvmStatic @AfterClass fun report() {
            File("build/outputs/screens").apply { mkdirs() }.resolve("contrast.txt").writeText("글 ${measured.size}곳, 화면 ${measured.map { it.first }.toSet().size}장\n" + measured.groupBy { it.first }.entries.sortedBy { it.key }.joinToString("\n") { (k, v) -> "$k  글 ${v.size}곳, 가장 낮은 곳 ${v.minBy { it.second }.third}" })
        }
    }
}
