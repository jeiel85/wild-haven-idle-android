package com.jeiel85.wildhavenidle.renew

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.Sight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/** 화면을 덮고 보여 줄 만한 순간. 겹치면 차례로 나온다. */
sealed interface Moment {
    data class Away(val points: Double, val millis: Long) : Moment
    data class Joined(val animalId: String) : Moment
    data class Released(val animalId: String) : Moment
    data class Opened(val habitat: Habitat) : Moment
    /** 야생으로 돌아간 동물의 [level]번째 소식. */
    data class News(val animalId: String, val level: Int) : Moment
    /** 처음 시작하는 사람에게 한 번, 이전 판에서 온 사람에게 한 번. */
    data object Intro : Moment
    data object Welcome : Moment
    /** 열일곱 마리가 모두 돌아갔다. */
    data object Finale : Moment
}

/** 잠깐 스쳐 가는 알림과 소리. */
sealed interface Beat {
    data class Built(val facility: Facility, val milestone: Boolean) : Beat
    data object Supported : Beat
    data object SanctuaryBuilt : Beat
    data class TracesFound(val animalId: String, val count: Int) : Beat
    data class GoalClaimed(val reward: Double) : Beat
    data class DailyClaimed(val reward: Double) : Beat
    data class AwayDoubled(val reward: Double) : Beat
    data class SightKept(val sight: Sight) : Beat
}

