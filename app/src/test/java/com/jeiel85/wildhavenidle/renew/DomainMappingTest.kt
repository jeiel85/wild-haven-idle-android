package com.jeiel85.wildhavenidle.renew

import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val T0 = 1_700_000_000_000L

class DomainMappingTest {

    private fun stateWith(vararg animals: ProtectedAnimal): GameState =
        GameState.initial(T0).copy(protectedAnimals = animals.toList())

    private fun subject(state: GameState, animalId: String): WildlifeSubject =
        DomainMapping.buildWildlifeList(state).first { it.id == animalId }

    private fun definition(animalId: String) = AnimalDefinitions.mvpAnimals.first { it.id == animalId }

    @Test
    fun supportCostIsTheCostTheRepositoryCharges() {
        val state = stateWith(
            ProtectedAnimal("rabbit_001", recoveryStage = 1, protectedAt = T0),
            ProtectedAnimal("fox_001", recoveryStage = 4, protectedAt = T0),
            ProtectedAnimal("lynx_001", recoveryStage = 1, protectedAt = T0),
        )

        // 화면의 버튼은 이 값으로 켜지고 꺼진다(이전에는 종류·단계와 무관하게 25 고정이었다).
        assertEquals(50L, subject(state, "rabbit_001").supportCost)
        assertEquals(400L, subject(state, "lynx_001").supportCost)
        // 산이 열리면 스라소니도 산의 다른 동물과 같은 셈을 쓴다.
        assertEquals(1_200_000_000L, subject(state.copy(unlockedHabitatIds = setOf("forest_001", "mountain_001")), "lynx_001").supportCost)
        assertEquals(
            BalanceCalculator.calculateRecoverySupportCost(
                baseCost = BalanceCalculator.getRecoveryBaseCost(definition("fox_001"), state.unlockedHabitatIds),
                currentRecoveryStage = 4,
            ),
            subject(state, "fox_001").supportCost,
        )
    }

    @Test
    fun perSecondYieldFollowsRecoveryStage() {
        val state = stateWith(
            ProtectedAnimal("rabbit_001", recoveryStage = 1, protectedAt = T0),
            ProtectedAnimal("fox_001", recoveryStage = 10, protectedAt = T0),
        )

        assertEquals(0.2, subject(state, "rabbit_001").observationYield, 0.0001)

        val fox = subject(state, "fox_001")
        assertEquals(
            BalanceCalculator.calculateAnimalSupportBonus(definition("fox_001"), 10),
            fox.observationYield,
            0.0001,
        )
        assertTrue(fox.observationYield > definition("fox_001").baseSupportBonus)
    }

    @Test
    fun recoveryStageAndPercentFollowDomainStage() {
        val state = stateWith(
            ProtectedAnimal("rabbit_001", recoveryStage = 1, protectedAt = T0),
            ProtectedAnimal("fox_001", recoveryStage = 5, protectedAt = T0),
            ProtectedAnimal("deer_001", recoveryStage = 20, protectedAt = T0),
        )

        val rabbit = subject(state, "rabbit_001")
        assertEquals(RecoveryStage.RESCUED, rabbit.currentStage)
        assertEquals(5, rabbit.currentRecovery)

        val fox = subject(state, "fox_001")
        assertEquals(RecoveryStage.REHABILITATING, fox.currentStage)
        assertEquals(25, fox.currentRecovery)

        val deer = subject(state, "deer_001")
        assertEquals(RecoveryStage.READY_TO_RETURN, deer.currentStage)
        assertEquals(100, deer.currentRecovery)
        assertEquals(0L, deer.supportCost)

        val owl = subject(state, "owl_001")
        assertFalse(owl.isDiscovered)
        assertEquals(0, owl.currentRecovery)
    }

    @Test
    fun returnedAnimalIsMarkedReturnedAndKeepsItsYield() {
        val state = stateWith(
            ProtectedAnimal("rabbit_001", recoveryStage = 20, protectedAt = T0, returnedToWildAt = T0 + 1),
            ProtectedAnimal("fox_001", recoveryStage = 20, protectedAt = T0),
        )

        val rabbit = subject(state, "rabbit_001")
        assertEquals(RecoveryStage.RETURNED_TO_WILD, rabbit.currentStage)
        assertTrue(rabbit.isDiscovered)
        assertEquals(100, rabbit.currentRecovery)
        assertEquals(0L, rabbit.supportCost)
        assertEquals(
            BalanceCalculator.calculateAnimalSupportBonus(definition("rabbit_001"), 20),
            rabbit.observationYield,
            0.0001,
        )

        // 최대 단계여도 돌려보내기 전에는 복귀 완료로 세지 않는다.
        assertEquals(RecoveryStage.READY_TO_RETURN, subject(state, "fox_001").currentStage)
        val wildlife = DomainMapping.buildWildlifeList(state)
        assertEquals(1, wildlife.count { it.currentStage == RecoveryStage.RETURNED_TO_WILD })
    }

    @Test
    fun showcaseMovesOnToAnAnimalStillInCare() {
        val allInCare = DomainMapping.buildWildlifeList(
            stateWith(
                ProtectedAnimal("rabbit_001", recoveryStage = 3, protectedAt = T0),
                ProtectedAnimal("fox_001", recoveryStage = 2, protectedAt = T0),
            ),
        )
        assertEquals("rabbit_001", DomainMapping.showcaseAnimal(allInCare)?.id)

        val rabbitReturned = DomainMapping.buildWildlifeList(
            stateWith(
                ProtectedAnimal("rabbit_001", recoveryStage = 20, protectedAt = T0, returnedToWildAt = T0 + 1),
                ProtectedAnimal("fox_001", recoveryStage = 2, protectedAt = T0),
            ),
        )
        assertEquals("fox_001", DomainMapping.showcaseAnimal(rabbitReturned)?.id)

        val everyoneReturned = DomainMapping.buildWildlifeList(
            stateWith(
                ProtectedAnimal("rabbit_001", recoveryStage = 20, protectedAt = T0, returnedToWildAt = T0 + 1),
            ),
        )
        assertEquals("rabbit_001", DomainMapping.showcaseAnimal(everyoneReturned)?.id)

        assertNull(DomainMapping.showcaseAnimal(emptyList()))
    }

    @Test
    fun lockedAnimalsExplainTheRealUnlockRule() {
        val state = stateWith(ProtectedAnimal("rabbit_001", recoveryStage = 1, protectedAt = T0))

        // 만나는 조건은 CheckUnlockConditionsUseCase가 실제로 쓰는 값 그대로 적는다.
        assertEquals("멧토끼 회복 7단계가 되면 만나요", subject(state, "fox_001").unlockHint)
        assertEquals("Meets you when the Korean Hare reaches stage 7", subject(state, "fox_001").unlockHintEn)
        assertEquals("야생으로 1마리를 돌려보내면 만나요", subject(state, "deer_001").unlockHint)
        assertEquals("야생으로 3마리를 돌려보내면 만나요", subject(state, "owl_001").unlockHint)
        assertEquals("구조 신호를 따라가 흔적을 모으면 만나요", subject(state, "lynx_001").unlockHint)
        assertEquals("", subject(state, "rabbit_001").unlockHint)
    }
}
