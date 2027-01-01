package com.jeiel85.wildhavenidle.domain.haven

import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

/** 보호구역의 세 서식지. [id]는 저장 데이터의 `unlockedHabitatIds`에 들어간다. */
enum class Habitat(val id: String, val title: String, val titleEn: String, val openCost: Double, val openAnimals: Int) {
    FOREST("forest_001", "숲", "Forest", 0.0, 0),
    WETLAND("wetland_001", "습지", "Wetland", 1_000_000.0, 5),
    MOUNTAIN("mountain_001", "산", "Mountain", 24_000_000_000.0, 10),
}

/** 가꿀 수 있는 곳. 레벨마다 초당 생산이 늘고 [MILESTONES]를 넘을 때마다 두 배가 된다. */
enum class Facility(val id: String, val habitat: Habitat, val title: String, val effect: String, val titleEn: String, val effectEn: String, val baseCost: Double, val baseRate: Double) {
    SHRUB("shrub", Habitat.FOREST, "관목 덤불", "작은 동물이 숨을 자리", "Shrubs", "Cover for small animals", 40.0, 0.5),
    PATH("path", Habitat.FOREST, "숲길", "동물이 다니는 조용한 길", "Forest Path", "A quiet way through", 900.0, 5.0),
    CLINIC("clinic", Habitat.FOREST, "치료소", "다친 동물을 살피는 곳", "Clinic", "Where injured animals are seen to", 18_000.0, 40.0),
    REED("reed", Habitat.WETLAND, "갈대밭", "물새가 쉬는 자리", "Reed Bed", "A resting place for water birds", 2_000_000.0, 450.0),
    WATERWAY("waterway", Habitat.WETLAND, "물길", "맑은 물이 드는 수로", "Waterway", "A channel for clear water", 32_000_000.0, 3_200.0),
    HIDE("hide", Habitat.WETLAND, "관찰 오두막", "멀리서 지켜보는 곳", "Watch Hut", "For watching from afar", 520_000_000.0, 22_000.0),
    AZALEA("azalea", Habitat.MOUNTAIN, "진달래 비탈", "꽃과 어린 나무", "Azalea Slope", "Flowers and young trees", 64_000_000_000.0, 260_000.0),
    CASCADE("cascade", Habitat.MOUNTAIN, "계곡", "바위틈으로 흐르는 물", "Gorge", "Water running between rocks", 960_000_000_000.0, 1_800_000.0),
    RIDGE("ridge", Habitat.MOUNTAIN, "능선 쉼터", "산양이 지나는 바위 턱", "Ridge Rest", "A ledge where goral pass", 14_000_000_000_000.0, 12_000_000.0);

    fun rate(level: Int): Double = baseRate * level * 2.0.pow(milestonesPassed(level))

    /** [level]에서 [count]번 더 가꾸는 값. */
    fun cost(level: Int, count: Int = 1): Double =
        baseCost * GROWTH.pow(level) * (GROWTH.pow(count) - 1) / (GROWTH - 1)

    /** [points]로 지금 가꿀 수 있는 횟수. */
    fun affordable(level: Int, points: Double): Int {
        val first = baseCost * GROWTH.pow(level)
        if (points < first) return 0
        var n = floor(ln(points * (GROWTH - 1) / first + 1) / ln(GROWTH)).toInt()
        while (n > 0 && cost(level, n) > points) n-- // 로그 계산의 반올림이 한 번 더 사게 하지 않는다.
        return n
    }

    companion object {
        const val GROWTH = 1.19
        val MILESTONES = listOf(10, 25, 50, 75, 100, 150, 200, 250, 300)

        fun fromId(id: String): Facility? = entries.find { it.id == id }
        fun milestonesPassed(level: Int): Int = MILESTONES.count { level >= it }
        fun nextMilestone(level: Int): Int? = MILESTONES.firstOrNull { it > level }
        fun previousMilestone(level: Int): Int = MILESTONES.lastOrNull { it <= level } ?: 0
    }
}

/** 구조 신호를 따라가 흔적을 모아야 만나는 동물. [recoveryCost]는 첫 회복 지원 값. */
data class Trail(val animalId: String, val habitat: Habitat, val traces: Int, val seconds: Int, val recoveryCost: Double)

/** 흔적을 찾아 나간 길. [careful]이면 오래 걸리는 대신 흔적을 셋 찾는다. */
data class Expedition(val animalId: String, val careful: Boolean, val endsAt: Long)

object Trails {
    const val CAREFUL_TIME = 2.4
    const val CAREFUL_TRACES = 3

