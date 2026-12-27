package com.jeiel85.wildhavenidle.renew

import androidx.annotation.DrawableRes
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.domain.haven.Facility
import com.jeiel85.wildhavenidle.domain.haven.Habitat

/** 풍경 안에서 동물이 서는 자리. [x]·[y]는 발이 닿는 곳, [width]는 화면 너비에 대한 크기. */
data class Pose(@DrawableRes val art: Int, @DrawableRes val rest: Int?, val habitat: Habitat, val x: Float, val y: Float, val width: Float)

object HavenArt {
    val poses: Map<String, Pose> = mapOf(
        "rabbit_001" to Pose(R.drawable.wh_animal_rabbit, R.drawable.wh_animal_rabbit_rest, Habitat.FOREST, 0.30f, 0.79f, 0.19f),
        "fox_001" to Pose(R.drawable.wh_animal_fox, R.drawable.wh_animal_fox_rest, Habitat.FOREST, 0.58f, 0.62f, 0.24f),
        "deer_001" to Pose(R.drawable.wh_animal_deer, R.drawable.wh_animal_deer_rest, Habitat.FOREST, 0.30f, 0.60f, 0.21f),
        "owl_001" to Pose(R.drawable.wh_animal_owl, R.drawable.wh_animal_owl_rest, Habitat.FOREST, 0.82f, 0.50f, 0.12f),
        "lynx_001" to Pose(R.drawable.wh_animal_lynx, R.drawable.wh_animal_lynx_rest, Habitat.FOREST, 0.70f, 0.82f, 0.32f),
        "hedgehog_001" to Pose(R.drawable.wh_animal_hedgehog, null, Habitat.FOREST, 0.12f, 0.70f, 0.13f),
        "squirrel_001" to Pose(R.drawable.wh_animal_squirrel, null, Habitat.FOREST, 0.10f, 0.55f, 0.11f),
        "raccoondog_001" to Pose(R.drawable.wh_animal_raccoondog, null, Habitat.FOREST, 0.44f, 0.71f, 0.20f),
        "mandarin_001" to Pose(R.drawable.wh_animal_mandarin, null, Habitat.WETLAND, 0.56f, 0.73f, 0.17f),
        "otter_001" to Pose(R.drawable.wh_animal_otter, null, Habitat.WETLAND, 0.64f, 0.83f, 0.27f),
        "kingfisher_001" to Pose(R.drawable.wh_animal_kingfisher, null, Habitat.WETLAND, 0.90f, 0.66f, 0.12f),
        "heron_001" to Pose(R.drawable.wh_animal_heron, null, Habitat.WETLAND, 0.24f, 0.62f, 0.19f),
        "waterdeer_001" to Pose(R.drawable.wh_animal_waterdeer, null, Habitat.WETLAND, 0.77f, 0.64f, 0.22f),
        "crane_001" to Pose(R.drawable.wh_animal_crane, null, Habitat.WETLAND, 0.44f, 0.57f, 0.17f),
        "marten_001" to Pose(R.drawable.wh_animal_marten, null, Habitat.MOUNTAIN, 0.30f, 0.80f, 0.27f),
        "goral_001" to Pose(R.drawable.wh_animal_goral, null, Habitat.MOUNTAIN, 0.34f, 0.63f, 0.22f),
        "bear_001" to Pose(R.drawable.wh_animal_bear, null, Habitat.MOUNTAIN, 0.70f, 0.77f, 0.26f),
    )

    /** 되살아나는 순서대로의 풍경. */
    fun scenes(habitat: Habitat): List<Int> = when (habitat) {
        Habitat.FOREST -> listOf(R.drawable.wh_forest_1, R.drawable.wh_forest_2, R.drawable.wh_forest_3)
        Habitat.WETLAND -> listOf(R.drawable.wh_wetland_1, R.drawable.wh_wetland_3)
        Habitat.MOUNTAIN -> listOf(R.drawable.wh_mountain_1, R.drawable.wh_mountain_3)
    }

    @DrawableRes
    fun icon(facility: Facility): Int = when (facility) {
        Facility.SHRUB -> R.drawable.wh_icon_shrub
        Facility.PATH -> R.drawable.wh_icon_path
        Facility.CLINIC -> R.drawable.wh_icon_clinic
        Facility.REED -> R.drawable.wh_icon_herbs
        Facility.WATERWAY, Facility.CASCADE -> R.drawable.wh_icon_water
        Facility.HIDE -> R.drawable.wh_icon_binoculars
        Facility.AZALEA -> R.drawable.wh_icon_flowers
        Facility.RIDGE -> R.drawable.wh_icon_dawn
    }

    @DrawableRes
    fun icon(habitat: Habitat): Int = when (habitat) {
        Habitat.FOREST -> R.drawable.wh_icon_shrub
        Habitat.WETLAND -> R.drawable.wh_icon_water
        Habitat.MOUNTAIN -> R.drawable.wh_icon_dawn
    }
}
