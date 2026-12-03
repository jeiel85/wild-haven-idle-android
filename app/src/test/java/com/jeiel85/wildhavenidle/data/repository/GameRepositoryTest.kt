package com.jeiel85.wildhavenidle.data.repository

import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

private const val HOUR = 60 * 60 * 1000L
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
}
