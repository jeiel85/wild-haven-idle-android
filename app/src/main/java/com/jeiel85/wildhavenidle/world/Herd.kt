package com.jeiel85.wildhavenidle.world

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 골짜기에 사는 동물 모두. 저마다 할 일을 고르고, 물과 나무를 비켜 다닌다. */
class Herd(private val valley: ValleyPainter, private val source: Source, private val seed: Int = 7) {
    private val land = valley.land
    private val rng = Random(seed)
    private val beasts = HashMap<String, Beast>()
    val all = ArrayList<Creature>()
    private val grow = FloatArray(12)
    /** 사용자가 지켜보는 동물. 잠시 멈추고 이쪽을 본다. */
    var watched: Creature? = null
    private var ringNext = 0
    private val nose = Vec()

    private fun beast(name: String) = beasts.getOrPut(name) { Beast(name, source.open("$name.beast")) }

    /** 회복 중이거나 돌아간 동물을 들인다. [home]이 참이면 회복하는 보금자리에서 산다. */
    fun add(id: String, home: Boolean, baby: Boolean = false): Creature {
        val s = Species.find(id); val c = Creature(s, beast(s.mesh), land, rng.nextInt(), baby); c.atHome = home; settle(c); c.begin(if (c.species.perches) Act.PERCH else Act.STAND, rng.nextFloat() * 3); all += c; return c
    }
    /** 지금 사는 곳의 빈자리에 세운다. */
    fun settle(c: Creature) {
        val s = c.species; val home = c.atHome; val p = Vec(); val cx = if (home) s.x else s.wildX; val cz = if (home) s.z else s.wildZ; spot(c, cx, cz, if (home) 1.4f else s.range, p, free = true); c.put(p.x, p.z); if (s.perches) perch(c, now = true)
    }

    fun waterAt(x: Float, z: Float): Float { val l = if (x > 16f) 0f else land.level(x, z); return if (l == Land.NONE) -50f else l - Region.drought(grow, x) }
    private fun depth(x: Float, z: Float) = waterAt(x, z) - land.height(x, z)

    private fun free(c: Creature, x: Float, z: Float): Boolean {
        if (x < land.x0 + 2 || x > land.x1 - 2 || z < land.z0 + 9 || z > 7.2f) return false
        val s = c.species; val d = depth(x, z); val leg = c.beast.legLength * c.scale
        if (s.floats) { if (d < 0.10f || d > 3f) return false } else if (s.wades) { if (d > leg * 0.55f) return false } else if (!s.swims && d > leg * 0.16f) return false
        if (land.slope(x, z) > (if (s.mesh == "goral" || s.mesh == "marten") 1.1f else 0.75f)) return false
        val r = c.cast.radius * 0.55f
        for (t in valley.trunks) { val ch = t[3].toInt(); val g = if (ch >= 128) 1 - grow[ch - 128] else grow[ch]; if (t[4] > 0.002f && g < t[4]) continue; val dx = t[0] - x; val dz = t[1] - z; val q = t[2] + r; if (dx * dx + dz * dz < q * q) return false }
        return true
    }
    private fun clearWay(c: Creature, x: Float, z: Float): Boolean {
        val dx = x - c.at.x; val dz = z - c.at.z; val n = max(2, (sqrt(dx * dx + dz * dz) / 0.35f).toInt()); var bad = 0
        for (i in 2..n) { val k = i / n.toFloat(); if (!free(c, c.at.x + dx * k, c.at.z + dz * k)) { if (i > n * 0.2f || ++bad > 3) return false } }
        return true
    }
    private fun spot(c: Creature, x: Float, z: Float, r: Float, out: Vec, free: Boolean = false): Boolean {
        for (i in 0 until 40) { val a = rng.nextFloat() * TAU; val q = sqrt(rng.nextFloat()) * r * (if (i > 24) 1.6f else 1f); val px = x + cos(a) * q; val pz = z + sin(a) * q * 0.75f; if (free(c, px, pz) && (free || clearWay(c, px, pz))) { out.set(px, 0f, pz); return true } }
        if (free) out.set(x, 0f, z); return false
    }

    /** 가장 가까운 물가: 발은 마르고 코는 물에 닿는 자리. */
    private fun shore(c: Creature, out: Vec): Boolean {
        var best = 99f; val reach = c.cast.radius * 0.5f + 0.15f
        for (i in 0 until 90) {
            val a = rng.nextFloat() * TAU; val q = 1.5f + rng.nextFloat() * 9f; val x = c.at.x + cos(a) * q; val z = c.at.z + sin(a) * q; if (q > best || !free(c, x, z) || depth(x, z) > 0.02f) continue
            for (k in 0 until 8) { val b = k * TAU / 8; val wx = x + sin(b) * reach; val wz = z + cos(b) * reach; if (depth(wx, wz) in 0.05f..0.6f && clearWay(c, x, z)) { best = q; out.set(x, b, z); break } }
        }
        return best < 99f
    }

