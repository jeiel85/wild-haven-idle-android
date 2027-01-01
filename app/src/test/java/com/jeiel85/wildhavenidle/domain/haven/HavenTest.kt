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
        assertFalse("한 서식지에 한 곳만", repository.startExpedition(trail.animalId, careful = true))
        assertNull("돌아오기 전에는 결과가 없다", repository.finishExpedition(trail.animalId))

        clock.now += trail.seconds * 1_000L
        assertEquals(false, repository.finishExpedition(trail.animalId)?.joined)
        assertEquals(1, store.state.value.traces[trail.animalId])

        repository.startExpedition(trail.animalId, careful = false)
        clock.now += trail.seconds * 1_000L
        assertEquals(true, repository.finishExpedition(trail.animalId)?.joined)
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
        var quietInFourHours = 0
        fun note(second: Int, text: String) {
            longestQuiet = maxOf(longestQuiet, second - lastNews); if (second <= 4 * 3_600) quietInFourHours = longestQuiet; lastNews = second
            log.appendLine("%6.1f분  %-26s 초당 %s".format(second / 60.0, text, NumberFormatter.points(HavenEconomy.production(store.state.value))))
        }
        for (second in 1..10 * 3_600) {
            clock.now += 1_000
            var s = store.state.value
            // 1.0.0부터는 돌본 뒤에 쉬어야 다음 돌봄을 받는다. 손님은 가장 먼저 쉬고 일어날 동물 곁에 있는다.
            val beside = s.protectedAnimals.filter { it.recoveryStage < 20 && Recovery.ready(it, clock.now) < 1 }.minByOrNull { Recovery.wait(it, clock.now) }?.animalId
            repository.tick(HavenEconomy.production(s), beside, 1_000)
            if (second % 2 == 0) repository.collectLights(HavenEconomy.lightValue(HavenEconomy.production(s), 6), 1)
            store.state.value.expeditions.forEach { repository.finishExpedition(it.animalId) }
            Trails.open(store.state.value).forEach { repository.startExpedition(it.animalId, careful = it.seconds > 60) }
            store.state.value.protectedAnimals.forEach { if (it.returnedToWildAt != null && repository.welcomeFamily(it.animalId) > 0) note(second, "소식 · ${it.animalId}") }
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
                val heal = s.protectedAnimals.filter { it.recoveryStage < 20 && Recovery.ready(it, clock.now) > 0 }.map { a ->
                    val definition = AnimalDefinitions.mvpAnimals.first { it.id == a.animalId }
                    val cost = BalanceCalculator.calculateRecoverySupportCost(BalanceCalculator.getRecoveryBaseCost(definition, s.unlockedHabitatIds), a.recoveryStage).toDouble()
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
        longestQuiet = maxOf(longestQuiet, 10 * 3_600 - lastNews)
        log.appendLine("동물 $animals, 복귀 $returned, 목표 ${store.state.value.goalIndex}/${Goals.all.size}, 가장 긴 공백 ${longestQuiet / 60}분, 시설 ${store.state.value.facilities}")
        File("build/outputs/screens").apply { mkdirs() }.resolve("pacing.txt").writeText(log.toString())
        println(log)

        assertTrue("습지는 5~60분 사이: ${opened[Habitat.WETLAND]}", (opened[Habitat.WETLAND] ?: 0) in 300..3_600)
        assertTrue("산은 30분~6시간 사이: ${opened[Habitat.MOUNTAIN]}", (opened[Habitat.MOUNTAIN] ?: 0) in 1_800..21_600)
        // 1.0.0부터는 동물이 쉬어 가며 낫고, 모두 돌아가기까지 며칠이 걸린다. 0.8.0은 몇 시간 안에 할 일이 끝났고, 이 시험은 마지막 소식 뒤의 빈 시간을 세지 않았다.
        // 그래서 한자리에서 네 시간까지는 예전 그대로 45분을 지키고, 쉬지 않고 열 시간을 하는 드문 경우는 끝의 빈 시간까지 세어 90분으로 본다.
        assertTrue("네 시간 안에 새 소식이 ${quietInFourHours / 60}분 동안 끊겼다", quietInFourHours <= 45 * 60)
        assertTrue("새 소식이 ${longestQuiet / 60}분 동안 끊겼다", longestQuiet <= 90 * 60)
        assertTrue("열 시간으로는 끝나지 않는다", returned < AnimalDefinitions.mvpAnimals.size)
    }

    @Test
    fun numbersReadInEnglishUnits() {
        assertEquals("9,999", NumberFormatter.points(9_999.9, korean = false))
        assertEquals("12.39K", NumberFormatter.points(12_399.0, korean = false))
        assertEquals("12.34M", NumberFormatter.points(12_345_678.0, korean = false))
        assertEquals("300.0B", NumberFormatter.points(300_000_000_000.0, korean = false))
        // 적힌 값만큼 모으면 반드시 살 수 있다.
        for (v in listOf(10_001.0, 123_456.0, 9.87654e9)) assertTrue(NumberFormatter.cost(v, korean = false) != NumberFormatter.points(v * 0.99, korean = false))
    }

    // ─── 1.0.0의 규칙 ───

    @Test
    fun careNeedsRestBetweenTimes() = runBlocking {
        val (store, clock, repository) = game(start.copy(carePoint = 1e9))
        assertTrue("막 만난 동물은 바로 돌볼 수 있다", repository.supportAnimalRecovery("rabbit_001") > 0)
        assertEquals("쉬기 전에는 받지 않는다", 0L, repository.supportAnimalRecovery("rabbit_001"))
        val wait = Recovery.wait(store.state.value.protectedAnimals.single(), clock.now); assertTrue(wait > 0)
        clock.now += wait
        assertTrue(repository.supportAnimalRecovery("rabbit_001") > 0)
        // 오래 비우면 다섯 번까지 쌓이고, 그 이상은 쌓이지 않는다.
        clock.now += 30L * 86_400_000
        var times = 0; while (repository.supportAnimalRecovery("rabbit_001") > 0) times++
        assertEquals(Recovery.HELD, times)
    }

    @Test
    fun companyMakesRestTenTimesFaster() = runBlocking {
        val animal = ProtectedAnimal("crane_001", 6, T0, restFrom = T0)
        val (store, clock, repository) = game(start.copy(protectedAnimals = listOf(animal, animal.copy(animalId = "heron_001"))))
        val before = store.state.value.protectedAnimals.map { Recovery.wait(it, clock.now) }
        repeat(60) { clock.now += 1_000; repository.tick(1.0, "crane_001", 1_000) }
        val after = store.state.value.protectedAnimals.map { Recovery.wait(it, clock.now) }
        assertEquals(before[0] - 600_000L, after[0]); assertEquals(before[1] - 60_000L, after[1])
        assertEquals(60.0, store.state.value.carePoint, 1e-6)
    }

    /** 광고를 보는 30초 동안에도 탐사는 흐른다. 줄어드는 몫은 단추를 누른 때의 절반 그대로다. */
    @Test
    fun adTimeDoesNotEatTheHalving() = runBlocking {
        val (store, clock, repository) = game(start.copy(unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), expeditions = listOf(Expedition("crane_001", false, T0 + 200_000))))
        clock.now += 30_000
        assertTrue(repository.shortenExpedition("crane_001", T0)); assertEquals(T0 + 100_000, store.state.value.expeditions.single().endsAt)
        // 줄인 끝이 이미 지났으면 바로 돌아와 있다.
        clock.now = T0 + 90_000; assertTrue(repository.shortenExpedition("crane_001", T0)); assertTrue(store.state.value.expeditions.single().endsAt <= clock.now)
    }

    /** 시계를 하루 앞당겨 쓴 뒤 바로잡아도 동물은 다시 쉬어 회복하고 탐사는 돌아온다. */
    @Test
    fun clockSetBackDoesNotFreezeTheHaven() = runBlocking {
        val day = 86_400_000L
        val ahead = start.copy(
            unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), lastSavedAt = T0 + day,
            protectedAnimals = listOf(ProtectedAnimal("fox_001", 2, T0 + day, restFrom = T0 + day), ProtectedAnimal("rabbit_001", Recovery.FULL, T0 + day, returnedToWildAt = T0 + day)),
            expeditions = listOf(Expedition("crane_001", false, T0 + day)),
        )
        val (store, clock, repository) = game(ahead)
        assertEquals(0.0, repository.settleOfflineReward().reward, 0.0)
        val (fox, rabbit) = store.state.value.protectedAnimals
        assertEquals(T0, fox.restFrom); assertEquals(T0, rabbit.returnedToWildAt); assertEquals(T0 + day, store.state.value.lastSavedAt)
        assertEquals(T0 + Trails.of("crane_001")!!.seconds * 1000L, store.state.value.expeditions.single().endsAt)
        clock.now += Recovery.rest("fox_001", 2); assertEquals(1, Recovery.ready(fox, clock.now))
    }

    /** 시계가 맞는 기기에서는 들어올 때마다 정산해도 쉼과 탐사가 그대로다. */
    @Test
    fun settlingLeavesHonestTimesAlone() = runBlocking {
        val s = start.copy(unlockedHabitatIds = Habitat.entries.map { it.id }.toSet(), lastSavedAt = T0, protectedAnimals = listOf(ProtectedAnimal("fox_001", 2, T0 - 9_000, restFrom = T0 - 5_000)), expeditions = listOf(Expedition("crane_001", true, T0 + 400_000)))
        val (store, _, repository) = game(s); repository.settleOfflineReward()
        assertEquals(s.protectedAnimals, store.state.value.protectedAnimals); assertEquals(s.expeditions, store.state.value.expeditions)
    }

    @Test
    fun eachHabitatSendsItsOwnExpedition() = runBlocking {
        val (store, clock, repository) = game(start.copy(unlockedHabitatIds = Habitat.entries.map { it.id }.toSet()))
        val open = Trails.open(store.state.value); assertEquals(3, open.size)
        open.forEach { assertTrue(repository.startExpedition(it.animalId, careful = false)) }
        assertEquals(3, store.state.value.expeditions.size)
        assertTrue(repository.shortenExpedition(open[2].animalId)); assertEquals(T0 + open[2].seconds * 500L, store.state.value.expeditions[2].endsAt)
        clock.now += open[0].seconds * 1_000L
        assertEquals(1, repository.finishExpedition(open[0].animalId)?.traces); assertNull(repository.finishExpedition(open[1].animalId))
        assertEquals(2, store.state.value.expeditions.size)
    }

    @Test
    fun sightsAndWildNewsAreKeptOnceAndRaiseProduction() = runBlocking {
        val rabbit = ProtectedAnimal("rabbit_001", 20, T0, T0)
        val (store, clock, repository) = game(start.copy(protectedAnimals = listOf(rabbit), facilities = mapOf("shrub" to 100)))
        val before = HavenEconomy.production(store.state.value)
        assertTrue(repository.recordSight("rabbit_001.graze")); assertFalse(repository.recordSight("rabbit_001.graze")); assertFalse("만나지 못한 동물", repository.recordSight("bear_001.rear")); assertFalse(repository.recordSight("rabbit_001.nothing"))
        assertEquals(before * 1.01, HavenEconomy.production(store.state.value), before * 1e-9)
        assertEquals("돌아가자마자는 소식이 없다", 0, repository.welcomeFamily("rabbit_001"))
        clock.now += Families.after("rabbit_001", 1)
        assertEquals(1, repository.welcomeFamily("rabbit_001")); assertEquals(0, repository.welcomeFamily("rabbit_001"))
        assertEquals(before * 1.01 * Families.FAMILY_BONUS, HavenEconomy.production(store.state.value), before * 1e-9)
        clock.now += 365L * 86_400_000
        assertEquals(2, repository.welcomeFamily("rabbit_001")); assertEquals(3, repository.welcomeFamily("rabbit_001")); assertEquals(0, repository.welcomeFamily("rabbit_001"))
    }

    @Test
    fun everyAnimalHasThreeSightsItCanBeSeenDoing() {
        AnimalDefinitions.mvpAnimals.forEach { a ->
            val s = FieldNotes.of(a.id); assertEquals(a.id, 3, s.size); assertEquals(3, s.map { it.act }.toSet().size)
            s.forEach { com.jeiel85.wildhavenidle.world.Act.valueOf(it.act.uppercase()) }
            assertEquals(a.id, com.jeiel85.wildhavenidle.world.Species.find(a.id).id)
        }
    }

    /** 0.8.0의 셈. 그때 저장된 어떤 상태도 1.0.0에서 생산이 줄지 않는다. */
    @Test
    fun noSaveMakesLessThanBefore() {
        fun before(s: GameState): Double {
            val byId = AnimalDefinitions.mvpAnimals.associateBy { it.id }
            val base = (s.sanctuaryLevel + s.protectedAnimals.sumOf { byId.getValue(it.animalId).baseSupportBonus * Math.pow(it.recoveryStage.toDouble(), 1.15) }) * (1 + s.protectedAnimals.size * 0.02)
            val facilities = Facility.entries.sumOf { f -> (s.facilities[f.id] ?: 0).let { l -> f.baseRate * l * Math.pow(2.0, listOf(10, 25, 50, 75, 100, 150, 200, 250, 300).count { l >= it }.toDouble()) } }
            val animals = (1 + s.protectedAnimals.sumOf { it.recoveryStage - 1 } * 0.02) * Math.pow(1.12, s.protectedAnimals.count { it.returnedToWildAt != null }.toDouble())
            return (base + facilities * (1 + s.protectedAnimals.size * 0.02)) * animals
        }
        val rng = kotlin.random.Random(8)
        repeat(300) {
            val s = start.copy(
                sanctuaryLevel = rng.nextInt(1, 90), facilities = Facility.entries.associate { it.id to rng.nextInt(0, 320) },
                protectedAnimals = AnimalDefinitions.mvpAnimals.shuffled(rng).take(rng.nextInt(1, 18)).map { d -> val n = rng.nextInt(1, 21); ProtectedAnimal(d.id, n, T0, if (n == 20 && rng.nextBoolean()) T0 else null) },
            )
            assertTrue(HavenEconomy.production(s) >= before(s) * (1 - 1e-12))
        }
    }

    /** 0.8.0에서는 스라소니를 숲에서 만났다. 산을 열기 전에는 그때의 값으로 돌볼 수 있어야 한다. */
    @Test
    fun aLynxMetBeforeTheMountainKeepsItsOldPrice() = runBlocking {
        val (store, _, repository) = game(start.copy(carePoint = 500.0, protectedAnimals = start.protectedAnimals + ProtectedAnimal("lynx_001", 1, T0)))
        assertEquals(400L, repository.supportAnimalRecovery("lynx_001")); assertEquals(100.0, store.state.value.carePoint, 1e-6)
        assertTrue(com.jeiel85.wildhavenidle.renew.Outlooks.of(store.state.value).residents.single { it.id == "lynx_001" }.guest)
        assertFalse(com.jeiel85.wildhavenidle.renew.Outlooks.of(store.state.value.copy(unlockedHabitatIds = setOf("forest_001", "mountain_001"))).residents.single { it.id == "lynx_001" }.guest)
    }
}
