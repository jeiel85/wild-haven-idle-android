package com.jeiel85.wildhavenidle.data.repository

import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

private const val MINUTE = 60 * 1000L
private const val HOUR = 60 * MINUTE
private const val T0 = 1_700_000_000_000L

/** 실제 DataStore처럼 읽기·쓰기 사이에 다른 코루틴이 끼어들 수 있게 yield 하는 메모리 저장소. */
private class FakeGameStateStore(initial: GameState) : GameStateStore {
    val state = MutableStateFlow(initial)
    var failLoad = false
    var saveCount = 0

    override val gameState: Flow<GameState> = state

    override suspend fun load(): GameState {
        yield()
        if (failLoad) throw IOException("disk read failed")
        return state.value
    }

    override suspend fun save(gameState: GameState) {
        yield()
        saveCount++
        state.value = gameState
    }
}

private class MutableClock(var now: Long) : com.jeiel85.wildhavenidle.core.time.TimeProvider {
    override fun nowMillis(): Long = now
}

private fun productionOf(state: GameState): Double =
    BalanceCalculator.calculateTotalProductionPerSecond(
        sanctuaryLevel = state.sanctuaryLevel,
        protectedAnimals = state.protectedAnimals,
        definitions = AnimalDefinitions.mvpAnimals,
    )

class GameRepositoryTest {

