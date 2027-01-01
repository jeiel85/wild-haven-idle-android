package com.jeiel85.wildhavenidle.renew

import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Habitat
import com.jeiel85.wildhavenidle.domain.haven.HavenHomes
import com.jeiel85.wildhavenidle.domain.haven.Recovery
import com.jeiel85.wildhavenidle.world.Land
import com.jeiel85.wildhavenidle.world.Outlook
import com.jeiel85.wildhavenidle.world.Resident
import com.jeiel85.wildhavenidle.world.Valley

/** 저장된 게임을 골짜기의 모습으로 옮긴다. */
object Outlooks {
    fun of(state: GameState): Outlook {
        val grow = FloatArray(12)
        Facility.entries.forEachIndexed { i, f -> grow[i] = Land.bloom(state.facilities[f.id] ?: 0) }
        Habitat.entries.forEachIndexed { i, h ->
            val levels = Facility.entries.filter { it.habitat == h }.sumOf { state.facilities[it.id] ?: 0 } + if (h == Habitat.FOREST) (state.sanctuaryLevel - 1) * 2 else 0
            grow[9 + i] = Valley.life(levels)
        }
        return Outlook(
            grow = grow,
            open = BooleanArray(3) { Habitat.entries[it].id in state.unlockedHabitatIds },
            residents = state.protectedAnimals.map { a ->
                val wild = a.returnedToWildAt != null
                Resident(a.animalId, if (wild) 1f else a.recoveryStage / Recovery.FULL.toFloat(), wild, state.families[a.animalId] ?: 0, guest = HavenHomes.of(a.animalId).id !in state.unlockedHabitatIds)
            },
        )
    }

    /** 골짜기에서 [facility]가 놓인 가로 자리. */
    fun placeOf(facility: Facility): Float = Valley.PLACES[facility.ordinal]
    fun centerOf(habitat: Habitat): Float = when (habitat) { Habitat.FOREST -> 1f; Habitat.WETLAND -> 25f; Habitat.MOUNTAIN -> -29f }
}
