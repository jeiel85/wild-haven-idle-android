package com.jeiel85.wildhavenidle.data.local

import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal

/**
 * 보호 동물 목록을 DataStore 문자열 한 칸에 담는 형식.
 *
 * 동물은 `|`, 필드는 `:`로 나눈다: `animalId:recoveryStage:protectedAt[:returnedToWildAt[:restFrom]]`.
 * 네 번째 필드(야생 복귀 시각)는 v0.7.0에서 추가된 선택 필드다. 복귀하지 않은 동물은 세 필드만 쓰므로
 * 이전 버전이 저장한 값을 그대로 읽고, 이전 버전도 앞의 세 필드만 읽어 새 값을 읽을 수 있다.
 * 다섯 번째 필드(쉼 시작 시각)는 v1.0.0에서 추가됐다. 복귀하지 않은 동물은 네 번째를 비워 둔다.
 */
internal object ProtectedAnimalCodec {
    private const val LIST_SEPARATOR = "|"
    private const val FIELD_SEPARATOR = ":"

    fun encode(protectedAnimals: List<ProtectedAnimal>): String =
        protectedAnimals.joinToString(LIST_SEPARATOR) { animal ->
            val rested = animal.restFrom.takeIf { it != 0L }?.toString()
            listOfNotNull(
                animal.animalId,
                animal.recoveryStage.toString(),
                animal.protectedAt.toString(),
                animal.returnedToWildAt?.toString() ?: rested?.let { "" },
                rested,
            ).joinToString(FIELD_SEPARATOR)
        }

    /** 읽을 수 없는 항목은 건너뛴다. 복귀 시각만 깨진 항목은 복귀 전 상태로 읽는다. */
    fun decode(value: String): List<ProtectedAnimal> =
        value.split(LIST_SEPARATOR)
            .filter { it.isNotBlank() }
            .mapNotNull { encoded ->
                val fields = encoded.split(FIELD_SEPARATOR)
                val animalId = fields.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val recoveryStage = fields.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val protectedAt = fields.getOrNull(2)?.toLongOrNull() ?: return@mapNotNull null

                ProtectedAnimal(
                    animalId = animalId,
                    recoveryStage = recoveryStage,
                    protectedAt = protectedAt,
                    returnedToWildAt = fields.getOrNull(3)?.toLongOrNull(),
                    restFrom = fields.getOrNull(4)?.toLongOrNull() ?: 0L,
                )
            }
}
