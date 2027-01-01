package com.jeiel85.wildhavenidle.domain.haven

import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal

/**
 * 돌봄과 쉼. 한 번 돌본 동물은 쉬어야 다음 돌봄을 받는다.
 * 쉬는 시간은 자리를 비운 동안에도 흐르고, 곁에서 지켜보면 더 빨리 흐르며, 다 쉰 만큼 [HELD]번까지 쌓여 돌아왔을 때 이어서 돌볼 수 있다.
 */
object Recovery {
    const val FULL = 20
    const val HELD = 5
    /** 곁에서 지켜보는 동안 쉼이 이만큼 더 흐른다. 저절로 흐르는 몫까지 열 배다. */
    const val COMPANY = 9

    /** 구조부터 회복을 마칠 때까지 쉬는 시간을 모두 더한 값(분). */
    private val minutes = mapOf(
        "rabbit_001" to 5.0, "fox_001" to 26.0, "hedgehog_001" to 20.0, "deer_001" to 90.0, "squirrel_001" to 55.0, "owl_001" to 180.0, "raccoondog_001" to 210.0,
        "mandarin_001" to 150.0, "otter_001" to 300.0, "kingfisher_001" to 480.0, "heron_001" to 780.0, "waterdeer_001" to 1_200.0, "crane_001" to 1_800.0,
        "lynx_001" to 1_500.0, "marten_001" to 2_160.0, "goral_001" to 3_360.0, "bear_001" to 5_400.0,
    )
    private const val STEPS = FULL - 1
    private fun weight(stage: Int) = 0.45 + 1.1 * (stage - 1) / (STEPS - 1)

    /** [stage]에 이른 뒤 다음 돌봄까지 쉬는 시간(밀리초). 회복할수록 길어진다. */
    fun rest(animalId: String, stage: Int): Long {
        if (stage >= FULL) return 0L
        return ((minutes[animalId] ?: 60.0) * 60_000 * weight(stage.coerceAtLeast(1)) / STEPS).toLong()
    }

    private fun rested(animal: ProtectedAnimal, now: Long): Long {
        val t = now - animal.restFrom
        return if (now <= animal.restFrom) 0L else if (t < 0) Long.MAX_VALUE else t
    }

    /** 지금 이어서 할 수 있는 돌봄 횟수. */
    fun ready(animal: ProtectedAnimal, now: Long): Int {
        var left = rested(animal, now); var n = 0
        while (n < HELD && animal.recoveryStage + n < FULL) { val r = rest(animal.animalId, animal.recoveryStage + n); if (left < r) break; left -= r; n++ }
        return n
    }

    /** 다음 돌봄까지 남은 시간. 바로 돌볼 수 있으면 0. */
    fun wait(animal: ProtectedAnimal, now: Long): Long = (rest(animal.animalId, animal.recoveryStage) - rested(animal, now)).coerceAtLeast(0L)

    /** 한 번 돌본 뒤의 쉼 시작 시각. 쌓아 둔 쉼은 남기고, [HELD]번을 넘긴 몫은 버린다. */
    fun after(animal: ProtectedAnimal, now: Long): Long {
        var cap = 0L
        for (i in 0 until HELD) cap += rest(animal.animalId, animal.recoveryStage + i)
        val from = if (rested(animal, now) > cap) now - cap else animal.restFrom
        return from + rest(animal.animalId, animal.recoveryStage)
    }

    /** [millis] 동안 곁에서 지켜본 뒤의 쉼 시작 시각. 다 쉰 동물은 그대로다. */
    fun soothed(animal: ProtectedAnimal, millis: Long, now: Long): Long =
        if (animal.recoveryStage >= FULL || animal.restFrom <= 0L || ready(animal, now) >= HELD) animal.restFrom else animal.restFrom - millis * COMPANY

    /** 처음 만난 동물은 바로 한 번 돌볼 수 있다. */
    fun fresh(animalId: String, now: Long): Long = now - rest(animalId, 1)
}
