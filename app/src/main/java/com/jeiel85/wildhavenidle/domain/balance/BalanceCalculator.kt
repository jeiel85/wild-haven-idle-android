package com.jeiel85.wildhavenidle.domain.balance

import com.jeiel85.wildhavenidle.data.model.AnimalDefinition
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.model.Rarity
import com.jeiel85.wildhavenidle.domain.haven.Trails
import kotlin.math.pow
import kotlin.math.roundToLong

object BalanceCalculator {
    /** 회복 단계마다 다음 지원 값이 오르는 비율. */
    private const val RECOVERY_GROWTH = 1.42
    private const val MAX_OFFLINE_MILLIS = 8 * 60 * 60 * 1000L

    /** 자리를 비운 동안 모이는 시간. 보호구역을 다섯 번 정비할 때마다 20분씩, 12시간까지 늘어난다. */
    fun offlineLimitMillis(sanctuaryLevel: Int): Long =
        MAX_OFFLINE_MILLIS + ((sanctuaryLevel - 1).coerceAtLeast(0) / 5).coerceAtMost(12) * 20 * 60 * 1000L

    fun calculateSanctuaryProduction(level: Int): Double {
        require(level >= 1) { "Sanctuary level must be at least 1." }
        return level * 1.0
    }

    fun calculateAnimalSupportBonus(
        definition: AnimalDefinition,
        recoveryStage: Int,
    ): Double {
        require(recoveryStage >= 1) { "Recovery stage must be at least 1." }
        return definition.baseSupportBonus * recoveryStage.toDouble().pow(1.15)
    }

    fun calculateArchiveBonusMultiplier(protectedAnimalCount: Int): Double {
        require(protectedAnimalCount >= 0) { "Protected animal count cannot be negative." }
        return 1.0 + protectedAnimalCount * 0.02
    }

    fun calculateTotalProductionPerSecond(
        sanctuaryLevel: Int,
        protectedAnimals: List<ProtectedAnimal>,
        definitions: List<AnimalDefinition>,
    ): Double {
        val definitionsById = definitions.associateBy { it.id }
        val sanctuaryProduction = calculateSanctuaryProduction(sanctuaryLevel)
        val animalBonus = protectedAnimals.sumOf { protected ->
            val definition = definitionsById.getValue(protected.animalId)
            calculateAnimalSupportBonus(definition, protected.recoveryStage)
        }
        val archiveMultiplier = calculateArchiveBonusMultiplier(protectedAnimals.size)

        return (sanctuaryProduction + animalBonus) * archiveMultiplier
    }

    fun calculateOfflineReward(
        lastSavedAt: Long,
        now: Long,
        productionPerSecond: Double,
        maxOfflineMillis: Long = MAX_OFFLINE_MILLIS,
    ): Double {
        require(productionPerSecond >= 0.0) { "Production per second cannot be negative." }
        require(maxOfflineMillis >= 0L) { "Max offline millis cannot be negative." }
        if (now <= lastSavedAt) return 0.0

        // now > lastSavedAt인데 뺄셈이 음수면 Long 오버플로(손상된 저장 시각 등)다. 경과가 상한을 넘은 것으로 본다.
        val elapsedMillis = (now - lastSavedAt).let { if (it < 0L) Long.MAX_VALUE else it }
        val rewardedMillis = elapsedMillis.coerceAtMost(maxOfflineMillis)
        val elapsedSeconds = rewardedMillis / 1000.0

        return productionPerSecond * elapsedSeconds
    }

    fun calculateRecoverySupportCost(
        baseCost: Double,
        currentRecoveryStage: Int,
    ): Long {
        require(baseCost >= 0.0) { "Base cost cannot be negative." }
        require(currentRecoveryStage >= 1) { "Recovery stage must be at least 1." }
        return (baseCost * RECOVERY_GROWTH.pow(currentRecoveryStage - 1)).roundToLong()
    }

    fun calculateSanctuaryUpgradeCost(currentLevel: Int): Long {
        require(currentLevel >= 1) { "Sanctuary level must be at least 1." }
        return (200.0 * currentLevel.toDouble().pow(1.6)).roundToLong()
    }

    fun getRecoveryBaseCost(definition: AnimalDefinition, unlockedHabitatIds: Set<String>): Double {
        // 흔적으로 만나는 동물은 만나는 때가 저마다 달라, 그때의 생산에 맞춘 값을 쓴다.
        // 0.8.0에서는 스라소니를 숲에서 일찍 만났다. 산을 열기 전에 이어받은 사람에게는 그때의 값을 그대로 쓴다.
        Trails.of(definition.id)?.takeIf { it.habitat.id in unlockedHabitatIds }?.let { return it.recoveryCost }
        return when (definition.rarity) {
            Rarity.COMMON -> when (definition.id) {
                "rabbit_001" -> 50.0
                "fox_001" -> 80.0
                else -> 65.0
            }
            Rarity.UNCOMMON -> 150.0
            Rarity.RARE -> 400.0
            Rarity.EPIC -> 1000.0
            Rarity.LEGENDARY -> 2500.0
        }
    }
}
