package com.jeiel85.wildhavenidle.world

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** 정해 둔 길을 따라가는 눈. 시간(초)마다 어디서 어디를 볼지 적는다. */
class Film(val seconds: Float, /** 끝나도 [Lens.play]로 바꿀 때까지 마지막 모습으로 기다린다. */ val hold: Boolean = true, val shot: (t: Float, at: Vec, look: Vec) -> Float)

/** 골짜기를 둘러보는 눈. 밀면 미끄러지고, 동물을 지켜보고, 연출 때는 정해 둔 길을 따라간다. */
class Lens(private val land: Land) {
    /** 바라보는 땅의 자리와 떨어진 거리. */
    var x = 0f; var z = -0.6f; var span = SPAN; var tilt = TILT; var turn = 0f
    /** 열린 서식지까지만 둘러본다. */
    var left = -13f; var right = 14f
    private var vx = 0f; private var vz = 0f; private var held = false
    var follow: Creature? = null; private set
    var film: Film? = null; private set
    /** 연출의 주인공. 앞을 가리는 풀과 나무를 치운다. */
    private var subject: Creature? = null
    private var clock = 0f; private var settle = 1f
    private var close = 1f; private val at = Vec(0f, 5f, 15f); private val look = Vec(); private val wantAt = Vec(); private val wantLook = Vec(); private var fov = FOV; private var fresh = true

    fun drag(dx: Float, dy: Float) {
        if (film != null) return
        held = true
        if (follow != null) { turn = clamp(turn - dx * 1.6f, -1.1f, 1.1f); close = clamp(close + dy * 0.6f, 0.7f, 1.6f); return }
        val k = span * 0.86f; x -= dx * k; z -= dy * k * 1.1f; vx = -dx * k; vz = -dy * k * 1.1f; limit(true)
    }
    /** 손을 뗀 순간의 빠르기(화면 너비/초). */
    fun release(speedX: Float, speedY: Float) { held = false; if (follow == null) { vx = clamp(-speedX * span * 0.86f, -26f, 26f); vz = clamp(-speedY * span * 0.9f, -12f, 12f) } }
    fun pinch(k: Float) { if (follow != null) close = clamp(close / k, 0.7f, 1.6f) else span = clamp(span / k, 9f, 24f) }
    fun watch(c: Creature?) { if (c !== follow) { follow = c; turn = 0f; close = 1f; settle = 0f; if (c == null) { vx = 0f; vz = 0f; x = clamp(look.x, left, right); z = clamp(look.z, NEAR, FAR) } } }
    fun glide(toX: Float, toZ: Float = -0.6f) { watch(null); x = clamp(toX, left, right); z = clamp(toZ, NEAR, FAR); settle = 0f; vx = 0f; vz = 0f }
    fun play(f: Film?, of: Creature? = null) { film = f; subject = of; clock = 0f; settle = 0f }
    /** 연출이 시작된 뒤 지난 시간. */
    val filmTime get() = clock
    /** 다음 장면에서 부드럽게 옮기지 않고 바로 그 자리에 선다. */
    fun cut(s: Scene) { fresh = true; s.clear[3] = if (follow != null) 1f else 0f }

    private fun limit(soft: Boolean) { val give = if (soft) 1.2f else 0f; x = clamp(x, left - give, right + give); z = clamp(z, NEAR - give * 0.4f, FAR + give * 0.4f) }

    fun update(s: Scene, dt: Float) {
        val e = s.eye; var depth: Float; var wantFov = FOV; val f = film; val c = follow
        if (f != null) { clock += dt; wantFov = f.shot(clock, wantAt, wantLook); depth = wantAt.distance(wantLook) * 0.16f; if (clock >= f.seconds && !f.hold) { film = null; settle = 0f; if (c == null) { x = clamp(wantLook.x, left, right); z = clamp(wantLook.z, NEAR, FAR) } } }
        else if (c != null) {
            val r = c.extent * 0.75f; val d = (1.7f + r * 4.1f) * close; val el = 0.20f + 0.05f * close; val h = c.tall
            wantLook.set(c.at.x, c.at.y + h * (if (c.resting) 0.30f else 0.52f) - d * 0.05f, c.at.z); wantAt.set(wantLook.x + sin(turn) * d * cos(el), wantLook.y + sin(el) * d, wantLook.z + cos(turn) * d * cos(el)); depth = r * 1.6f; wantFov = 0.62f
        } else {
            if (!held) { x += vx * dt; z += vz * dt; vx = ease(vx, 0f, 3.2f, dt); vz = ease(vz, 0f, 3.6f, dt); x = ease(x, clamp(x, left, right), 7f, dt); z = ease(z, clamp(z, NEAR, FAR), 7f, dt) }
            val y = land.height(x, z) * 0.55f + land.height(x, 2f) * 0.45f + 0.4f; val d = span; val el = tilt + (span - SPAN) * 0.012f
            wantLook.set(x, y, z); wantAt.set(x - clamp(vx * 0.02f, -0.5f, 0.5f), y + sin(el) * d, z + cos(el) * d); depth = d * 0.25f
        }
        // 연출로 들어가고 나올 때만 천천히, 손을 따라갈 때는 바로 붙는다.
        settle = clamp(settle + dt * 0.75f); val rate = if (f != null) 60f else if (c != null) mix(2.2f, 5.5f, settle) else if (held) 24f else mix(2.4f, 13f, settle)
        if (fresh || (f != null && clock <= dt * 1.5f)) { at.set(wantAt); look.set(wantLook); fov = wantFov; fresh = false } else { val k = 1 - kotlin.math.exp(-rate * dt); at.lerp(wantAt, k); look.lerp(wantLook, k); fov = ease(fov, wantFov, 3f, dt) }
        val star = if (f != null) subject else c; s.clear[3] = ease(s.clear[3], if (star != null) 1f else 0f, if (f != null && star != null) 30f else 2.5f, dt); if (s.clear[3] < 0.01f) s.clear[3] = 0f; star?.let { c -> s.clear[0] = c.at.x; s.clear[1] = c.at.z; s.clear[2] = c.cast.radius }
        val breathe = if (f != null) 0.25f else 1f
        e.at.set(at).add(sin(s.time * 0.31f) * 0.035f * breathe, sin(s.time * 0.43f) * 0.025f * breathe, 0f); e.at.y = max(e.at.y, land.height(e.at.x, min(e.at.z, land.z1)) + 0.45f); e.look.set(look)
        e.fov = fov; e.depth = depth; e.falloff = if (c != null && f == null) 9f + depth * 4 else 46f; e.blur = 1f
        val level = if (look.x > 15.5f) 0f else nearestLevel(look.x); s.mirrorLevel = level - Region.drought(s.grow, look.x)
    }
    private fun min(a: Float, b: Float) = if (a < b) a else b
    private fun nearestLevel(x: Float): Float { for (k in 0..24) { val v = land.level(x, -5.5f + (if (k % 2 == 0) k else -k) * 0.22f); if (v != Land.NONE) return v }; return 0f }
    val moving get() = abs(vx) > 0.3f

    companion object { const val SPAN = 15.5f; const val TILT = 0.27f; const val FOV = 0.84f; const val NEAR = -3.4f; const val FAR = 2.6f }
}
