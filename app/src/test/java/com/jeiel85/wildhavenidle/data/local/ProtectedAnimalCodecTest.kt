package com.jeiel85.wildhavenidle.data.local

import com.jeiel85.wildhavenidle.data.model.ProtectedAnimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val T0 = 1_700_000_000_000L
private const val T1 = 1_700_000_900_000L

class ProtectedAnimalCodecTest {

    @Test
    fun readsSaveWrittenBeforeReturnToWildExisted() {
        // v0.6.5까지의 형식: animalId:recoveryStage:protectedAt
        val saved = "rabbit_001:20:$T0|fox_001:3:$T1"

        val animals = ProtectedAnimalCodec.decode(saved)

        assertEquals(
            listOf(
                ProtectedAnimal(animalId = "rabbit_001", recoveryStage = 20, protectedAt = T0),
                ProtectedAnimal(animalId = "fox_001", recoveryStage = 3, protectedAt = T1),
            ),
            animals,
        )
        assertTrue(animals.all { it.returnedToWildAt == null })
    }

    @Test
    fun animalsStillInCareKeepTheThreeFieldFormat() {
        val encoded = ProtectedAnimalCodec.encode(
            listOf(ProtectedAnimal(animalId = "rabbit_001", recoveryStage = 5, protectedAt = T0)),
        )

        assertEquals("rabbit_001:5:$T0", encoded)
    }

    @Test
    fun returnedAnimalRoundTripsWithReturnTime() {
        val animals = listOf(
            ProtectedAnimal(animalId = "rabbit_001", recoveryStage = 20, protectedAt = T0, returnedToWildAt = T1),
            ProtectedAnimal(animalId = "fox_001", recoveryStage = 7, protectedAt = T1),
        )

        val encoded = ProtectedAnimalCodec.encode(animals)

        // 복귀 시각은 네 번째 필드로 덧붙는다. 이전 버전은 앞의 세 필드만 읽으므로 그대로 읽힌다.
        assertEquals("rabbit_001:20:$T0:$T1|fox_001:7:$T1", encoded)
        assertEquals(animals, ProtectedAnimalCodec.decode(encoded))
    }

    @Test
    fun damagedReturnTimeIsReadAsStillInCare() {
        val animals = ProtectedAnimalCodec.decode("rabbit_001:20:$T0:not-a-number")

        assertEquals(1, animals.size)
        assertEquals(20, animals.single().recoveryStage)
        assertNull(animals.single().returnedToWildAt)
    }

    @Test
    fun unreadableEntriesAreSkipped() {
        val animals = ProtectedAnimalCodec.decode("|:1:$T0|rabbit_001:x:$T0|deer_001:4|fox_001:2:$T1")

        assertEquals(listOf(ProtectedAnimal(animalId = "fox_001", recoveryStage = 2, protectedAt = T1)), animals)
        assertTrue(ProtectedAnimalCodec.decode("").isEmpty())
    }
}
