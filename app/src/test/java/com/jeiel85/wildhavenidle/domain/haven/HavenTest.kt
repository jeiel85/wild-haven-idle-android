package com.jeiel85.wildhavenidle.domain.haven

import com.jeiel85.wildhavenidle.core.format.NumberFormatter
import com.jeiel85.wildhavenidle.data.local.decodeCounts
import com.jeiel85.wildhavenidle.data.local.decodeExpedition
import com.jeiel85.wildhavenidle.data.local.encodeCounts
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import com.jeiel85.wildhavenidle.data.repository.FakeGameStateStore
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.data.repository.MutableClock
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val T0 = 1_700_000_000_000L

class HavenTest {
    private val start = GameState.initial(T0)

    private fun game(state: GameState): Triple<FakeGameStateStore, MutableClock, GameRepository> {
        val store = FakeGameStateStore(state)
        val clock = MutableClock(T0)
        return Triple(store, clock, GameRepository(store, clock))
    }

    @Test
    fun bulkCostIsTheSumOfSingleSteps() {
        val singles = (5 until 15).sumOf { Facility.PATH.cost(it) }
        assertEquals(singles, Facility.PATH.cost(5, 10), singles * 1e-9)
    }

    @Test
    fun affordableNeverPromisesMoreThanThePointsBuy() {
        for (level in listOf(0, 9, 60)) for (points in listOf(0.0, 39.0, 40.0, 1e4, 1e9)) {
            val n = Facility.SHRUB.affordable(level, points)
            assertTrue(n == 0 || Facility.SHRUB.cost(level, n) <= points)
            assertTrue(Facility.SHRUB.cost(level, n + 1) > points)
        }
    }

    @Test
    fun everyMilestoneDoublesTheFacility() {
        assertEquals(Facility.SHRUB.rate(9) / 9 * 2, Facility.SHRUB.rate(10) / 10, 1e-9)
        assertEquals(4, Facility.milestonesPassed(75))
    }

    @Test
    fun upgradeTakesThePriceOnceAndRefusesWithoutPoints() = runBlocking {
        val cost = Facility.SHRUB.cost(0, 3)
        val (store, _, repository) = game(start.copy(carePoint = cost + 1))
        assertEquals(3, repository.upgradeFacility(Facility.SHRUB, 3))
        assertEquals(3, store.state.value.facilities["shrub"])
        assertEquals(1.0, store.state.value.carePoint, 1e-6)
        assertEquals(0, repository.upgradeFacility(Facility.SHRUB, 1))
        assertEquals(3, store.state.value.facilities["shrub"])
    }

    @Test
    fun closedHabitatRefusesFacilitiesAndNeedsAnimalsToOpen() = runBlocking {
        val (store, _, repository) = game(start.copy(carePoint = 2e6))
        assertEquals(0, repository.upgradeFacility(Facility.REED, 1))
        assertFalse(repository.openHabitat(Habitat.WETLAND))
        store.state.value = store.state.value.copy(protectedAnimals = AnimalDefinitions.mvpAnimals.take(5).map { ProtectedAnimal(it.id, 1, T0) })
        assertTrue(repository.openHabitat(Habitat.WETLAND))
        assertEquals(2e6 - Habitat.WETLAND.openCost, store.state.value.carePoint, 1e-6)
        assertFalse(repository.openHabitat(Habitat.WETLAND))
    }

    @Test
    fun expeditionBringsTracesAndThenTheAnimal() = runBlocking {
        val (store, clock, repository) = game(start)
        val trail = Trails.open(start).single()
        assertEquals("hedgehog_001", trail.animalId)
        assertTrue(repository.startExpedition(trail.animalId, careful = false))
        assertFalse("한 번에 한 곳만", repository.startExpedition(trail.animalId, careful = true))
        assertNull("돌아오기 전에는 결과가 없다", repository.finishExpedition())

        clock.now += trail.seconds * 1_000L
        assertEquals(false, repository.finishExpedition()?.joined)
        assertEquals(1, store.state.value.traces[trail.animalId])

        repository.startExpedition(trail.animalId, careful = false)
        clock.now += trail.seconds * 1_000L
        assertEquals(true, repository.finishExpedition()?.joined)
        assertTrue(store.state.value.protectedAnimals.any { it.animalId == trail.animalId })
        assertEquals("squirrel_001", Trails.open(store.state.value).single().animalId)
    }

    @Test
    fun goalPaysOnceAndMovesOn() = runBlocking {
        val (store, _, repository) = game(start.copy(lightsCollected = 5))
        val expected = maxOf(Goals.all[0].reward, HavenEconomy.production(start) * Goals.REWARD_SECONDS)
        assertEquals(expected, repository.claimGoal(), 1e-6)
        assertEquals(1, store.state.value.goalIndex)
        val points = store.state.value.carePoint
        assertEquals(0.0, repository.claimGoal(), 0.0)
        assertEquals(points, store.state.value.carePoint, 0.0)
    }

    @Test
    fun returningAnAnimalRaisesTheWholeProduction() {
        val healed = start.copy(protectedAnimals = listOf(ProtectedAnimal("rabbit_001", 20, T0)), facilities = mapOf("shrub" to 10))
        val released = healed.copy(protectedAnimals = listOf(ProtectedAnimal("rabbit_001", 20, T0, T0 + 1)))
        assertEquals(HavenEconomy.production(healed) * HavenEconomy.RETURN_BONUS, HavenEconomy.production(released), 1e-6)
    }

