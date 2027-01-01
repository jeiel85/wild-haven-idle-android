package com.jeiel85.wildhavenidle.data.repository

import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.dailybonus.DailyBonusRules
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.Expedition
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Families
import com.jeiel85.wildhavenidle.domain.haven.FieldNotes
import com.jeiel85.wildhavenidle.domain.haven.Goals
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenEconomy
import com.jeiel85.wildhavenidle.domain.haven.HavenHomes
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.domain.haven.Trails
import com.jeiel85.wildhavenidle.domain.offline.OfflineSettlement
import com.jeiel85.wildhavenidle.domain.usecase.CheckUnlockConditionsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 탐사 한 번의 결과. */
data class ExpeditionResult(val animalId: String, val traces: Int, val joined: Boolean)

class GameRepository(
    private val localDataStore: GameStateStore,
    private val timeProvider: TimeProvider,
) {
    val gameState: Flow<GameState> = localDataStore.gameState
    private val checkUnlockConditions = CheckUnlockConditionsUseCase()

    /**
     * 모든 변경은 [mutate] 안에서 "읽기 → 계산 → 저장"을 한 덩어리로 실행한다.
     * 1초 패시브 틱과 업그레이드·일일 보너스가 동시에 돌 때, 늦게 끝난 쪽이 먼저 읽은
     * 옛 상태로 저장해 다른 쪽 결과(레벨·차감·수령 기록)를 덮어쓰지 않게 한다.
     * Activity가 다시 만들어지면 저장소 인스턴스가 새로 생기므로 잠금은 프로세스 전역으로 둔다.
     */
    private suspend fun <T> mutate(block: suspend (current: GameState, now: Long) -> T): T =
        stateMutex.withLock {
            block(localDataStore.load(), timeProvider.nowMillis())
        }

    /**
     * 저장 시각은 뒤로 가지 않는다. 기기 시계를 앞당겨 오프라인 보상을 받은 뒤 되돌리고,
     * 다시 앞당기는 식으로 8시간 보상을 반복해서 받는 것을 막는다.
     * (시계를 되돌린 동안에는 실제 시간이 마지막 저장 시각을 지날 때까지 오프라인 보상이 쌓이지 않는다.)
     */
    private fun nextSavedAt(current: GameState, now: Long): Long = maxOf(current.lastSavedAt, now)

    /**
     * 앞선 시계로 남긴 때를 지금으로 당긴다. 그대로 두면 시계를 바로잡은 뒤 그때가 올 때까지 동물은 계속 쉬고 탐사는 돌아오지 않는다.
     * 시계가 맞는 기기에서는 쉼의 시작도 돌아간 날도 지금보다 늦지 않으므로 아무것도 바뀌지 않는다.
     */
    private fun notAhead(state: GameState, now: Long): GameState = state.copy(
        protectedAnimals = state.protectedAnimals.map { a -> a.copy(restFrom = minOf(a.restFrom, now), returnedToWildAt = a.returnedToWildAt?.let { minOf(it, now) }) },
        expeditions = state.expeditions.map { e -> Trails.of(e.animalId)?.let { e.copy(endsAt = minOf(e.endsAt, now + Trails.seconds(it, e.careful) * 1000L)) } ?: e },
    )

    suspend fun applyOfflineRewardIfNeeded(): Double = settleOfflineReward().reward

    /**
     * 마지막 저장 시각부터 지금까지의 생산분(8시간부터, 보호구역을 정비하면 12시간까지)을 더하고 저장 시각을 지금으로 옮긴다.
     * 화면이 다시 보일 때마다 호출한다. 백그라운드에서 프로세스가 멈췄다 살아난 경우에도
     * 그 사이 시간이 여기서 정산된다.
     */
    suspend fun settleOfflineReward(): OfflineSettlement = mutate { current, now ->
        val productionPerSecond = HavenEconomy.production(current)
        val offlineReward = BalanceCalculator.calculateOfflineReward(
            lastSavedAt = current.lastSavedAt,
            now = now,
            productionPerSecond = productionPerSecond,
            maxOfflineMillis = BalanceCalculator.offlineLimitMillis(current.sanctuaryLevel),
        )

        var updated = notAhead(current, now).copy(lastSavedAt = nextSavedAt(current, now))
        if (offlineReward > 0.0) {
            updated = updated.copy(carePoint = current.carePoint + offlineReward)
        }
        val final = applyUnlocks(updated, now)
        localDataStore.save(final)

        // now > lastSavedAt인데 뺄셈이 음수면 Long 오버플로(손상된 저장 시각 등)다.
        val awayMillis = if (now <= current.lastSavedAt) {
            0L
        } else {
            (now - current.lastSavedAt).let { if (it < 0L) Long.MAX_VALUE else it }
        }
        OfflineSettlement(reward = offlineReward, awayMillis = awayMillis)
    }

    /**
     * 화면을 보는 동안 [millis]마다 부른다. 생산분 [delta]를 더하고, 지켜보는 동물 [company]의 쉼을 앞당긴다.
     * 한 번의 저장으로 끝낸다.
     */
    suspend fun tick(delta: Double, company: String?, millis: Long) = mutate { current, now ->
        localDataStore.save(
            applyUnlocks(
                current.copy(
                    carePoint = current.carePoint + delta.coerceAtLeast(0.0),
                    protectedAnimals = if (company == null) current.protectedAnimals else current.protectedAnimals.map {
                        if (it.animalId == company && it.returnedToWildAt == null) it.copy(restFrom = Recovery.soothed(it, millis, now)) else it
                    },
                    lastSavedAt = nextSavedAt(current, now),
                ),
                now,
            ),
        )
    }

    suspend fun addCarePoint(delta: Double) {
        if (delta <= 0.0) return

        mutate { current, now ->
            val updated = current.copy(
                carePoint = current.carePoint + delta,
                lastSavedAt = nextSavedAt(current, now),
            )
            val final = applyUnlocks(updated, now)
            localDataStore.save(final)
        }
    }

    suspend fun supportAnimalRecovery(animalId: String): Long = mutate { current, now ->
        val definition = AnimalDefinitions.mvpAnimals.first { it.id == animalId }
        val animal = current.protectedAnimals.first { it.animalId == animalId }
        val cost = BalanceCalculator.calculateRecoverySupportCost(
            baseCost = BalanceCalculator.getRecoveryBaseCost(definition, current.unlockedHabitatIds),
            currentRecoveryStage = animal.recoveryStage,
        )

        if (current.carePoint < cost) return@mutate 0L

        val maxStage = definition.maxRecoveryStage
        if (animal.recoveryStage >= maxStage) return@mutate 0L
        // 다 쉬기 전에는 돌보지 않는다.
        if (Recovery.ready(animal, now) < 1) return@mutate 0L

        val updatedAnimals = current.protectedAnimals.map { protected ->
            if (protected.animalId == animalId) {
                protected.copy(recoveryStage = protected.recoveryStage + 1, restFrom = Recovery.after(protected, now))
            } else {
                protected
            }
        }

        val updated = current.copy(
            carePoint = current.carePoint - cost,
            protectedAnimals = updatedAnimals,
            lastSavedAt = nextSavedAt(current, now),
        )
        val final = applyUnlocks(updated, now)
        localDataStore.save(final)

        cost
    }

    /**
     * 회복을 마친(최대 단계) 동물을 야생으로 돌려보낸다. 비용은 없고 되돌릴 수 없다.
     * 돌아간 동물도 보호 목록에 남아 생산 기여와 해금 조건 계산에 그대로 포함된다.
     *
     * @return 이번 호출로 복귀 처리했으면 true. 아직 회복 중이거나 이미 복귀했으면 false.
     */
    suspend fun returnToWild(animalId: String): Boolean = mutate { current, now ->
        val definition = AnimalDefinitions.mvpAnimals.firstOrNull { it.id == animalId }
            ?: return@mutate false
        val animal = current.protectedAnimals.firstOrNull { it.animalId == animalId }
            ?: return@mutate false

        if (animal.returnedToWildAt != null) return@mutate false
        if (animal.recoveryStage < definition.maxRecoveryStage) return@mutate false

        val updatedAnimals = current.protectedAnimals.map { protected ->
            if (protected.animalId == animalId) {
                protected.copy(returnedToWildAt = now)
            } else {
                protected
            }
        }

        localDataStore.save(
            current.copy(
                protectedAnimals = updatedAnimals,
                lastSavedAt = nextSavedAt(current, now),
            ),
        )

        true
    }

    /** 지켜보다 담은 순간을 기록한다. 처음 담은 것만 센다. */
    suspend fun recordSight(sightId: String): Boolean = mutate { current, now ->
        val sight = FieldNotes.find(sightId) ?: return@mutate false
        if (sightId in current.sights || current.protectedAnimals.none { it.animalId == sight.animalId }) return@mutate false
        localDataStore.save(current.copy(sights = current.sights + sightId, lastSavedAt = nextSavedAt(current, now)))
        true
    }

    /** 야생으로 돌아간 동물의 다음 소식을 받는다. @return 받은 소식의 차례, 아직이면 0 */
    suspend fun welcomeFamily(animalId: String): Int = mutate { current, now ->
        val habitat = HavenHomes.of(animalId)
        val next = Families.next(current, animalId, habitat, now)?.takeIf { it.ready } ?: return@mutate 0
        localDataStore.save(current.copy(families = current.families + (animalId to next.level), lastSavedAt = nextSavedAt(current, now)))
        next.level
    }

    suspend fun markValleySeen() {
        mutate { current, now -> if (!current.valleySeen) localDataStore.save(current.copy(valleySeen = true, lastSavedAt = nextSavedAt(current, now))) }
    }

    suspend fun upgradeSanctuary(): Long = mutate { current, now ->
        val cost = BalanceCalculator.calculateSanctuaryUpgradeCost(current.sanctuaryLevel)

        if (current.carePoint < cost) return@mutate 0L

        val updated = current.copy(
            carePoint = current.carePoint - cost,
            sanctuaryLevel = current.sanctuaryLevel + 1,
            lastSavedAt = nextSavedAt(current, now),
        )
        val final = applyUnlocks(updated, now)
        localDataStore.save(final)

        cost
    }

    suspend fun addProtectedAnimal(animalId: String): Boolean = mutate { current, now ->
        val alreadyProtected = current.protectedAnimals.any { it.animalId == animalId }
        if (alreadyProtected) return@mutate false

        val newAnimal = ProtectedAnimal(
            animalId = animalId,
            recoveryStage = 1,
            protectedAt = now,
            restFrom = Recovery.fresh(animalId, now),
        )

        localDataStore.save(
            current.copy(
                protectedAnimals = current.protectedAnimals + newAnimal,
                discoveredAnimalIds = current.discoveredAnimalIds + animalId,
                lastSavedAt = nextSavedAt(current, now),
            ),
        )

        true
    }

    /** 모은 빛 [count]개를 [amount]만큼의 포인트로 더한다. */
    suspend fun collectLights(amount: Double, count: Int) = mutate { current, now ->
        localDataStore.save(
            applyUnlocks(
                current.copy(
                    carePoint = current.carePoint + amount,
                    lightsCollected = current.lightsCollected + count,
                    lastSavedAt = nextSavedAt(current, now),
                ),
                now,
            ),
        )
    }

    /** 시설을 [count]번 가꾼다. 포인트가 모자라거나 서식지가 닫혀 있으면 아무 일도 없다. @return 가꾼 횟수 */
    suspend fun upgradeFacility(facility: Facility, count: Int): Int = mutate { current, now ->
        val level = current.facilities[facility.id] ?: 0
        val cost = facility.cost(level, count)
        if (count < 1 || facility.habitat.id !in current.unlockedHabitatIds || current.carePoint < cost) return@mutate 0
        localDataStore.save(
            applyUnlocks(
                current.copy(
                    carePoint = current.carePoint - cost,
                    facilities = current.facilities + (facility.id to level + count),
                    lastSavedAt = nextSavedAt(current, now),
                ),
                now,
            ),
        )
        count
    }

    suspend fun openHabitat(habitat: Habitat): Boolean = mutate { current, now ->
        if (habitat.id in current.unlockedHabitatIds || current.carePoint < habitat.openCost || current.protectedAnimals.size < habitat.openAnimals) {
            return@mutate false
        }
        localDataStore.save(
            current.copy(
                carePoint = current.carePoint - habitat.openCost,
                unlockedHabitatIds = current.unlockedHabitatIds + habitat.id,
                lastSavedAt = nextSavedAt(current, now),
            ),
        )
        true
    }

    /** 구조 신호를 따라 나선다. 서식지마다 한 곳씩 갈 수 있다. */
    suspend fun startExpedition(animalId: String, careful: Boolean): Boolean = mutate { current, now ->
        val trail = Trails.open(current).find { it.animalId == animalId }
        if (trail == null || trail.habitat in Trails.busy(current)) return@mutate false
        localDataStore.save(
            current.copy(
                expeditions = current.expeditions + Expedition(animalId, careful, now + Trails.seconds(trail, careful) * 1000L),
                lastSavedAt = nextSavedAt(current, now),
            ),
        )
        true
    }

    /** 남은 탐사 시간을 절반으로 줄인다. 광고를 보는 동안에도 탐사는 흐르므로, 줄이는 몫은 단추를 누른 때([askedAt])를 기준으로 셈한다. */
    suspend fun shortenExpedition(animalId: String, askedAt: Long = Long.MAX_VALUE): Boolean = mutate { current, now ->
        val out = current.expeditions.find { it.animalId == animalId && now < it.endsAt } ?: return@mutate false
        val sooner = out.copy(endsAt = out.endsAt - (out.endsAt - minOf(askedAt, now)) / 2)
        localDataStore.save(current.copy(expeditions = current.expeditions.map { if (it === out) sooner else it }, lastSavedAt = nextSavedAt(current, now)))
        true
    }

    /** 돌아온 탐사의 흔적을 더한다. 흔적이 다 모이면 그 동물이 합류한다. */
    suspend fun finishExpedition(animalId: String): ExpeditionResult? = mutate { current, now ->
        val done = current.expeditions.find { it.animalId == animalId && now >= it.endsAt } ?: return@mutate null
        val trail = Trails.of(done.animalId)
        val total = (current.traces[done.animalId] ?: 0) + Trails.found(done.careful)
        val joined = trail != null && total >= trail.traces && current.protectedAnimals.none { it.animalId == done.animalId }
        val updated = current.copy(
            expeditions = current.expeditions - done,
            traces = if (joined) current.traces - done.animalId else current.traces + (done.animalId to total),
            protectedAnimals = if (joined) current.protectedAnimals + ProtectedAnimal(done.animalId, 1, now, restFrom = Recovery.fresh(done.animalId, now)) else current.protectedAnimals,
            discoveredAnimalIds = if (joined) current.discoveredAnimalIds + done.animalId else current.discoveredAnimalIds,
            lastSavedAt = nextSavedAt(current, now),
        )
        localDataStore.save(applyUnlocks(updated, now))
        ExpeditionResult(done.animalId, Trails.found(done.careful), joined)
    }

    /** 이룬 목표의 보상을 받고 다음 목표로 넘어간다. @return 받은 포인트, 아직 못 이뤘으면 0 */
    suspend fun claimGoal(): Double = mutate { current, now ->
        val goal = Goals.current(current)?.takeIf { it.isMet(current) } ?: return@mutate 0.0
        val reward = maxOf(goal.reward, HavenEconomy.production(current) * Goals.REWARD_SECONDS)
        localDataStore.save(
            applyUnlocks(
                current.copy(
                    carePoint = current.carePoint + reward,
                    goalIndex = current.goalIndex + 1,
                    lastSavedAt = nextSavedAt(current, now),
                ),
                now,
            ),
        )
        reward
    }

    suspend fun resetData() {
        mutate { _, now ->
            localDataStore.save(GameState.initial(now))
        }
    }

    suspend fun markOnboardingCompleted() {
        mutate { current, now ->
            if (current.onboardingCompleted) return@mutate

            localDataStore.save(
                current.copy(
                    onboardingCompleted = true,
                    lastSavedAt = nextSavedAt(current, now),
                ),
            )
        }
    }

    /**
     * 오늘의 일일 보호 활동 보상을 수령한다. 자격이 없으면 0.0 반환(아무 변화 없음).
     * 보상량은 현재 생산량 기반으로 계산되며 carePoint에 즉시 추가된다.
     */
    suspend fun claimDailyBonus(): Double = mutate { current, now ->
        if (!DailyBonusRules.isEligible(current.lastDailyBonusClaimedAtMillis, now)) {
            return@mutate 0.0
        }

        val productionPerSecond = HavenEconomy.production(current)
        val reward = DailyBonusRules.computeReward(productionPerSecond)

        val updated = current.copy(
            carePoint = current.carePoint + reward,
            lastDailyBonusClaimedAtMillis = now,
            lastSavedAt = nextSavedAt(current, now),
        )
        val final = applyUnlocks(updated, now)
        localDataStore.save(final)

        reward
    }

    private fun applyUnlocks(state: GameState, now: Long): GameState {
        val productionPerSecond = HavenEconomy.production(state)

        val newlyUnlocked = checkUnlockConditions(
            gameState = state,
            definitions = AnimalDefinitions.mvpAnimals,
            productionPerSecond = productionPerSecond,
        )

        if (newlyUnlocked.isEmpty()) return state

        var updated = state
        for (animalId in newlyUnlocked) {
            updated = updated.copy(
                protectedAnimals = updated.protectedAnimals + ProtectedAnimal(
                    animalId = animalId,
                    recoveryStage = 1,
                    protectedAt = now,
                    restFrom = Recovery.fresh(animalId, now),
                ),
                discoveredAnimalIds = updated.discoveredAnimalIds + animalId,
            )
        }

        return updated
    }

    private companion object {
        val stateMutex = Mutex()
    }
}