class HavenViewModel(
    private val repository: GameRepository,
    private val clock: TimeProvider,
) : ViewModel() {

    /** 저장 데이터를 읽기 전에는 null. */
    val state: StateFlow<GameState?> = repository.gameState
        .map<GameState, GameState?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 모았지만 아직 저장하지 않은 빛. 화면의 포인트에는 바로 더해 보여 준다. */
    private val _pending = MutableStateFlow(0.0)
    val pending: StateFlow<Double> = _pending.asStateFlow()
    private var pendingCount = 0
    private var flushJob: Job? = null

    private val _moments = MutableStateFlow<List<Moment>>(emptyList())
    val moments: StateFlow<List<Moment>> = _moments.asStateFlow()

    private val _beats = MutableSharedFlow<Beat>(extraBufferCapacity = 16)
    val beats: SharedFlow<Beat> = _beats.asSharedFlow()

    private val _flutterUntil = MutableStateFlow(0L)
    val flutterUntil: StateFlow<Long> = _flutterUntil.asStateFlow()

    /** 지금 곁에서 지켜보는 동물. 회복 중인 동물은 그동안 더 빨리 쉰다. */
    private val _company = MutableStateFlow<String?>(null)
    val company: StateFlow<String?> = _company.asStateFlow()

    private var known: Set<String>? = null

    init {
        viewModelScope.launch {
            // 포인트로 만나든 흔적으로 만나든, 새로 합류한 동물은 여기서 한 번씩 소개한다.
            repository.gameState.collect { current ->
                if (known == null && !current.valleySeen) push(if (isFresh(current)) Moment.Intro else Moment.Welcome)
                val ids = current.protectedAnimals.map { it.animalId }.toSet()
                known?.let { before -> (ids - before).forEach { push(Moment.Joined(it)) } }
                known = ids
            }
        }
    }

    fun now(): Long = clock.nowMillis()
    fun keepCompany(animalId: String?) { _company.value = animalId }

    private fun push(moment: Moment) = _moments.update { it + moment }
    fun dismissMoment() {
        val done = _moments.value.firstOrNull()
        _moments.update { it.drop(1) }
        if (done == Moment.Intro || done == Moment.Welcome) act("markValleySeen") { repository.markValleySeen() }
    }

    /** 저장 I/O 오류는 이번 동작만 건너뛴다. 저장 데이터는 덮어쓰지 않는다. */
    private suspend fun <T> guarded(name: String, action: suspend () -> T): T? =
        try {
            action()
        } catch (error: IOException) {
            Log.w(TAG, "Skipped $name: game state I/O failed", error)
            null
        }

    private fun act(name: String, action: suspend () -> Unit) {
        viewModelScope.launch { guarded(name, action) }
    }

    fun flutterMultiplier(): Double = if (now() < _flutterUntil.value) HavenEconomy.FLUTTER_MULTIPLIER else 1.0

    /** 화면이 보이는 동안만 돈다. 다시 보일 때마다 떠나 있던 시간을 먼저 정산한다. */
    suspend fun runWhileVisible() {
        guarded("offline reward") { repository.settleOfflineReward() }?.let { settled ->
            if (settled.shouldAnnounce) {
                _moments.update { queue ->
                    // 안내를 닫지 않은 채 다시 다녀오면 합쳐서 보여 준다.
                    val before = queue.filterIsInstance<Moment.Away>().firstOrNull()
                    listOf(Moment.Away(settled.reward + (before?.points ?: 0.0), settled.awayMillis + (before?.millis ?: 0L))) +
                        queue.filterNot { it is Moment.Away }
                }
            }
        }
        while (true) {
            delay(1_000)
            val rate = state.value?.let { HavenEconomy.production(it) } ?: continue
            guarded("passive tick") { repository.tick(rate * flutterMultiplier(), _company.value, 1_000) }
        }
    }

    /** 빛 하나를 모은다. @return 더해진 포인트 */
    fun collectLight(chain: Int, golden: Boolean): Double {
        val current = state.value ?: return 0.0
        val value = HavenEconomy.lightValue(HavenEconomy.production(current), chain) *
            flutterMultiplier() * (if (golden) GOLDEN_LIGHT else 1.0)
        _pending.update { it + value }
        pendingCount++
        if (flushJob?.isActive != true) {
            // 잇달아 모으는 동안 매번 디스크에 쓰지 않도록 묶어서 저장한다.
            flushJob = viewModelScope.launch {
                // 저장하는 사이에 더 모은 빛도 이 작업이 이어서 저장한다.
                while (pendingCount > 0) {
                    delay(250)
                    val amount = _pending.value
                    val count = pendingCount
                    // 저장에 실패하면 모은 빛을 그대로 두고, 다음에 모을 때 함께 저장한다.
                    guarded("collectLights") { repository.collectLights(amount, count) } ?: break
                    pendingCount -= count
                    _pending.update { (it - amount).coerceAtLeast(0.0) }
                }
            }
        }
        return value
    }

    fun catchFlutter() { _flutterUntil.value = now() + HavenEconomy.FLUTTER_SECONDS * 1_000L }

    fun upgrade(facility: Facility, count: Int) = act("upgradeFacility") {
        val before = state.value?.facilities?.get(facility.id) ?: 0
        val built = repository.upgradeFacility(facility, count)
        if (built > 0) {
            _beats.tryEmit(Beat.Built(facility, Facility.milestonesPassed(before + built) > Facility.milestonesPassed(before)))
        }
    }

    fun upgradeSanctuary() = act("upgradeSanctuary") {
        if (repository.upgradeSanctuary() > 0) _beats.tryEmit(Beat.SanctuaryBuilt)
    }

    fun support(animalId: String) = act("supportAnimalRecovery") {
        if (repository.supportAnimalRecovery(animalId) > 0) _beats.tryEmit(Beat.Supported)
    }

    fun release(animalId: String) = act("returnToWild") {
        if (!repository.returnToWild(animalId)) return@act
        push(Moment.Released(animalId))
        if (repository.gameState.first().protectedAnimals.count { it.returnedToWildAt != null } == AnimalDefinitions.mvpAnimals.size) push(Moment.Finale)
    }

    /** 야생에서 온 소식을 받는다. */
    fun welcomeNews(animalId: String) = act("welcomeFamily") {
        val level = repository.welcomeFamily(animalId)
        if (level > 0) push(Moment.News(animalId, level))
    }

    fun keepSight(sight: Sight) = act("recordSight") { if (repository.recordSight(sight.id)) _beats.tryEmit(Beat.SightKept(sight)) }

    fun openHabitat(habitat: Habitat) = act("openHabitat") {
        if (repository.openHabitat(habitat)) push(Moment.Opened(habitat))
    }

    fun explore(animalId: String, careful: Boolean) = act("startExpedition") { repository.startExpedition(animalId, careful) }

    fun shortenExpedition(animalId: String, askedAt: Long) = act("shortenExpedition") { repository.shortenExpedition(animalId, askedAt) }

    /** 자리를 비운 동안 쌓인 만큼을 한 번 더 받고 그 안내를 닫는다. */
    fun doubleAway() = act("doubleAway") {
        val away = _moments.value.filterIsInstance<Moment.Away>().firstOrNull() ?: return@act
        // 저장에 실패하면 안내가 남아 있어 다시 받을 수 있다.
        repository.addCarePoint(away.points)
        _moments.update { queue -> queue.filterNot { it is Moment.Away } }
        _beats.tryEmit(Beat.AwayDoubled(away.points))
    }

    fun finishExpedition(animalId: String) = act("finishExpedition") {
        val result = repository.finishExpedition(animalId) ?: return@act
        if (!result.joined) _beats.tryEmit(Beat.TracesFound(result.animalId, result.traces))
    }

    fun claimGoal() = act("claimGoal") {
        val reward = repository.claimGoal()
        if (reward > 0) _beats.tryEmit(Beat.GoalClaimed(reward))
    }

    fun claimDaily() = act("claimDailyBonus") {
        val reward = repository.claimDailyBonus()
        if (reward > 0) _beats.tryEmit(Beat.DailyClaimed(reward.toDouble()))
    }

    fun reset() = act("resetData") {
        _moments.value = emptyList()
        _company.value = null
        known = null
        repository.resetData()
        _flutterUntil.value = 0L
    }

    companion object {
        private const val TAG = "HavenViewModel"
        const val GOLDEN_LIGHT = 10.0

        /** 아직 아무것도 하지 않은 저장인지. 0.8.0까지의 저장에는 [GameState.valleySeen]이 없어 이것으로 가른다. */
        fun isFresh(state: GameState): Boolean = state.lightsCollected == 0L && state.facilities.isEmpty() && state.sanctuaryLevel == 1 &&
            state.protectedAnimals.size <= 1 && state.protectedAnimals.all { it.recoveryStage <= 1 }

        fun factory(repository: GameRepository, clock: TimeProvider) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HavenViewModel(repository, clock) as T
        }
    }
}