    @Test
    fun concurrentTickDoesNotRevertSanctuaryUpgrade() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0).copy(carePoint = 1_000.0))
        val repository = GameRepository(store, MutableClock(T0))

        val upgrade = launch { repository.upgradeSanctuary() }
        val tick = launch { repository.addCarePoint(1.0) }
        upgrade.join()
        tick.join()

        val saved = store.state.value
        assertEquals(2, saved.sanctuaryLevel)
        assertEquals(1_000.0 - 200.0 + 1.0, saved.carePoint, 0.0001)
    }

    @Test
    fun concurrentTickDoesNotEraseDailyBonusClaim() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0))
        val repository = GameRepository(store, MutableClock(T0))

        var reward = 0.0
        val claim = launch { reward = repository.claimDailyBonus() }
        val tick = launch { repository.addCarePoint(1.0) }
        claim.join()
        tick.join()

        val saved = store.state.value
        assertNotNull(saved.lastDailyBonusClaimedAtMillis)
        assertEquals(reward + 1.0, saved.carePoint, 0.0001)
        assertEquals(0.0, repository.claimDailyBonus(), 0.0)
    }

    @Test
    fun clockRollbackDoesNotAllowRepeatedOfflineReward() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0))
        val clock = MutableClock(T0 + 8 * HOUR)
        val repository = GameRepository(store, clock)

        assertTrue(repository.applyOfflineRewardIfNeeded() > 0.0)

        // 시계를 원래대로 되돌린 뒤 다시 8시간 앞당겨도 같은 구간 보상을 또 받지 않는다.
        clock.now = T0
        assertEquals(0.0, repository.applyOfflineRewardIfNeeded(), 0.0)
        assertEquals(T0 + 8 * HOUR, store.state.value.lastSavedAt)

        clock.now = T0 + 8 * HOUR
        assertEquals(0.0, repository.applyOfflineRewardIfNeeded(), 0.0)

        // 실제 시간이 마지막 저장 시각을 지나면 그 뒤 경과분만 다시 쌓인다.
        clock.now = T0 + 9 * HOUR
        assertTrue(repository.applyOfflineRewardIfNeeded() > 0.0)
    }

    @Test
    fun readFailureDoesNotOverwriteSaveWithInitialState() = runBlocking {
        val progressed = GameState.initial(T0).copy(carePoint = 5_000.0, sanctuaryLevel = 4)
        val store = FakeGameStateStore(progressed)
        store.failLoad = true
        val repository = GameRepository(store, MutableClock(T0 + HOUR))

        try {
            repository.addCarePoint(1.0)
            fail("읽기 실패가 호출자에게 전달되어야 한다")
        } catch (expected: IOException) {
            // 기대한 동작
        }

        assertEquals(0, store.saveCount)
        assertEquals(progressed, store.state.value)
    }

    @Test
    fun timeAwayAfterTheLastTickIsSettledOnReturn() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0))
        val clock = MutableClock(T0)
        val repository = GameRepository(store, clock)
        val rate = productionOf(store.state.value)

        // 화면이 보이는 동안의 마지막 1초 틱.
        clock.now = T0 + 1_000L
        repository.addCarePoint(rate)
        val pointsAfterTick = store.state.value.carePoint

        // 틱 없이(백그라운드에서 프로세스가 멈춘 채) 10분이 지난 뒤 화면이 다시 보인다.
        clock.now = T0 + 1_000L + 10 * MINUTE
        val settlement = repository.settleOfflineReward()

        assertEquals(10 * MINUTE, settlement.awayMillis)
        assertEquals(rate * 600.0, settlement.reward, 0.0001)
        assertEquals(pointsAfterTick + rate * 600.0, store.state.value.carePoint, 0.0001)
        assertTrue(settlement.shouldAnnounce)

        // 같은 구간을 두 번 주지 않는다.
        val again = repository.settleOfflineReward()
        assertEquals(0.0, again.reward, 0.0)
        assertEquals(0L, again.awayMillis)
        assertFalse(again.shouldAnnounce)
    }

    @Test
    fun shortAbsenceIsSettledWithoutAnnouncement() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0))
        val clock = MutableClock(T0 + 5_000L)
        val repository = GameRepository(store, clock)
        val rate = productionOf(store.state.value)

        val settlement = repository.settleOfflineReward()

        assertEquals(rate * 5.0, settlement.reward, 0.0001)
        assertEquals(rate * 5.0, store.state.value.carePoint, 0.0001)
        assertFalse(settlement.shouldAnnounce)
    }

    @Test
    fun settlementIsCappedAtEightHoursButReportsTheRealAbsence() = runBlocking {
        val store = FakeGameStateStore(GameState.initial(T0))
        val clock = MutableClock(T0 + 20 * HOUR)
        val repository = GameRepository(store, clock)
        val rate = productionOf(store.state.value)

        val settlement = repository.settleOfflineReward()

        assertEquals(rate * 8 * 3600.0, settlement.reward, 0.0001)
        assertEquals(20 * HOUR, settlement.awayMillis)
        assertEquals(T0 + 20 * HOUR, store.state.value.lastSavedAt)
    }

    @Test
    fun returnToWildNeedsFullRecoveryAndHappensOnce() = runBlocking {
        val almostRecovered = GameState.initial(T0).copy(
            protectedAnimals = listOf(ProtectedAnimal("rabbit_001", recoveryStage = 19, protectedAt = T0)),
        )
        val store = FakeGameStateStore(almostRecovered)
        val clock = MutableClock(T0 + HOUR)
        val repository = GameRepository(store, clock)

        assertFalse(repository.returnToWild("rabbit_001"))
        assertNull(store.state.value.protectedAnimals.single().returnedToWildAt)
        assertEquals(0, store.saveCount)

        store.state.value = almostRecovered.copy(
            protectedAnimals = listOf(ProtectedAnimal("rabbit_001", recoveryStage = 20, protectedAt = T0)),
        )
        assertTrue(repository.returnToWild("rabbit_001"))
        assertEquals(T0 + HOUR, store.state.value.protectedAnimals.single().returnedToWildAt)

        // 이미 돌아간 동물, 아직 합류하지 않은 동물, 없는 동물은 바뀌지 않는다.
        clock.now = T0 + 2 * HOUR
        assertFalse(repository.returnToWild("rabbit_001"))
        assertFalse(repository.returnToWild("lynx_001"))
        assertFalse(repository.returnToWild("unknown_999"))
        assertEquals(T0 + HOUR, store.state.value.protectedAnimals.single().returnedToWildAt)
        assertEquals(1, store.saveCount)
    }

    @Test
    fun returnedAnimalKeepsProducingAndTakesNoMoreSupport() = runBlocking {
        val recovered = GameState.initial(T0).copy(
            carePoint = 1_000_000.0,
            protectedAnimals = listOf(
                ProtectedAnimal("rabbit_001", recoveryStage = 20, protectedAt = T0),
                ProtectedAnimal("fox_001", recoveryStage = 3, protectedAt = T0),
            ),
        )
        val store = FakeGameStateStore(recovered)
        val repository = GameRepository(store, MutableClock(T0))
        val productionBefore = productionOf(recovered)

        assertTrue(repository.returnToWild("rabbit_001"))

        val afterReturn = store.state.value
        assertEquals(productionBefore, productionOf(afterReturn), 0.0001)
        assertEquals(2, afterReturn.protectedAnimals.size)
        assertEquals(1_000_000.0, afterReturn.carePoint, 0.0)

        // 복귀한 동물에게는 회복 지원이 더 들어가지 않고 포인트도 빠지지 않는다.
        assertEquals(0L, repository.supportAnimalRecovery("rabbit_001"))
        assertEquals(afterReturn, store.state.value)
    }
}
