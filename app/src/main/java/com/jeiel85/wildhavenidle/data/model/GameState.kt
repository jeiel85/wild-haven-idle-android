package com.jeiel85.wildhavenidle.data.model

import com.jeiel85.wildhavenidle.domain.haven.Expedition
import com.jeiel85.wildhavenidle.domain.haven.Recovery

data class GameState(
    val carePoint: Double = 0.0,
    val sanctuaryLevel: Int = 1,
    val lastSavedAt: Long = System.currentTimeMillis(),
    val protectedAnimals: List<ProtectedAnimal> = emptyList(),
    val discoveredAnimalIds: Set<String> = emptySet(),
    val unlockedHabitatIds: Set<String> = setOf("forest_001"),
    val onboardingCompleted: Boolean = false,
    /**
     * 마지막 일일 보너스 수령 시각 (epoch millis). null이면 아직 수령한 적이 없음.
     * 자격 판정은 시각이 아니라 *로컬 자정 경계로 나뉜 달력 날짜* 기준.
     */
    val lastDailyBonusClaimedAtMillis: Long? = null,
    /** 시설 id별 레벨. 아래 항목들은 v0.8.0에서 추가됐고, 없으면 기본값으로 읽는다. */
    val facilities: Map<String, Int> = emptyMap(),
    /** 아직 만나지 못한 동물의 흔적 수. */
    val traces: Map<String, Int> = emptyMap(),
    /** 서식지마다 하나씩, 지금 나가 있는 탐사. */
    val expeditions: List<Expedition> = emptyList(),
    val goalIndex: Int = 0,
    val lightsCollected: Long = 0L,
    /** 아래는 v1.0.0에서 더했다. 지켜보며 담은 순간의 id. */
    val sights: Set<String> = emptySet(),
    /** 야생으로 돌아간 동물마다 받은 소식의 수. */
    val families: Map<String, Int> = emptyMap(),
    /** 새로워진 골짜기를 한 번 둘러보았는지. 0.8.0까지의 저장에는 없다. */
    val valleySeen: Boolean = false,
) {
    companion object {
        fun initial(now: Long): GameState = GameState(
            lastSavedAt = now,
            protectedAnimals = listOf(
                ProtectedAnimal(
                    animalId = "rabbit_001",
                    recoveryStage = 1,
                    protectedAt = now,
                    restFrom = Recovery.fresh("rabbit_001", now),
                ),
            ),
            discoveredAnimalIds = setOf("rabbit_001"),
            onboardingCompleted = false,
            lastDailyBonusClaimedAtMillis = null,
        )
    }
}
