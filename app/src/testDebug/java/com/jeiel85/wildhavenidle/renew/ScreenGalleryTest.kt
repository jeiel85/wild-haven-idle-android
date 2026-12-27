package com.jeiel85.wildhavenidle.renew

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Expedition
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.renew.ui.theme.HavenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import kotlin.random.Random

private const val T0 = 1_700_000_000_000L

private class MemoryStore(state: GameState) : GameStateStore {
    override val gameState = MutableStateFlow(state)
    override suspend fun load() = gameState.value
    var saveMillis = 0L
    override suspend fun save(gameState: GameState) { delay(saveMillis); this.gameState.value = gameState }
}

/** 실제 저장소 규칙 위에서 화면을 열어 그린다. 그림은 app/build/outputs/roborazzi 에 남는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// CI의 자바 17에서 돌 수 있는 가장 높은 SDK.
@Config(qualifiers = PHONE, sdk = [35])
class ScreenGalleryTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val clock = TimeProvider { T0 }
    private lateinit var store: MemoryStore

    private fun animals(count: Int, returned: Int = 0) = AnimalDefinitions.mvpAnimals.take(count).mapIndexed { i, d ->
        if (i < returned) ProtectedAnimal(d.id, 20, T0, T0) else ProtectedAnimal(d.id, if (i == returned) 20 else 3 + i % 9, T0)
    }

    private val late = GameState.initial(T0).copy(
        carePoint = 4.2e8, sanctuaryLevel = 9, protectedAnimals = animals(17, 2),
        unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), lightsCollected = 900, goalIndex = 22,
        facilities = mapOf("shrub" to 60, "path" to 40, "clinic" to 26, "reed" to 45, "waterway" to 38, "hide" to 30, "azalea" to 40, "cascade" to 36, "ridge" to 40),
    )

    private fun show(state: GameState): HavenViewModel {
        rule.mainClock.autoAdvance = false
        store = MemoryStore(state)
        val viewModel = HavenViewModel(GameRepository(store, clock), clock)
        val scene = SceneState(Random(4))
        rule.setContent { HavenTheme { HavenApp(viewModel, scene) } }
        run(6_000)
        return viewModel
    }

    // 화면 시계와 안드로이드 메인 루퍼(뷰모델의 지연)를 함께 흘린다.
    private fun run(millis: Long) {
        rule.mainClock.advanceTimeBy(millis)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
    }
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    private fun tap(tag: String) { rule.onNodeWithTag(tag).performClick(); run(1_200) }

    @Test
    fun firstMinutes() {
        show(GameState.initial(T0))
        shot("01_start")
        tap("nav_tend"); shot("02_tend_start")
        tap("nav_trails"); shot("03_trails_start")
        tap("explore_quick_forest_001"); shot("04_expedition")
        assertEquals("hedgehog_001", store.gameState.value.expedition?.animalId)
    }

    @Test
    fun sweepingCollectsLights() {
        val viewModel = show(late.copy(goalIndex = 0))
        rule.onNodeWithTag("scene").performTouchInput {
            down(Offset(width * 0.02f, height * 0.45f))
            for (row in 0..9) for (step in 0..10) moveTo(Offset(width * (if (row % 2 == 0) step / 10f else 1 - step / 10f), height * (0.45f + row * 0.045f)))
        }
        run(120); shot("05_sweep")
        rule.onNodeWithTag("scene").performTouchInput { up() }
        assertTrue(viewModel.pending.value > 0.0)
        run(1_000)
        assertTrue(store.gameState.value.lightsCollected > 900)
        tap("goal"); shot("06_goal_claimed")
        assertEquals(1, store.gameState.value.goalIndex)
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
        assertEquals(902, store.gameState.value.lightsCollected)
        assertEquals(0.0, viewModel.pending.value, 1e-3)
    }

    @Test
    fun lateHabitatsAndPanels() {
        show(late)
        shot("07_forest_late")
        tap("nav_tend"); shot("08_tend_late")
        tap("nav_animals"); shot("09_animals")
        tap("nav_animals"); tap("habitat_wetland_001"); shot("10_wetland")
        tap("habitat_mountain_001"); shot("11_mountain")
        tap("settings"); shot("12_settings")
    }

    @Test
    fun readyExpeditionAndLockedHabitat() {
        show(late.copy(protectedAnimals = animals(8), unlockedHabitatIds = setOf("forest_001", "wetland_001"), traces = mapOf("mandarin_001" to 2), expedition = Expedition("mandarin_001", true, T0)))
        tap("nav_trails"); shot("13_trails_ready")
        tap("finish_expedition"); run(1_000); shot("14_joined")
        assertTrue(store.gameState.value.protectedAnimals.any { it.animalId == "mandarin_001" })
    }

    @Test
    fun releaseCeremony() {
        val viewModel = show(late)
        viewModel.release("deer_001")
        run(2_400); shot("15_release")
        tap("moment_close")
        viewModel.openHabitat(Habitat.FOREST)
        run(500); shot("16_after_release")
    }

    @Test
    @Config(qualifiers = "ko-w914dp-h411dp-normal-long-notround-land-420dpi-keyshidden-nonav")
    fun landscape() {
        show(late)
        shot("20_land")
        tap("nav_tend"); shot("21_land_tend")
    }

    @Test
    @Config(qualifiers = "ko-w320dp-h568dp-small-notlong-notround-port-320dpi-keyshidden-nonav")
    fun smallPhone() {
        show(late)
        shot("22_small")
        tap("nav_tend"); shot("23_small_tend")
        tap("nav_animals"); shot("24_small_animals")
    }

    @Test
    @Config(qualifiers = "ko-w800dp-h1280dp-xlarge-notlong-notround-port-240dpi-keyshidden-nonav")
    fun tablet() {
        show(late)
        shot("25_tablet")
        tap("nav_animals"); shot("26_tablet_animals")
    }
}

private const val PHONE = "ko-w411dp-h914dp-normal-long-notround-any-420dpi-keyshidden-nonav"