    val all = listOf(
        Trail("hedgehog_001", Habitat.FOREST, 2, 20, 120.0),
        Trail("squirrel_001", Habitat.FOREST, 3, 60, 360.0),
        Trail("raccoondog_001", Habitat.FOREST, 4, 100, 10_000.0),
        Trail("mandarin_001", Habitat.WETLAND, 4, 125, 300_000.0),
        Trail("otter_001", Habitat.WETLAND, 5, 150, 3_000_000.0),
        Trail("kingfisher_001", Habitat.WETLAND, 6, 190, 10_000_000.0),
        Trail("heron_001", Habitat.WETLAND, 6, 225, 50_000_000.0),
        Trail("waterdeer_001", Habitat.WETLAND, 7, 170, 200_000_000.0),
        Trail("crane_001", Habitat.WETLAND, 8, 210, 700_000_000.0),
        Trail("lynx_001", Habitat.MOUNTAIN, 6, 180, 1_200_000_000.0),
        Trail("marten_001", Habitat.MOUNTAIN, 8, 210, 2_000_000_000.0),
        Trail("goral_001", Habitat.MOUNTAIN, 9, 250, 5_000_000_000.0),
        Trail("bear_001", Habitat.MOUNTAIN, 10, 220, 10_000_000_000.0),
    )

    fun of(animalId: String): Trail? = all.find { it.animalId == animalId }

    /** 지금 따라갈 수 있는 신호: 열린 서식지마다 아직 만나지 못한 첫 동물. */
    fun open(state: GameState): List<Trail> {
        val met = state.protectedAnimals.map { it.animalId }.toSet()
        return Habitat.entries.filter { it.id in state.unlockedHabitatIds }
            .mapNotNull { h -> all.firstOrNull { it.habitat == h && it.animalId !in met } }
    }

    /** 지금 나가 있는 탐사가 있는 서식지. */
    fun busy(state: GameState): Set<Habitat> = state.expeditions.mapNotNull { of(it.animalId)?.habitat }.toSet()

    fun seconds(trail: Trail, careful: Boolean): Int = if (careful) (trail.seconds * CAREFUL_TIME).toInt() else trail.seconds
    fun found(careful: Boolean): Int = if (careful) CAREFUL_TRACES else 1
}

/** 한 번에 하나씩 이어지는 목표. */
class Goal(val text: String, val textEn: String, val target: Double, val reward: Double, val progress: (GameState) -> Double) {
    fun isMet(state: GameState): Boolean = progress(state) >= target
}

object Goals {
    /** 목표를 이루면 정해진 값과 2분치 생산 중 큰 쪽을 받는다. */
    const val REWARD_SECONDS = 120.0

    private fun level(f: Facility, n: Int, reward: Double) = Goal("${f.title} ${n}레벨", "${f.titleEn} level $n", n.toDouble(), reward) { (it.facilities[f.id] ?: 0).toDouble() }
    private fun animals(n: Int, reward: Double) = Goal("구조 동물 ${n}마리", "$n rescued animals", n.toDouble(), reward) { it.protectedAnimals.size.toDouble() }
    private fun returned(n: Int, reward: Double) = Goal("야생으로 ${n}마리 돌려보내기", if (n == 1) "Return 1 animal to the wild" else "Return $n animals to the wild", n.toDouble(), reward) { s -> s.protectedAnimals.count { it.returnedToWildAt != null }.toDouble() }
    private fun stage(id: String, name: String, nameEn: String, n: Int, reward: Double) =
        Goal("$name 회복 ${n}단계", "$nameEn at recovery stage $n", n.toDouble(), reward) { s -> (s.protectedAnimals.find { it.animalId == id }?.recoveryStage ?: 0).toDouble() }
    private fun habitat(h: Habitat, reward: Double) = Goal("${h.title} 열기", "Open the ${h.titleEn}", 1.0, reward) { if (h.id in it.unlockedHabitatIds) 1.0 else 0.0 }

    private fun notes(n: Int, reward: Double) = Goal("관찰 기록 ${n}개", "$n field notes", n.toDouble(), reward) { it.sights.size.toDouble() }
    private fun families(n: Int, reward: Double) = Goal("야생 소식 ${n}개", "$n pieces of wild news", n.toDouble(), reward) { it.families.values.sum().toDouble() }