    @Test
    fun savedCountsSurviveAndBrokenOnesAreSkipped() {
        val counts = mapOf("shrub" to 12, "path" to 3)
        assertEquals(counts, decodeCounts(encodeCounts(counts)))
        assertEquals(emptyMap<String, Int>(), decodeCounts(null))
        assertEquals(mapOf("a" to 1), decodeCounts("a:1|broken|b:x|:4|c:-2"))
        assertNull(decodeExpedition("otter_001:true"))
        assertEquals(Expedition("otter_001", true, 5L), decodeExpedition("otter_001:true:5"))
    }

    @Test
    fun everyTrailAnimalIsDefinedInItsHabitat() {
        Trails.all.forEach { trail ->
            val definition = AnimalDefinitions.mvpAnimals.single { it.id == trail.animalId }
            assertEquals(trail.habitat.name, definition.habitatType.name)
        }
        assertEquals(17, AnimalDefinitions.mvpAnimals.size)
    }

    @Test
    fun numbersReadInKoreanUnits() {
        assertEquals("9,999", NumberFormatter.points(9_999.9))
        assertEquals("1.23만", NumberFormatter.points(12_399.0))
        assertEquals("1,234만", NumberFormatter.points(12_345_678.0))
        assertEquals("3.00억", NumberFormatter.points(300_000_000.0))
        assertEquals("41", NumberFormatter.cost(40.2))
    }

    /** 부지런한 손님 하나가 쉬지 않고 돌본다. 새로 열리는 것이 너무 빨리 끝나거나 끊기지 않는지 본다. */
    @Test
    fun aBusyVisitorKeepsMeetingSomethingNew() = runBlocking {
        val (store, clock, repository) = game(start)
        val log = StringBuilder()
        val opened = HashMap<Habitat, Int>()
        var animals = 1
        var returned = 0
        var lastNews = 0
        var longestQuiet = 0
        fun note(second: Int, text: String) {
            longestQuiet = maxOf(longestQuiet, second - lastNews); lastNews = second
            log.appendLine("%6.1f분  %-26s 초당 %s".format(second / 60.0, text, NumberFormatter.points(HavenEconomy.production(store.state.value))))
        }
        for (second in 1..10 * 3_600) {
            clock.now += 1_000
            var s = store.state.value
            repository.addCarePoint(HavenEconomy.production(s))
            if (second % 2 == 0) repository.collectLights(HavenEconomy.lightValue(HavenEconomy.production(s), 6), 1)
            repository.finishExpedition()
            Trails.open(store.state.value).firstOrNull()?.let { repository.startExpedition(it.animalId, careful = it.seconds > 60) }
            Goals.current(store.state.value)?.let { goal -> if (repository.claimGoal() > 0) note(second, "목표 · ${goal.text}") }
            Habitat.entries.forEach { if (repository.openHabitat(it)) { opened[it] = second; note(second, "열림 · ${it.title}") } }
            s = store.state.value
            s.protectedAnimals.filter { it.recoveryStage >= 20 && it.returnedToWildAt == null }.forEach { repository.returnToWild(it.animalId) }

            // 본전을 가장 빨리 뽑는 것을 산다. 서식지를 열 돈은 모아 둔다.
            for (purchase in 1..40) {
                s = store.state.value
                val rate = HavenEconomy.production(s)
                val build = Facility.entries.filter { it.habitat.id in s.unlockedHabitatIds }.map { f ->
                    val level = s.facilities[f.id] ?: 0
                    val gain = HavenEconomy.production(s.copy(facilities = s.facilities + (f.id to level + 1))) - rate
                    Triple(f.cost(level), f.cost(level) / gain) { runBlocking { repository.upgradeFacility(f, 1) }; Unit }
                }
                val heal = s.protectedAnimals.filter { it.recoveryStage < 20 }.map { a ->
                    val definition = AnimalDefinitions.mvpAnimals.first { it.id == a.animalId }
                    val cost = BalanceCalculator.calculateRecoverySupportCost(BalanceCalculator.getRecoveryBaseCost(definition), a.recoveryStage).toDouble()
                    val gain = HavenEconomy.production(s.copy(protectedAnimals = s.protectedAnimals.map { if (it === a) it.copy(recoveryStage = it.recoveryStage + 1) else it })) - rate
                    Triple(cost, cost / gain) { runBlocking { repository.supportAnimalRecovery(a.animalId) }; Unit }
                }
                ((build + heal).minByOrNull { it.second }?.takeIf { it.first <= s.carePoint } ?: break).third.invoke()
            }
            s = store.state.value
            if (s.protectedAnimals.size > animals) { animals = s.protectedAnimals.size; note(second, "합류 · ${s.protectedAnimals.last().animalId}") }
            val gone = s.protectedAnimals.count { it.returnedToWildAt != null }
            if (gone > returned) { returned = gone; note(second, "복귀 · ${gone}마리") }
        }
        log.appendLine("동물 $animals, 복귀 $returned, 목표 ${store.state.value.goalIndex}/${Goals.all.size}, 가장 긴 공백 ${longestQuiet / 60}분, 시설 ${store.state.value.facilities}")
        File("build/outputs/roborazzi").apply { mkdirs() }.resolve("pacing.txt").writeText(log.toString())
        println(log)

        assertTrue("습지는 5~60분 사이: ${opened[Habitat.WETLAND]}", (opened[Habitat.WETLAND] ?: 0) in 300..3_600)
        assertTrue("산은 30분~6시간 사이: ${opened[Habitat.MOUNTAIN]}", (opened[Habitat.MOUNTAIN] ?: 0) in 1_800..21_600)
        assertTrue("새 소식이 ${longestQuiet / 60}분 동안 끊겼다", longestQuiet <= 45 * 60)
    }
}