    /** 헤엄칠 만큼 깊은 가까운 물. */
    private fun pond(c: Creature, out: Vec): Boolean { for (i in 0 until 60) { val a = rng.nextFloat() * TAU; val q = 2f + rng.nextFloat() * 6f; val x = c.at.x + cos(a) * q; val z = c.at.z + sin(a) * q; if (depth(x, z) > c.beast.legLength * c.scale * 0.8f && free(c, x, z)) { out.set(x, 0f, z); return true } }; return false }

    private fun perch(c: Creature, now: Boolean) {
        val list = PERCHES.getValue(c.species.mesh); val p = list[(list.indexOfFirst { abs(it[0] - c.at.x) < 0.2f && abs(it[2] - c.at.z) < 0.2f } + 1 + rng.nextInt(max(1, list.size - 1))) % list.size]
        val y = max(land.height(p[0], p[2]), waterAt(p[0], p[2])) + p[1]
        if (now) c.put(p[0], p[2], y - land.height(p[0], p[2])) else c.fly(p[0], y, p[2], Act.PERCH, y - land.height(p[0], p[2]))
    }

    private fun decide(c: Creature, night: Boolean) {
        val s = c.species; val r = rng.nextFloat(); val tired = 1 - c.vigor; val sleepy = (night != s.nocturnal); val p = Vec(); val hx = if (c.atHome) s.x else s.wildX; val hz = if (c.atHome) s.z else s.wildZ; val range = s.range * (if (c.atHome) mix(0.35f, 1f, c.vigor) else 1.5f)
        if (c.vigor < 0.12f) { if (r < 0.75f) c.begin(if (sleepy || r < 0.4f) Act.SLEEP else Act.LIE, 8f + rng.nextFloat() * 10) else c.begin(Act.STAND, 2f + rng.nextFloat() * 3); return }
        if (s.perches) { if (r < 0.30f + 0.2f * c.vigor && c.vigor > 0.45f) perch(c, false) else c.begin(if (sleepy) Act.SLEEP else Act.PERCH, 4f + rng.nextFloat() * 7); return }
        if (sleepy && r < 0.62f) { if (c.act == Act.LIE || c.act == Act.SLEEP || r < 0.3f) c.begin(Act.SLEEP, 14f + rng.nextFloat() * 16) else if (spot(c, hx, hz, 1.6f, p)) c.go(p.x, p.z, false, Act.SLEEP) else c.begin(Act.SLEEP, 14f); return }
        // 지켜보는 쪽이 기다리는 일이 있으면 그 일을 먼저 한다.
        c.wish?.let { w ->
            c.wish = null
            when (w) {
                Act.DRINK -> if (!s.floats && shore(c, p)) { c.go(p.x, p.z, true, Act.DRINK); c.drinkYaw = p.y; return }
                Act.WALK, Act.RUN -> if (spot(c, hx, hz, max(3.5f, range), p)) { c.go(p.x, p.z, w == Act.RUN, Act.STAND); return }
                Act.FLY -> if (s.perches) { perch(c, false); return } else if (spot(c, hx, hz, max(4f, range), p, free = true)) { c.fly(p.x, if (s.floats) waterAt(p.x, p.z) else land.height(p.x, p.z), p.z, Act.STAND); return }
                Act.SWIM -> if (s.floats) { c.begin(Act.STAND, 6f); return } else if (pond(c, p)) { c.go(p.x, p.z, false, Act.STAND); return }
                else -> { c.begin(w, 7f + rng.nextFloat() * 4); return }
            }
        }
        val rest = 0.10f + tired * 0.30f
        when {
            r < rest -> c.begin(if (s.sits && rng.nextFloat() < 0.6f) Act.SIT else if (s.gait == Gait.BIRD) Act.STAND else Act.LIE, 5f + rng.nextFloat() * 8)
            r < rest + 0.16f && !s.floats && shore(c, p) -> { c.go(p.x, p.z, false, Act.DRINK); c.drinkYaw = p.y }
            r < rest + 0.34f && s.grazes -> c.begin(Act.GRAZE, 5f + rng.nextFloat() * 7)
            r < rest + 0.28f && s.digs -> c.begin(Act.DIG, 2.5f + rng.nextFloat() * 3)
            r < rest + 0.40f && s.rears && c.vigor > 0.5f -> c.begin(Act.REAR, 2.5f + rng.nextFloat() * 2.5f)
            r < rest + 0.50f && c.vigor > 0.6f && friend(c)?.let { f -> spot(c, f.at.x, f.at.z, 1.7f, p) && run { c.go(p.x, p.z, c.vigor > 0.8f && rng.nextFloat() < 0.5f, Act.STAND); c.look.set(f.headAt()); true } } == true -> {}
            r < rest + 0.56f && s.gait == Gait.BIRD && !s.perches && c.vigor > 0.8f && spot(c, hx, hz, range, p, free = true) -> { val w = waterAt(p.x, p.z); c.fly(p.x, if (s.floats) w else land.height(p.x, p.z), p.z, Act.STAND) }
            spot(c, hx, hz, range, p) -> c.go(p.x, p.z, c.vigor > 0.75f && rng.nextFloat() < (if (s.gait == Gait.BOUND) 0.35f else 0.16f), if (s.grazes && rng.nextFloat() < 0.6f) Act.GRAZE else Act.STAND)
            else -> c.begin(Act.STAND, 2f + rng.nextFloat() * 3)
        }
    }
    private fun friend(c: Creature): Creature? = all.filter { it !== c && it.species === c.species && it.at.distance(c.at) < 12f }.randomOrNull(rng)