    val all = listOf(
        Goal("떠다니는 씨앗 5개 모으기", "Gather 5 drifting seeds", 5.0, 40.0) { it.lightsCollected.toDouble() },
        level(Facility.SHRUB, 3, 60.0),
        stage("rabbit_001", "멧토끼", "Korean Hare", 3, 120.0),
        level(Facility.SHRUB, 10, 400.0),
        animals(3, 600.0),
        level(Facility.PATH, 5, 1_500.0),
        stage("rabbit_001", "멧토끼", "Korean Hare", 8, 2_500.0),
        level(Facility.SHRUB, 25, 5_000.0),
        level(Facility.PATH, 10, 9_000.0),
        level(Facility.CLINIC, 1, 6_000.0),
        animals(5, 12_000.0),
        habitat(Habitat.WETLAND, 30_000.0),
        level(Facility.REED, 5, 60_000.0),
        stage("rabbit_001", "멧토끼", "Korean Hare", 20, 90_000.0),
        returned(1, 150_000.0),
        level(Facility.CLINIC, 25, 250_000.0),
        level(Facility.WATERWAY, 10, 1_000_000.0),
        animals(8, 2_000_000.0),
        level(Facility.HIDE, 5, 6_000_000.0),
        returned(3, 9_000_000.0),
        animals(10, 12_000_000.0),
        habitat(Habitat.MOUNTAIN, 20_000_000.0),
        level(Facility.AZALEA, 10, 90_000_000.0),
        returned(6, 200_000_000.0),
        level(Facility.CASCADE, 10, 900_000_000.0),
        animals(14, 2_000_000_000.0),
        level(Facility.RIDGE, 10, 9_000_000_000.0),
        animals(17, 20_000_000_000.0),
        returned(17, 200_000_000_000.0),
        // v1.0.0: 모두 돌려보낸 뒤에도 이어지는 기록과 소식.
        notes(30, 300_000_000_000.0),
        families(20, 400_000_000_000.0),
        notes(51, 600_000_000_000.0),
        families(51, 900_000_000_000.0),
    )

    fun current(state: GameState): Goal? = all.getOrNull(state.goalIndex)
}

/** 보호구역 전체의 생산. 화면·저장소·시험이 모두 이 한 곳을 쓴다. */
object HavenEconomy {
    /** 동물의 회복 단계 하나가 더하는 전체 생산 비율. */
    const val STAGE_BONUS = 0.02
    /** 야생으로 돌아간 동물 한 마리가 곱하는 전체 생산. */
    const val RETURN_BONUS = 1.12
    /** 빛 하나의 값: 생산 몇 초치인지. */
    const val LIGHT_SECONDS = 1.5
    const val LIGHT_MINIMUM = 2.0
    /** 나비를 잡으면 이만큼 동안 생산이 [FLUTTER_MULTIPLIER]배. */
    const val FLUTTER_SECONDS = 30
    const val FLUTTER_MULTIPLIER = 5.0
    /** 이만큼 가꾸면 서식지의 풍경이 모두 되살아난다. */
    private const val FULL_RESTORATION = 120.0

    fun animalMultiplier(state: GameState): Double {
        val stages = state.protectedAnimals.sumOf { it.recoveryStage - 1 }
        val returned = state.protectedAnimals.count { it.returnedToWildAt != null }
        return (1.0 + stages * STAGE_BONUS) * RETURN_BONUS.pow(returned)
    }

    fun production(state: GameState): Double {
        val base = BalanceCalculator.calculateTotalProductionPerSecond(
            sanctuaryLevel = state.sanctuaryLevel,
            protectedAnimals = state.protectedAnimals,
            definitions = AnimalDefinitions.mvpAnimals,
        )
        val facilities = Facility.entries.sumOf { f -> (state.facilities[f.id] ?: 0).let { if (it > 0) f.rate(it) else 0.0 } }
        val archive = BalanceCalculator.calculateArchiveBonusMultiplier(state.protectedAnimals.size)
        return (base + facilities * archive) * animalMultiplier(state) * noteMultiplier(state)
    }

    /** 관찰 기록과 야생에서 온 소식이 곱하는 전체 생산. */
    fun noteMultiplier(state: GameState): Double =
        (1.0 + state.sights.size * FieldNotes.NOTE_BONUS) * Families.FAMILY_BONUS.pow(state.families.values.sum())

    /** 잇달아 모을수록 커지는 배수. 1배에서 시작해 3배에서 멈춘다. */
    fun chainMultiplier(chain: Int): Double = (1.0 + (chain - 1).coerceAtLeast(0) * 0.1).coerceAtMost(3.0)

    fun lightValue(production: Double, chain: Int): Double =
        maxOf(LIGHT_MINIMUM, production * LIGHT_SECONDS) * chainMultiplier(chain)

    /** 0(황폐)에서 1(모두 되살아남)까지. */
    fun restoration(state: GameState, habitat: Habitat): Float {
        val levels = Facility.entries.filter { it.habitat == habitat }.sumOf { state.facilities[it.id] ?: 0 } +
            if (habitat == Habitat.FOREST) (state.sanctuaryLevel - 1) * 2 else 0
        return (levels / FULL_RESTORATION).toFloat().coerceIn(0f, 1f)
    }
}
