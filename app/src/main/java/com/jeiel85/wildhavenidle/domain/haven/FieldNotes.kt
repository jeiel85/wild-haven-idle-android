package com.jeiel85.wildhavenidle.domain.haven

import com.jeiel85.wildhavenidle.data.model.GameState

/** 지켜보다 담는 순간. [act]는 그때 동물이 하는 일의 이름이다. */
class Sight(val animalId: String, val act: String, val ko: String, val en: String) { val id get() = "$animalId.$act" }

/** 동물마다 셋씩 있는 관찰 기록. 담을 때마다 전체 생산이 조금씩 늘어난다. */
object FieldNotes {
    /** 기록 하나가 더하는 전체 생산 비율. */
    const val NOTE_BONUS = 0.01

    private fun three(id: String, vararg s: Triple<String, String, String>) = s.map { Sight(id, it.first, it.second, it.third) }

    val all: List<Sight> = listOf(
        three("rabbit_001", Triple("graze", "풀을 뜯을 때", "Grazing"), Triple("rear", "두 발로 서서 살필 때", "Standing up to look"), Triple("run", "껑충 뛰어갈 때", "Bounding")),
        three("fox_001", Triple("sit", "꼬리를 두르고 앉을 때", "Sitting down"), Triple("dig", "땅 냄새를 맡을 때", "Nosing the ground"), Triple("drink", "냇물을 마실 때", "Drinking from the stream")),
        three("deer_001", Triple("graze", "풀을 뜯을 때", "Grazing"), Triple("drink", "냇물을 마실 때", "Drinking from the stream"), Triple("lie", "엎드려 쉴 때", "Lying down to rest")),
        three("owl_001", Triple("perch", "가지에서 지켜볼 때", "Watching from a perch"), Triple("fly", "소리 없이 날 때", "Flying without a sound"), Triple("sleep", "낮잠을 잘 때", "Sleeping by day")),
        three("lynx_001", Triple("sit", "바위 곁에 앉을 때", "Sitting by the rocks"), Triple("drink", "계곡물을 마실 때", "Drinking from the gorge"), Triple("run", "비탈을 달릴 때", "Running the slope")),
        three("hedgehog_001", Triple("dig", "낙엽을 헤칠 때", "Searching the leaves"), Triple("walk", "밤길을 나설 때", "Out for a walk"), Triple("sleep", "몸을 말고 잘 때", "Curled up asleep")),
        three("squirrel_001", Triple("rear", "두 발로 설 때", "Up on two feet"), Triple("dig", "열매를 묻을 때", "Burying a nut"), Triple("run", "재빨리 달릴 때", "Dashing off")),
        three("raccoondog_001", Triple("dig", "먹을 것을 찾을 때", "Looking for food"), Triple("drink", "냇물을 마실 때", "Drinking from the stream"), Triple("sleep", "나란히 잘 때", "Sleeping soundly")),
        three("mandarin_001", Triple("swim", "물 위를 미끄러질 때", "Gliding on the water"), Triple("fly", "날아오를 때", "Taking off"), Triple("sleep", "물 위에서 잘 때", "Asleep on the water")),
        three("otter_001", Triple("swim", "헤엄칠 때", "Swimming"), Triple("rear", "두 발로 살필 때", "Standing to look around"), Triple("run", "물가를 달릴 때", "Running the bank")),
        three("kingfisher_001", Triple("perch", "물을 내려다볼 때", "Watching the water"), Triple("fly", "물 위를 스칠 때", "Skimming the water"), Triple("sleep", "가지에서 잘 때", "Asleep on a perch")),
        three("heron_001", Triple("walk", "얕은 물을 거닐 때", "Wading"), Triple("fly", "목을 접고 날 때", "Flying with folded neck"), Triple("drink", "물을 마실 때", "Drinking")),
        three("waterdeer_001", Triple("graze", "물가 풀을 뜯을 때", "Grazing by the water"), Triple("run", "뛰어갈 때", "Leaping away"), Triple("lie", "풀숲에 엎드릴 때", "Resting in the grass")),
        three("crane_001", Triple("graze", "낟알을 찾을 때", "Picking up grain"), Triple("walk", "천천히 거닐 때", "Walking slowly"), Triple("fly", "큰 날개로 날 때", "On wide wings")),
        three("marten_001", Triple("run", "비탈을 내달릴 때", "Racing the slope"), Triple("dig", "바위틈을 뒤질 때", "Searching the rocks"), Triple("sit", "앉아서 둘러볼 때", "Sitting to look around")),
        three("goral_001", Triple("graze", "바위 곁 풀을 뜯을 때", "Grazing by the rocks"), Triple("walk", "비탈을 오를 때", "Climbing"), Triple("lie", "턱에 엎드려 쉴 때", "Resting on a ledge")),
        three("bear_001", Triple("rear", "두 발로 설 때", "Standing up"), Triple("dig", "도토리를 찾을 때", "Looking for acorns"), Triple("drink", "계곡물을 마실 때", "Drinking from the gorge")),
    ).flatten()

    private val byId = all.associateBy { it.id }
    private val byAnimal = all.groupBy { it.animalId }
    fun of(animalId: String): List<Sight> = byAnimal[animalId].orEmpty()
    fun find(id: String): Sight? = byId[id]
    /** [act]를 하는 지금 담을 수 있는, 아직 담지 않은 순간. */
    fun now(state: GameState, animalId: String, act: String): Sight? = byId["$animalId.$act"]?.takeIf { it.id !in state.sights }
}

/** 야생으로 돌아간 동물의 뒷이야기. 시간이 지나고 서식지가 그만큼 살아나면 소식이 온다. */
object Families {
    const val LAST = 3
    /** 소식 하나가 곱하는 전체 생산. */
    const val FAMILY_BONUS = 1.04
    private val hours = doubleArrayOf(5.0, 30.0, 84.0)
    private val land = floatArrayOf(0.12f, 0.40f, 0.75f)
    /** 숲의 작은 동물은 소식이 이르다. */
    private val pace = mapOf("rabbit_001" to 0.03, "fox_001" to 0.25, "hedgehog_001" to 0.2, "squirrel_001" to 0.3, "deer_001" to 0.5, "owl_001" to 0.6)

    /** 돌아간 지 얼마 만에 [level]번째 소식이 오는지(밀리초). */
    fun after(animalId: String, level: Int): Long = (hours[level - 1] * 3_600_000 * (pace[animalId] ?: 1.0)).toLong()
    fun restorationNeeded(level: Int): Float = land[level - 1]

    /** 다음 소식까지 남은 일. */
    data class Next(val level: Int, val waitMillis: Long, val restorationShort: Boolean) { val ready get() = waitMillis <= 0 && !restorationShort }

    fun next(state: GameState, animalId: String, habitat: Habitat, now: Long): Next? {
        val back = state.protectedAnimals.find { it.animalId == animalId }?.returnedToWildAt ?: return null
        val level = (state.families[animalId] ?: 0) + 1; if (level > LAST) return null
        return Next(level, (back + after(animalId, level) - now).coerceAtLeast(0L), HavenEconomy.restoration(state, habitat) < restorationNeeded(level))
    }
}
