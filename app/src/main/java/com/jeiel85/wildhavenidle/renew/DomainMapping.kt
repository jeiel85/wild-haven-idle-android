package com.jeiel85.wildhavenidle.renew

import com.jeiel85.wildhavenidle.data.model.AnimalDefinition
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.model.UnlockCondition
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions

/** 동물 한 마리를 화면에 보여 줄 때 필요한 값. */
data class WildlifeSubject(
    val id: String,
    val name: String,
    val nameEn: String = name,
    val rescueStory: String,
    /** 회복 정도 0~100. 야생으로 돌아간 동물은 100. */
    val currentRecovery: Int,
    val stage: Int,
    /** 이 동물이 지금 회복 단계에서 더하는 초당 보호 포인트. */
    val observationYield: Double,
    val currentStage: RecoveryStage,
    val isDiscovered: Boolean = false,
    /** 다음 회복 지원 값. 저장소가 실제로 빼는 값과 같다. */
    val supportCost: Long = 0L,
    /** 도감 번호(1부터). */
    val observationNumber: Int = 0,
    /** 아직 만나지 못한 동물을 만나는 방법. */
    val unlockHint: String = "",
    val unlockHintEn: String = "",
)

enum class RecoveryStage(val label: String, val labelEn: String) {
    RESCUED("막 구조했어요", "Just rescued"),
    REHABILITATING("회복하고 있어요", "Recovering"),
    READY_TO_RETURN("돌아갈 준비가 됐어요", "Ready to return"),
    RETURNED_TO_WILD("야생에서 지내요", "Living in the wild"),
}

/** 도메인 상태(`GameState`)를 화면이 쓰는 [WildlifeSubject]로 옮긴다. */
object DomainMapping {

    /** 만난 동물과 아직 만나지 못한 동물을 모두 도감 순서로 돌려준다. */
    fun buildWildlifeList(state: GameState): List<WildlifeSubject> {
        val protectedById = state.protectedAnimals.associateBy { it.animalId }
        return AnimalDefinitions.mvpAnimals.mapIndexed { index, def ->
            toWildlifeSubject(def, protectedById[def.id], observationNumber = index + 1, state.unlockedHabitatIds)
        }
    }

    /**
     * 홈 화면 가운데에 보여 줄 동물. 아직 보호구역에서 회복 중인 동물 가운데 먼저 합류한 동물을 고르고,
     * 모두 야생으로 돌아갔으면 첫 동물을 보여 준다.
     */
    fun showcaseAnimal(wildlife: List<WildlifeSubject>): WildlifeSubject? {
        val discovered = wildlife.filter { it.isDiscovered }
        return discovered.firstOrNull { it.currentStage != RecoveryStage.RETURNED_TO_WILD }
            ?: discovered.firstOrNull()
            ?: wildlife.firstOrNull()
    }

    private fun toWildlifeSubject(
        def: AnimalDefinition,
        protectedAnimal: ProtectedAnimal?,
        observationNumber: Int,
        unlockedHabitatIds: Set<String>,
    ): WildlifeSubject {
        val isDiscovered = protectedAnimal != null
        val stageValue = protectedAnimal?.recoveryStage ?: 0
        val maxStage = def.maxRecoveryStage
        val isReturned = protectedAnimal?.returnedToWildAt != null
        val percent = when {
            isReturned -> 100
            isDiscovered && maxStage > 0 ->
                ((stageValue.toDouble() / maxStage) * 100.0).toInt().coerceIn(0, 100)
            else -> 0
        }
        val recoveryStage = when {
            !isDiscovered -> RecoveryStage.RESCUED
            isReturned -> RecoveryStage.RETURNED_TO_WILD
            stageValue >= maxStage -> RecoveryStage.READY_TO_RETURN
            stageValue <= 1 -> RecoveryStage.RESCUED
            else -> RecoveryStage.REHABILITATING
        }
        val supportCost = if (isDiscovered && stageValue < maxStage) {
            BalanceCalculator.calculateRecoverySupportCost(
                baseCost = BalanceCalculator.getRecoveryBaseCost(def, unlockedHabitatIds),
                currentRecoveryStage = stageValue.coerceAtLeast(1),
            )
        } else {
            0L
        }
        return WildlifeSubject(
            id = def.id,
            name = def.nameKo,
            nameEn = def.nameEn,
            rescueStory = def.descriptionKo,
            currentRecovery = percent,
            stage = stageValue,
            // 미발견 동물은 합류 직후(1단계) 기여량을 보여 준다.
            observationYield = BalanceCalculator.calculateAnimalSupportBonus(def, stageValue.coerceAtLeast(1)),
            currentStage = recoveryStage,
            isDiscovered = isDiscovered,
            supportCost = supportCost,
            observationNumber = observationNumber,
            unlockHint = if (isDiscovered) "" else unlockHintFor(def.unlockCondition).first,
            unlockHintEn = if (isDiscovered) "" else unlockHintFor(def.unlockCondition).second,
        )
    }

    /** 만나는 조건을 읽을 수 있는 말(한국어, 영어)로 바꾼다. */
    private fun unlockHintFor(condition: UnlockCondition): Pair<String, String> = when (condition) {
        UnlockCondition.InitialAnimal -> "보호구역의 첫 구조 동물이에요" to "The first animal of the haven"
        is UnlockCondition.CarePointReached -> "보호 포인트를 ${condition.amount}만큼 모으면 만나요" to "Meets you at ${condition.amount} care points"
        is UnlockCondition.RecoveryStageReached -> animalFor(condition.animalId).let { a ->
            "${a.nameKo} 회복 ${condition.stage}단계가 되면 만나요" to "Meets you when the ${a.nameEn} reaches stage ${condition.stage}"
        }
        is UnlockCondition.TotalProductionReached ->
            "초당 생산이 %.1f이 되면 만나요".format(condition.productionPerSecond) to "Meets you at %.1f points per second".format(condition.productionPerSecond)
        UnlockCondition.TracesFound -> "구조 신호를 따라가 흔적을 모으면 만나요" to "Follow rescue signals and gather its tracks"
        is UnlockCondition.ProtectedAnimalCountReached -> "구조 동물이 ${condition.count}마리가 되면 만나요" to "Meets you at ${condition.count} rescued animals"
        is UnlockCondition.ReturnedCountReached ->
            "야생으로 ${condition.count}마리를 돌려보내면 만나요" to if (condition.count == 1) "Meets you after 1 return to the wild" else "Meets you after ${condition.count} returns to the wild"
    }

    private fun animalFor(id: String): AnimalDefinition = AnimalDefinitions.mvpAnimals.first { it.id == id }
}
