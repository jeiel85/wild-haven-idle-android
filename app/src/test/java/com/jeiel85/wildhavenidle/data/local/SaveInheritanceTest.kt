package com.jeiel85.wildhavenidle.data.local

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.haven.Expedition
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.renew.HavenViewModel
import com.jeiel85.wildhavenidle.shop.AdExtras
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.Offer
import com.jeiel85.wildhavenidle.shop.PlayShop
import com.jeiel85.wildhavenidle.shop.localDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val T0 = 1_700_000_000_000L

/**
 * 배포된 0.8.0이 기기에 남긴 저장을 1.0.0이 그대로 이어받는지 본다.
 * 0.8.0의 `GameStateDataStore.save`가 쓰던 이름과 형식을 글자 그대로 적어 파일을 만든 뒤, 새 코드로 읽는다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaveInheritanceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private suspend fun writeAs080(file: File) {
        val job = Job(); val scope = CoroutineScope(Dispatchers.IO + job)
        PreferenceDataStoreFactory.create(scope = scope) { file }.edit { p ->
            p[doublePreferencesKey("care_point")] = 4_213_337.5
            p[intPreferencesKey("sanctuary_level")] = 9
            p[longPreferencesKey("last_saved_at")] = T0
            p[stringPreferencesKey("protected_animals")] = "rabbit_001:20:${T0 - 900}:${T0 - 100}|fox_001:20:${T0 - 800}|deer_001:7:${T0 - 700}|otter_001:3:${T0 - 600}"
            p[stringPreferencesKey("discovered_animal_ids")] = "rabbit_001|fox_001|deer_001|otter_001"
            p[stringPreferencesKey("unlocked_habitat_ids")] = "forest_001|wetland_001"
            p[booleanPreferencesKey("onboarding_completed")] = false
            p[longPreferencesKey("last_daily_bonus_claimed_at")] = T0 - 5_000
            p[stringPreferencesKey("facilities")] = "shrub:60|path:40|clinic:26|reed:12"
            p[stringPreferencesKey("traces")] = "kingfisher_001:4|squirrel_001:2"
            p[stringPreferencesKey("expedition")] = "kingfisher_001:true:${T0 + 60_000}"
            p[intPreferencesKey("goal_index")] = 15
            p[longPreferencesKey("lights_collected")] = 812L
        }
        job.cancelAndJoin()
    }

    // 저장소는 한 프로세스에 하나만 열리므로 차례를 한 시험에서 본다.
    @Test
    fun everythingEarnedIn080IsStillThere() = runBlocking {
        writeAs080(File(context.filesDir, "datastore/game_state.preferences_pb").apply { parentFile!!.mkdirs() })
        val store = GameStateDataStore(context) { T0 }
        val s = store.load()

        assertEquals(4_213_337.5, s.carePoint, 0.0)
        assertEquals(9, s.sanctuaryLevel)
        assertEquals(mapOf("shrub" to 60, "path" to 40, "clinic" to 26, "reed" to 12), s.facilities)
        assertEquals(listOf("rabbit_001", "fox_001", "deer_001", "otter_001"), s.protectedAnimals.map { it.animalId })
        assertEquals(listOf(20, 20, 7, 3), s.protectedAnimals.map { it.recoveryStage })
        assertEquals(T0 - 100, s.protectedAnimals[0].returnedToWildAt)
        assertEquals(setOf("rabbit_001", "fox_001", "deer_001", "otter_001"), s.discoveredAnimalIds)
        assertEquals(setOf("forest_001", "wetland_001"), s.unlockedHabitatIds)
        assertEquals(mapOf("kingfisher_001" to 4, "squirrel_001" to 2), s.traces)
        assertEquals("나가 있던 탐사도 이어진다", listOf(Expedition("kingfisher_001", true, T0 + 60_000)), s.expeditions)
        assertEquals(15, s.goalIndex); assertEquals(812L, s.lightsCollected); assertEquals(T0 - 5_000, s.lastDailyBonusClaimedAtMillis)
        // 새로 생긴 것은 비어 있고, 처음 하는 사람의 이야기가 아니라 둘러보기가 나온다.
        assertTrue(s.sights.isEmpty() && s.families.isEmpty()); assertFalse(s.valleySeen); assertFalse(HavenViewModel.isFresh(s))
        // 회복하던 동물은 충분히 쉰 것으로 보아 기다리지 않고 바로 돌볼 수 있다.
        assertEquals(Recovery.HELD, Recovery.ready(s.protectedAnimals[2], T0))

        // 1.0.0에서 이어 놀고 저장한 뒤 다시 읽는다.
        val clock = TimeProvider { T0 + 61_000 }; val repository = GameRepository(store, clock)
        val before = HavenEconomy.production(s)
        assertTrue(repository.supportAnimalRecovery("deer_001") > 0)
        assertTrue(repository.returnToWild("fox_001"))
        assertTrue(repository.recordSight("rabbit_001.run"))
        assertTrue(repository.startExpedition("squirrel_001", careful = false) || repository.startExpedition("hedgehog_001", careful = false))
        repository.markValleySeen()
        val again = store.load()
        assertEquals(8, again.protectedAnimals[2].recoveryStage); assertEquals(T0 + 61_000, again.protectedAnimals[1].returnedToWildAt)
        assertEquals(setOf("rabbit_001.run"), again.sights); assertEquals(2, again.expeditions.size); assertTrue(again.valleySeen)
        assertTrue(HavenEconomy.production(again) > before)

        // 혹시 0.8.0으로 되돌아가도 읽을 수 있는 형식이 남아 있다: 앞의 네 칸과 첫 탐사.
        val raw = ProtectedAnimalCodec.encode(again.protectedAnimals).split('|').map { it.split(':') }
        assertEquals(listOf("deer_001", "8", "${T0 - 700}"), raw[2].take(3)); assertEquals("${T0 - 100}", raw[0][3]); assertTrue(raw[2].getOrElse(3) { "" }.isEmpty())
    }

    @Test
    fun boughtAdRemovalAndTodaysExtrasStay() {
        val kept = context.getSharedPreferences("store", Context.MODE_PRIVATE)
        val today = localDay(System.currentTimeMillis())
        kept.edit().putBoolean("noads", true).putLong("extras_day", today).putInt("extras_used", 4).commit()
        assertEquals(Offer.Owned, PlayShop(context, AdExtras.kept(context)).offer)
        assertEquals(DailyCount.PER_DAY - 4, DailyCount(AdExtras.kept(context)).left)
    }

    @Test
    fun restIsKeptForAnimalsInCareOnly() {
        val animals = listOf(ProtectedAnimal("fox_001", 5, T0, restFrom = T0 + 7), ProtectedAnimal("rabbit_001", 20, T0, T0 + 1))
        assertEquals(animals, ProtectedAnimalCodec.decode(ProtectedAnimalCodec.encode(animals)))
        assertEquals("rabbit_001:20:$T0:${T0 + 1}", ProtectedAnimalCodec.encode(animals).split('|')[1])
    }
}
