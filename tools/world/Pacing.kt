import com.jeiel85.wildhavenidle.core.time.TimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.domain.haven.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlin.random.Random

/**
 * 실제 저장소 규칙 위에서 사람처럼 노는 봇. 소식이 언제 오는지, 할 일이 끊기는 때가 있는지를 잰다.
 * 1.0.0의 균형은 이 봇으로 정했다. 0.8.0은 old_flow.py가 잰다.
 */
private class Memory(first: GameState) : GameStateStore { val s get() = gameState.value; override val gameState = MutableStateFlow(first); override suspend fun load() = gameState.value; override suspend fun save(gameState: GameState) { this.gameState.value = gameState } }
private class Clock(var t: Long) : TimeProvider { override fun nowMillis() = t }

private fun play(name: String, days: Double, awake: (Long) -> Boolean) = runBlocking {
    val t0 = 1_700_000_000_000L; val clock = Clock(t0); val store = Memory(GameState.initial(t0)); val repo = GameRepository(store, clock); val rng = Random(3)
    var held = 0L; var idle = 0L; var lastNews = 0L; val gaps = ArrayList<Long>(); var cares = 0; val careBy = HashMap<String, Int>(); var was = false; var longIdle = 0L; var sat = 0L; var busy = 0; var run = 0L; var visit = 0; var newsInVisit = 0; val quiet = ArrayList<Int>(); val joinedAt = HashMap<String, Long>(); val lines = ArrayList<String>()
    fun nameOf(id: String) = AnimalDefinitions.mvpAnimals.first { it.id == id }.nameKo
    fun news(x: String) { gaps += held - lastNews; lines += "  %6.2f시간 손 %6.1f분 (+%5.1f) %s".format((clock.t - t0) / 3.6e6, held / 60.0, (held - lastNews) / 60.0, x); lastNews = held; newsInVisit++ }
    var known = setOf("rabbit_001"); joinedAt["rabbit_001"] = t0
    val total = (days * 86400).toLong(); var sec = 0L
    while (sec < total) {
        val on = awake(sec); if (!on) { if (was) { if (newsInVisit == 0) quiet += visit; was = false }; sec += 20; clock.t += 20_000; continue }
        if (!was) { was = true; visit++; newsInVisit = 0; repo.settleOfflineReward(); repo.claimDailyBonus() }
        sec++; held++; clock.t += 1000; val rate = HavenEconomy.production(store.s); val sit = if (busy > 0) null else store.s.protectedAnimals.filter { it.recoveryStage < 20 && Recovery.ready(it, clock.t) < 1 }.minByOrNull { Recovery.wait(it, clock.t) }; if (sit != null) sat++; repo.tick(rate, sit?.animalId, 1000); if (held % 2 == 0L) repo.collectLights(HavenEconomy.lightValue(rate, 1) * 1.5, 1)
        if (busy > 0) { busy--; continue }
        var did = false; fun spend(x: Int) { did = true; busy += x }
        (store.s.protectedAnimals.map { it.animalId }.toSet() - known).forEach { news("구조 ${nameOf(it)}"); joinedAt[it] = clock.t; spend(9) }; known = store.s.protectedAnimals.map { it.animalId }.toSet()
        for (e in store.s.expeditions) if (clock.t >= e.endsAt) { val r = repo.finishExpedition(e.animalId); if (r != null) spend(4) }
        for (t in Trails.open(store.s)) if (t.habitat !in Trails.busy(store.s)) { repo.startExpedition(t.animalId, true); spend(4) }
        for (h in Habitat.entries) if (h.id !in store.s.unlockedHabitatIds && repo.openHabitat(h)) { news("서식지 ${h.title}"); spend(12) }
        if (Goals.current(store.s)?.isMet(store.s) == true) { repo.claimGoal(); spend(2) }
        for (a in store.s.protectedAnimals) if (a.returnedToWildAt != null) { val n = repo.welcomeFamily(a.animalId); if (n > 0) { news("야생 소식 ${nameOf(a.animalId)} $n"); spend(7) } }
        // 돌봄. 괄호 안 숫자는 사람이 그 일에 쓰는 시간(초)이다.
        val care = store.s.protectedAnimals.filter { it.recoveryStage < 20 && Recovery.ready(it, clock.t) > 0 }.minByOrNull { BalanceCalculator.calculateRecoverySupportCost(BalanceCalculator.getRecoveryBaseCost(AnimalDefinitions.mvpAnimals.first { d -> d.id == it.animalId }, store.s.unlockedHabitatIds), it.recoveryStage) }
        if (care != null && repo.supportAnimalRecovery(care.animalId) > 0) { cares++; careBy.merge(care.animalId, 1, Int::plus); spend(3); if (care.recoveryStage == 19) { repo.returnToWild(care.animalId); spend(15); news("돌려보냄 ${nameOf(care.animalId)} (구조 뒤 %.1f시간)".format((clock.t - joinedAt.getValue(care.animalId)) / 3.6e6)) } }
        // 지켜보기: 45초쯤에 하나.
        if (rng.nextInt(45) == 0) FieldNotes.all.filter { it.id !in store.s.sights && store.s.protectedAnimals.any { a -> a.animalId == it.animalId } }.randomOrNull(rng)?.let { repo.recordSight(it.id); spend(14) }
        // 시설: 가장 이득인 것을 1초에 하나.
        val best = Facility.entries.filter { it.habitat.id in store.s.unlockedHabitatIds }.minByOrNull { f -> val l = store.s.facilities[f.id] ?: 0; f.cost(l) / (f.rate(l + 1) - f.rate(l)) }
        if (best != null) { val l = store.s.facilities[best.id] ?: 0; if (store.s.carePoint >= best.cost(l)) { repo.upgradeFacility(best, maxOf(1, minOf(5, best.affordable(l, store.s.carePoint) / 2))); spend(1) } }
        if (did) { longIdle = maxOf(longIdle, run); run = 0 } else { run++; if (run > 15) idle++ }
    }
    val back = store.s.protectedAnimals.count { it.returnedToWildAt != null }
    println("\n== $name: 손에 든 시간 ${held / 60}분(곁에 ${sat / 60}분), 방문 $visit, 만난 ${store.s.protectedAnimals.size}, 돌아감 $back, 소식 ${store.s.families.values.sum()}/51, 기록 ${store.s.sights.size}/51, 돌봄 $cares, 초당 %.3g, 목표 ${store.s.goalIndex}/${Goals.all.size}".format(HavenEconomy.production(store.s)))
    lines.forEach(::println)
    println("  남은 기록: " + store.s)
    println("  소식 사이(손 분): 가운데 %.1f, 가장 긴 %.1f / 15초 넘게 할 일이 없던 시간 %.1f%%, 가장 길게 ${longIdle}초 / 새 소식이 없던 방문 ${quiet.size}번 $quiet".format(gaps.sorted()[gaps.size / 2] / 60.0, gaps.max() / 60.0, idle * 100.0 / held))
}

fun main(a: Array<String>) {
    val day = 86400L
    when (a.getOrNull(1) ?: "all") {
        "first" -> play("처음 30분", 30 / 1440.0) { true }
        "long" -> play("쉬지 않고 여섯 시간", .25) { true }
        "casual" -> play("하루 네 번 5분", (a.getOrNull(2)?.toDouble() ?: 21.0)) { t -> val h = t % day; listOf(0L, 4L * 3600, 9L * 3600, 14L * 3600).any { h in it until it + 300 } }
        "twice" -> play("하루 두 번 7분", 28.0) { t -> val h = t % day; listOf(0L, 12L * 3600).any { h in it until it + 420 } }
    }
}