    fun update(s: Scene, dt: Float) {
        s.grow.copyInto(grow); val night = s.light.night > 0.55f; var n = 0; s.bodies.fill(0f); for (i in 0 until 8) { val k = i * 4; if (s.rings[k + 3] > 0) { s.rings[k + 2] += dt * 0.75f; s.rings[k + 3] = max(0f, s.rings[k + 3] - dt * 0.55f) } }
        for (c in all) {
            if (c.act == Act.DRINK && c.clock < 1.2f) c.yaw = easeAngle(c.yaw, c.drinkYaw, 3f, dt)
            if (c.clock > c.until && c.act != Act.FLY && !c.scripted) { if (c === watched && rng.nextFloat() < 0.7f) { c.begin(if (c.species.sits && rng.nextBoolean()) Act.SIT else if (c.species.perches) Act.PERCH else Act.STAND, 3f); c.look.set(s.eye.at); c.lookFor = 2.5f } else decide(c, night) }
            // 가까이 지나가는 동물을 돌아본다.
            if (c.lookFor <= 0 && rng.nextFloat() < dt * 0.25f) all.firstOrNull { it !== c && it.at.distance(c.at) < 5f }?.let { c.look.set(it.headAt()); c.lookFor = 1.5f + rng.nextFloat() * 2 }
            c.update(dt, waterAt(c.at.x, c.at.z), s.time)
            if (c.act == Act.DRINK && c.clock > 1.4f && c.clock % 1.1f < dt) { c.nose(nose); ring(s, nose.x, nose.z, 0.5f) } else if (c.ripple > 0.05f && rng.nextFloat() < dt * 2.2f) ring(s, c.at.x, c.at.z, 0.45f)
            if (n < Scene.BODIES && c.act != Act.FLY && c.perchLift < 0.1f && c.at.distance(s.eye.look) < 16f) { s.bodies[n * 4] = c.at.x; s.bodies[n * 4 + 1] = c.at.z; s.bodies[n * 4 + 2] = c.cast.radius * (if (c.resting) 0.85f else 0.62f); s.bodies[n * 4 + 3] = if (c.resting) 0.55f else 0.38f; n++ }
        }
        s.cast.clear(); for (c in all) s.cast += c.cast
    }
    fun ring(s: Scene, x: Float, z: Float, power: Float) { val k = ringNext * 4; ringNext = (ringNext + 1) % 8; s.rings[k] = x; s.rings[k + 1] = z; s.rings[k + 2] = 0.04f; s.rings[k + 3] = power }

    /** 화면의 한 점에서 뻗은 광선에 가장 가까운 동물. */
    fun pick(eye: Vec, ray: Vec): Creature? {
        var best: Creature? = null; var near = 1e9f; val v = Vec()
        for (c in all) { val size = c.cast.radius; v.set(c.at).add(0f, size * 0.5f, 0f).add(eye, -1f); val t = v.dot(ray); if (t < 0) continue; v.add(ray, -t); val d = v.length(); val r = size * 0.9f + t * 0.022f; if (d < r && d / r + t * 0.01f < near) { near = d / r + t * 0.01f; best = c } }
        return best
    }

    companion object {
        /** 앉는 자리: x, 땅이나 물 위의 높이, z. */
        val PERCHES = mapOf(
            "owl" to listOf(floatArrayOf(-8.8f, 0.30f, -0.9f), floatArrayOf(-12.6f, 0.02f, 0.4f), floatArrayOf(-9.6f, 1.02f, 1.0f), floatArrayOf(-5.0f, 0.02f, 7.0f)),
            "kingfisher" to listOf(floatArrayOf(23.5f, 0.29f, -3.68f), floatArrayOf(25.35f, 1.50f, -7.7f), floatArrayOf(21.4f, 0.29f, -0.04f), floatArrayOf(18.6f, 1.02f, 4.3f)),
        )
    }
}
