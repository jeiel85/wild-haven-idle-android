package com.jeiel85.wildhavenidle.world

/** 걷는 모양. */
enum class Gait { WALK, BOUND, BIRD }

/**
 * 종마다의 몸짓과 사는 자리. [scale]은 화면에서 읽히도록 키운 배수로, 크고 작은 차례는 실제와 같다.
 * [x], [z]는 회복하는 동안 쉬는 보금자리, [wildX], [wildZ]는 돌아간 뒤 머무는 곳이다.
 */
class Species(
    val id: String, val mesh: String, val scale: Float, val gait: Gait, val walk: Float, val run: Float,
    val x: Float, val z: Float, val range: Float, val wildX: Float, val wildZ: Float,
    val grazes: Boolean = false, val digs: Boolean = false, val sits: Boolean = false, val rears: Boolean = false, val swims: Boolean = false, val wades: Boolean = false, val floats: Boolean = false, val perches: Boolean = false,
    /** 낮에 자고 밤에 다닌다. */
    val nocturnal: Boolean = false,
) {
    companion object { fun find(id: String) = AllSpecies.of(id) }
}

object AllSpecies {
    val list = listOf(
        Species("rabbit_001", "rabbit", 1.35f, Gait.BOUND, 0.9f, 2.6f, 0.2f, -0.4f, 3.0f, 5.5f, -10.5f, grazes = true, sits = true, rears = true),
        Species("fox_001", "fox", 1.25f, Gait.WALK, 0.75f, 2.4f, -6.2f, -0.8f, 3.6f, -6f, -11f, digs = true, sits = true),
        Species("deer_001", "deer", 1.05f, Gait.WALK, 0.8f, 2.8f, 7.6f, -0.6f, 3.6f, 1f, -11.5f, grazes = true),
        Species("owl_001", "owl", 1.25f, Gait.BIRD, 0.3f, 4.2f, -10.6f, -1.6f, 8.0f, -3f, -9.5f, perches = true, nocturnal = true),
        Species("hedgehog_001", "hedgehog", 1.55f, Gait.WALK, 0.38f, 0.7f, -1.6f, 3.4f, 2.4f, -9f, -10.5f, digs = true, nocturnal = true),
        Species("squirrel_001", "squirrel", 1.55f, Gait.BOUND, 1.0f, 2.8f, 4.0f, 2.6f, 3.0f, 9f, -11f, digs = true, sits = true, rears = true),
        Species("raccoondog_001", "raccoondog", 1.2f, Gait.WALK, 0.6f, 1.8f, -10.4f, 2.6f, 3.0f, -11.5f, -10f, digs = true, sits = true, nocturnal = true),
        Species("mandarin_001", "mandarin", 1.5f, Gait.BIRD, 0.25f, 4.5f, 21.6f, -4.2f, 3.6f, 33f, -7f, floats = true, swims = true),
        Species("otter_001", "otter", 1.2f, Gait.BOUND, 0.7f, 2.0f, 18.6f, -0.6f, 3.4f, 38f, -6f, sits = true, rears = true, swims = true),
        Species("kingfisher_001", "kingfisher", 1.75f, Gait.BIRD, 0.2f, 5.5f, 23.6f, -1.6f, 6.0f, 30f, -8f, perches = true),
        Species("heron_001", "heron", 1.1f, Gait.BIRD, 0.35f, 4f, 27.2f, -2.0f, 3.4f, 36f, -9f, wades = true),
        Species("waterdeer_001", "waterdeer", 1.1f, Gait.WALK, 0.7f, 2.6f, 31.0f, 2.2f, 3.4f, 24f, -11f, grazes = true),
        Species("crane_001", "crane", 1.05f, Gait.BIRD, 0.45f, 4.2f, 35.4f, 0.8f, 3.6f, 29f, -10f, wades = true, grazes = true),
        Species("marten_001", "marten", 1.35f, Gait.BOUND, 1.0f, 2.8f, -19.4f, 0.6f, 3.4f, -18f, -11.5f, digs = true, sits = true),
        Species("lynx_001", "lynx", 1.1f, Gait.WALK, 0.7f, 2.6f, -32.6f, 1.6f, 3.4f, -37f, -11f, sits = true),
        Species("goral_001", "goral", 1.08f, Gait.WALK, 0.65f, 2.2f, -37.0f, -1.4f, 3.4f, -24f, -12.5f, grazes = true),
        Species("bear_001", "bear", 1.05f, Gait.WALK, 0.62f, 1.9f, -25.6f, -0.6f, 3.6f, -28f, -11f, digs = true, sits = true, rears = true),
    )
    private val byId = list.associateBy { it.id }
    fun of(id: String): Species = byId.getValue(id)
}
