package com.jeiel85.wildhavenidle.data.model

data class ProtectedAnimal(
    val animalId: String,
    val recoveryStage: Int = 1,
    val protectedAt: Long = System.currentTimeMillis(),
    /** 야생으로 돌려보낸 시각(epoch millis). null이면 아직 보호구역에서 회복 중. */
    val returnedToWildAt: Long? = null,
    /** 지금 단계의 쉼이 시작된 시각. 0이면(0.8.0까지의 저장) 이미 충분히 쉰 것으로 본다. */
    val restFrom: Long = 0L,
)
