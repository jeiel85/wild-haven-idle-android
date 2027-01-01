package com.jeiel85.wildhavenidle.domain.haven

import com.jeiel85.wildhavenidle.data.model.HabitatType
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions

/** 동물이 사는 서식지. */
object HavenHomes {
    private val homes = AnimalDefinitions.mvpAnimals.associate { d ->
        d.id to when (d.habitatType) { HabitatType.WETLAND, HabitatType.COAST -> Habitat.WETLAND; HabitatType.MOUNTAIN -> Habitat.MOUNTAIN; else -> Habitat.FOREST }
    }
    fun of(animalId: String): Habitat = homes.getValue(animalId)
}
