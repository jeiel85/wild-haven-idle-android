package com.jeiel85.wildhavenidle.world

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 골짜기에 사는 동물 하나. [vigor]는 회복한 정도, [family]는 야생에서 온 소식의 수. */
class Resident(val id: String, val vigor: Float, val wild: Boolean, val family: Int, /** 제 서식지가 아직 안개에 덮여 있어 숲에서 지낸다. */ val guest: Boolean = false)

/** 저장된 게임을 골짜기의 모습으로 옮긴 것. [grow]는 [Scene.grow]와 같은 차례다. */
class Outlook(val grow: FloatArray, val open: BooleanArray, val residents: List<Resident>)

/** 골짜기에서 일어난 일. 화면 쪽이 받아 점수와 소리로 바꾼다. 자리는 화면의 0~1. */
sealed interface Happening {
    class Swept(val chain: Int, val golden: Boolean, val x: Float, val y: Float) : Happening
    class Wings(val x: Float, val y: Float) : Happening
    class Touched(val id: String) : Happening
    class Breeze(val x: Float, val y: Float) : Happening
    /** 연출의 한 대목. */
    class Cue(val reel: Reel, val id: String, val step: Int) : Happening
    class Ended(val reel: Reel, val id: String) : Happening
}
enum class Reel { INTRO, WELCOME, RESCUE, RELEASE, FAMILY, OPEN, FINALE }

/** 화면 위에 표식을 얹을 동물의 자리. */
class Mark(val id: String, val x: Float, val y: Float, val act: Act, val wild: Boolean, val size: Float)
/** 한 장면의 요약. 화면 쪽은 이것만 읽는다. */
class Glance(val marks: List<Mark>, val night: Float, val hour: Float, val region: Int, val reel: Reel?, val veil: Float, val watched: String?, val act: Act?, val x: Float)

/** 살아 있는 골짜기 전체. 그리는 기기와 상관없이 같은 차례로 흐른다. */
class Valley(gl: Gl, source: Source, startHour: Float, private val rng: Random = Random(System.nanoTime())) {
    val stage = Stage(gl, source); val scene = Scene(); val lens = Lens(stage.valley!!.land); val herd = Herd(stage.valley!!, source, rng.nextInt())
    private val land = stage.valley!!.land
    val happenings = ArrayDeque<Happening>()
    private var outlook: Outlook? = null; private val target = FloatArray(12); private val mistTo = FloatArray(3)
    private val homes = HashMap<String, Creature>()
    var hour = startHour; private var hourHeld: Float? = null
    private var veil = 1f; private var veilTo = 0f

    // 떠다니는 빛
    private class Light { var on = false; val p = Vec(); var age = 0f; var golden = false; var gone = -1f; var seed = 0f; val drift = Vec() }
    private val lights = Array(Motes.LIGHTS) { Light() }; private var nextLight = 1f; private var chain = 0; private var chainLeft = 0f; private var sinceGold = 0
    private var wingLeft = 0f; private var wingNext = 50f; private val wing = Vec(); private var gustNext = 0
    private val screen = FloatArray(3); private val ray = Vec(); private val hit = Vec()
    private var width = 540; private var height = 1170
    /** 화면 아래쪽을 판이 덮은 정도(0~1). 볼거리를 남은 자리 가운데로 올린다. */
    var cover = 0f; private var coverNow = 0f
    /** 화면 오른쪽을 판이 이만큼 덮는다(0~1). 주인공이 남은 자리의 가운데로 온다. */
    var aside = 0f; private var asideNow = 0f
    private var reel: Reel? = null; private var reelId = ""; private var reelStep = -1; private var paused = false

    /** 저장된 상태를 받아들인다. [sudden]이면 자라는 모습을 건너뛰고 바로 그 모습이 된다. */
    fun sync(o: Outlook, sudden: Boolean = false) {
        outlook = o; o.grow.copyInto(target); for (i in 0..2) mistTo[i] = if (o.open[i]) 0f else 1f
        if (sudden) { target.copyInto(scene.grow); mistTo.copyInto(scene.mist) }
        if (o.open[Region.WETLAND]) lens.right = 38.5f; if (o.open[Region.MOUNTAIN]) lens.left = -38.5f
        val want = HashMap<String, Resident>(); val young = HashSet<String>()
        for (r in o.residents) { want[r.id] = r; if (r.wild && r.family >= 2) want["${r.id}+"] = r; if (r.wild && r.family >= 3) { want["${r.id}*"] = r; young += "${r.id}*" } }
        for (k in homes.keys.filter { it !in want }) { herd.all.remove(homes.remove(k)); if (lens.follow != null && lens.follow !in herd.all) lens.watch(null) }
        for ((k, r) in want) {
            val c = homes[k]
            if (c == null) { homes[k] = herd.add(r.id, !r.wild, k in young, r.guest).also { it.vigor = r.vigor; it.key = k } }
            else { c.vigor = r.vigor; if (c.atHome == r.wild && !c.scripted) { c.atHome = !r.wild }; if (c.guest != r.guest && !c.scripted) { c.guest = r.guest; herd.settle(c) } }
        }
    }

    fun resize(w: Int, h: Int) { width = w; height = h; stage.resize(w, h) }
    fun creature(id: String): Creature? = homes[id]
    fun watch(id: String?) { lens.watch(id?.let { homes[it] }); herd.watched = lens.follow }
    /** 지켜보는 동물이 곧 [act]를 하도록 이끈다. */
    fun invite(id: String, act: Act) { homes[id]?.wish = act }

    // ─── 손길 ───
    fun drag(dx: Float, dy: Float, x: Float, y: Float) { if (reel != null) return; lens.drag(dx, dy * height / width); catchNear(x, y, 0.075f) }
    fun tap(x: Float, y: Float) {
        if (reel != null) return
        if (wingLeft > 0 && near(wing, x, y, 0.12f)) { wingLeft = 0f; wingNext = 75f + rng.nextFloat() * 40; happenings += Happening.Wings(x, y); return }
        val any = catchNear(x, y, 0.07f); scene.eye.ray(x, y, ray); val c = herd.pick(scene.eye.at, ray)
        if (!any && c != null) { c.look.set(scene.eye.at); c.lookFor = 2f; happenings += Happening.Touched(c.key.trimEnd('+', '*')); return }
        ground(x, y)?.let { gust(it.x, it.z, 1.15f); happenings += Happening.Breeze(x, y) }
    }
    fun gust(x: Float, z: Float, power: Float) { val k = gustNext * 4; gustNext = (gustNext + 1) % 4; scene.gusts[k] = x; scene.gusts[k + 1] = z; scene.gusts[k + 2] = 0.2f; scene.gusts[k + 3] = power }
    private fun ground(x: Float, y: Float): Vec? {
        scene.eye.ray(x, y, ray); hit.set(scene.eye.at); for (i in 0 until 90) { hit.add(ray, 0.35f + i * 0.006f); if (hit.y < land.height(hit.x, hit.z)) return hit }; return null
    }
    private fun near(p: Vec, x: Float, y: Float, r: Float): Boolean { if (!scene.eye.project(p, screen)) return false; val dx = screen[0] - x; val dy = (screen[1] - y) * height / width; return dx * dx + dy * dy < r * r }
    private fun catchNear(x: Float, y: Float, r: Float): Boolean { var any = false; for (l in lights) if (l.on && l.gone < 0 && near(l.p, x, y, r)) { take(l); any = true }; return any }
    private fun take(l: Light) {
        l.gone = 0f; chain = if (chainLeft > 0) chain + 1 else 1; chainLeft = CHAIN_SECONDS; scene.eye.project(l.p, screen); happenings += Happening.Swept(chain, l.golden, screen[0], screen[1])
    }

    // ─── 시간 ───
    fun update(rawDt: Float, calm: Boolean = false) {
        val dt = min(rawDt, 0.1f); val s = scene; s.time += dt
        hour = (hour + dt * (if (hour > 20.5f || hour < 4.8f) NIGHT_SPEED else DAY_SPEED)) % 24f; s.light.set(hourHeld ?: hour)
        for (i in 0 until 12) s.grow[i] = if (abs(target[i] - s.grow[i]) < 0.0005f) target[i] else ease(s.grow[i], target[i], 0.9f, dt)
        for (i in 0..2) s.mist[i] = if (reel == Reel.OPEN) s.mist[i] else ease(s.mist[i], mistTo[i], 0.8f, dt)
        for (i in 0..3) { val k = i * 4; if (s.gusts[k + 3] > 0) { s.gusts[k + 2] += dt * 6.5f; s.gusts[k + 3] = max(0f, s.gusts[k + 3] - dt * 1.35f); val r = s.gusts[k + 2]; for (l in lights) if (l.on && l.gone < 0) { val dx = l.p.x - s.gusts[k]; val dz = l.p.z - s.gusts[k + 1]; if (r < GUST_REACH && dx * dx + dz * dz < r * r) take(l) } } }
        if (chainLeft > 0) { chainLeft -= dt; if (chainLeft <= 0) chain = 0 }
        if (veil != veilTo) veil = if (veilTo > veil) min(veilTo, veil + dt * 3f) else max(veilTo, veil - dt * 1.6f)
        herd.update(s, dt); lens.update(s, dt); direct(); floats(dt, calm)
        // 아래를 덮은 판만큼 볼거리를 위로 올린다.
        coverNow = ease(coverNow, if (reel != null) 0f else cover, 6f, dt); if (coverNow > 0.01f) { val e = s.eye; val d = e.focus; val k = coverNow * d * kotlin.math.tan(e.fov / 2) * 0.9f; e.look.y -= k; e.at.y -= k * 0.25f; e.depth += k * 0.5f }
        asideNow = ease(asideNow, aside, 6f, dt)
        if (asideNow > 0.01f) { val e = s.eye; val dx = e.look.x - e.at.x; val dz = e.look.z - e.at.z; val flat = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f); val k = asideNow * e.focus * kotlin.math.tan(e.fov * 0.5f) * width / height; e.at.add(-dz / flat * k, 0f, dx / flat * k); e.look.add(-dz / flat * k, 0f, dx / flat * k) }
    }

    private fun floats(dt: Float, calm: Boolean) {
        val s = scene; val e = s.eye; val m = s.motes; nextLight -= dt
        if (nextLight <= 0 && reel == null && !calm) {
            nextLight = 0.55f + rng.nextFloat() * 0.45f
            if (lights.count { it.on && it.gone < 0 } < (if (lens.follow != null) 4 else 13)) lights.firstOrNull { !it.on }?.let { l ->
                l.on = true; l.age = 0f; l.gone = -1f; l.seed = rng.nextFloat() * 20; l.golden = ++sinceGold > 14 && rng.nextFloat() < 0.07f; if (l.golden) sinceGold = 0
                val half = e.focus * kotlin.math.tan(e.fov / 2) * width / height * 0.92f; val x = e.look.x + (rng.nextFloat() * 2 - 1) * half; val z = clamp(e.look.z + (rng.nextFloat() * 2 - 1.05f) * (if (lens.follow != null) 1.5f else 3.6f), -7f, 4.5f)
                l.p.set(x, max(land.height(x, z), herd.waterAt(x, z)) + 0.4f + rng.nextFloat() * 0.5f, z); l.drift.set((rng.nextFloat() - 0.35f) * 0.3f, 0.10f + rng.nextFloat() * 0.12f, (rng.nextFloat() - 0.5f) * 0.2f)
            }
        }
        var n = 0; m.goldMask = 0
        for (l in lights) {
            if (!l.on) continue
            l.age += dt; var size = smooth(0f, 1f, l.age)
            if (l.gone >= 0) { l.gone += dt * 1.9f; size = 1f - smooth(0.55f, 1f, l.gone) + 0.35f * sin(min(1f, l.gone) * PI.toFloat()); l.p.y += dt * (1.2f + l.gone * 3.4f); l.p.add(e.at.x * 0.05f * dt - l.p.x * 0.05f * dt, 0f, dt * 1.1f); if (l.gone >= 1f) { l.on = false; continue } }
            else { l.p.add((l.drift.x + sin(s.time * 0.6f + l.seed) * 0.16f) * dt, l.drift.y * dt * (if (l.age < 9f) 1f else 0.1f), (l.drift.z + cos(s.time * 0.5f + l.seed) * 0.12f) * dt); if (l.age > 22f) { size *= smooth(24f, 22f, l.age); if (l.age > 24f) { l.on = false; continue } } }
            if (n < Motes.LIGHTS) { val k = n * 4; m.lights[k] = l.p.x; m.lights[k + 1] = l.p.y; m.lights[k + 2] = l.p.z; m.lights[k + 3] = size * (if (l.golden) 1.35f else 1f); if (l.golden) m.goldMask = m.goldMask or (1 shl n); n++ }
        }
        m.lightCount = n
        // 금빛 나비는 가끔 지나가고, 흰 나비는 꽃이 핀 곳에서 늘 논다.
        wingNext -= dt; if (wingLeft > 0) wingLeft -= dt else if (wingNext <= 0 && reel == null && !calm && s.light.night < 0.6f) { wingLeft = 15f; wingNext = 90f }
        val half = e.focus * 0.24f; val t = s.time; val k0 = 1f - abs(wingLeft - 7.5f) / 7.5f
        if (wingLeft > 0) wing.set(e.look.x + mix(-half * 1.6f, half * 1.6f, 1 - wingLeft / 15f) + sin(t * 1.9f) * 0.5f, land.height(e.look.x, e.look.z) + 1.5f + sin(t * 2.7f) * 0.35f, e.look.z + 1f + sin(t * 1.1f) * 1.2f) else wing.set(0f, -50f, 0f)
        wing(m, 0, wing, t * 1.9f + 1.2f); m.wingCount = 1; if (k0 < 0) m.wingCount = 1
        val life = Region.life(s.grow, e.look.x); if (s.light.night < 0.5f) for (i in 1..(life * 4.9f).toInt()) { val x = e.look.x + sin(t * 0.13f * i + i * 2.1f) * half * 1.3f; val z = clamp(e.look.z + cos(t * 0.17f + i * 1.7f) * 3f, -4f, 4.5f); hit.set(x, land.height(x, z) + 0.55f + sin(t * 1.3f + i) * 0.3f, z); wing(m, m.wingCount++, hit, t * 0.8f + i * 2f) }
    }
    private fun wing(m: Motes, i: Int, p: Vec, a: Float) { val k = i * 4; m.wings[k] = p.x; m.wings[k + 1] = p.y; m.wings[k + 2] = p.z; m.wings[k + 3] = a }

    // ─── 연출 ───
    val playing get() = reel
    /** [id] 동물이나 서식지의 연출을 시작한다. */
    fun play(r: Reel, id: String = "") {
        reel = r; reelId = id; reelStep = -1; veil = 1f; veilTo = 0f; lens.watch(null); herd.watched = null; val c = homes[id]
        when (r) {
            Reel.INTRO -> { hourHeld = 6.3f; val b = homes["rabbit_001"]; val bx = b?.at?.x ?: 0f; val bz = b?.at?.z ?: 0f; val by = land.height(bx, bz); b?.hold(); b?.yaw = -0.45f; b?.begin(Act.LIE, 14f); lens.play(Film(9.5f) { t, at, look -> val k = smooth(0f, 8.5f, t); if (t > 3f) b?.let { it.look.set(at); it.lookFor = 2f }; hourHeld = mix(5.9f, 7.0f, clamp(t / 9f)); at.set(mix(7f, bx + 0.9f, k), mix(8.5f, by + 1.0f, k), mix(21f, bz + 3.5f, k)); look.set(mix(-4f, bx, k), mix(2.4f, by + 0.22f, k), mix(-8f, bz, k)); mix(0.9f, 0.62f, k) }) }
            Reel.WELCOME -> { val o = outlook; val a = if (o?.open?.get(Region.MOUNTAIN) == true) -31f else -8f; val b = if (o?.open?.get(Region.WETLAND) == true) 27f else 8f; lens.play(Film(11f) { t, at, look -> val k = smooth(0f, 11f, t); val x = mix(a, b, k); hourHeld = mix(7.2f, 9.5f, k); val y = land.height(x, 0f); at.set(x + mix(1.5f, -1.5f, k), y + 4.4f - 1.2f * sin(k * PI.toFloat()), 12.5f); look.set(x, y + 0.9f, -2.2f); 0.86f }) }
            // 다가갈수록 몸에서 얼굴로 눈길을 옮긴다.
            Reel.RESCUE -> if (c != null) { hourHeld = 6.5f; c.scripted = true; c.vigor = 0f; val a = if (c.at.x > 20f) -0.5f else 0.6f; c.yaw = a * 0.6f - (if (a > 0) 0.6f else -0.6f); c.hold(); c.begin(Act.SLEEP, 99f); lens.play(Film(6.2f) { t, at, look -> val k = smooth(0f, 6f, t); if (t > 2.6f && c.act == Act.SLEEP) { c.begin(Act.LIE, 99f); c.look.set(at); c.lookFor = 9f }; val d = mix(5.2f, 2.4f, k) * (0.45f + c.extent * mix(0.62f, 0.78f, k)); val u = a * mix(1.5f, 0.6f, k); val h = c.headAt(); val to = 0.7f * k; look.set(mix(c.at.x, h.x, to), mix(c.at.y + c.tall * 0.30f, h.y, to), mix(c.at.z, h.z, to)); at.set(look.x + sin(u) * d, look.y + d * mix(0.32f, 0.20f, k), look.z + cos(u) * d); mix(0.74f, 0.58f, k) }, c) } else end()
            Reel.RELEASE -> if (c != null) release(c) else end()
            Reel.FAMILY -> if (c != null) { lens.watch(c); lens.cut(scene); reelClock = 0f } else end()
            Reel.OPEN -> { val wet = id == "wetland_001"; val i = if (wet) Region.WETLAND else Region.MOUNTAIN; val from = if (wet) 15f else -14f; val to = if (wet) 25.5f else -29.5f; lens.play(Film(8f) { t, at, look -> val k = smooth(0.3f, 7f, t); hourHeld = mix(5.8f, 7.6f, k); scene.mist[i] = 1f - smooth(0.8f, 5f, t); val x = mix(from, to, k); val y = land.height(x, 0f); at.set(x + (if (wet) -2.5f else 2.5f) * (1 - k), y + mix(6.5f, 4.6f, k), mix(17f, 14.5f, k)); look.set(x + (if (wet) 1f else -1f) * (1 - k) * 3f, y + 0.7f, -3f); 0.84f }) }
            Reel.FINALE -> lens.play(Film(14f) { t, at, look -> val k = smooth(0f, 14f, t); hourHeld = mix(17.2f, 18.6f, k); val x = mix(30f, -30f, k); at.set(x, 9f + 3f * sin(k * PI.toFloat()), 17.5f); look.set(x - 1.5f, 2.6f, -6f); 0.9f })
        }
    }
    private var reelClock = 0f

    private fun release(c: Creature) {
        hourHeld = 6.7f; c.scripted = true; c.vigor = 1f; c.hold(); val side = if (c.at.x > 15f) 1f else if (c.at.x < -15f) 1f else -1f
        val sx = when (Region.at(c.species.x)) { Region.WETLAND -> 30.5f; Region.MOUNTAIN -> -27.5f; else -> 3.2f }; val sz = 1.4f
        c.put(sx, sz); c.yaw = 0.25f * side; c.begin(Act.STAND, 99f); val bird = c.species.gait == Gait.BIRD; val size = 0.45f + c.extent * 0.62f; var step = 0; val from = Vec(); val last = Vec(); val lastLook = Vec()
        val gx = sx + side * 9.5f; val gz = -3.0f
        lens.play(Film(13f) { t, at, look ->
            hourHeld = mix(6.1f, 7.4f, clamp(t / 12f))
            if (step == 0 && t > 0.4f) { step = 1; c.look.set(c.at.x + 1f, c.at.y + c.tall, c.at.z + 6f); c.lookFor = 2.2f }
            if (step == 1 && t > 2.7f) { step = 2; if (bird) { c.begin(Act.GREET, 99f) } else c.go(mix(sx, gx, 0.42f), mix(sz, gz, 0.42f), false, Act.STAND) }
            if (step == 2 && t > (if (bird) 3.9f else 6.2f)) { step = 3; if (bird) c.fly(gx + side * 8f, land.height(gx, gz) + 7.5f, -13f, Act.STAND) else { c.hasGoal = false; c.begin(Act.STAND, 99f); c.look.set(at); c.lookFor = 2.2f } }
            if (step == 3 && !bird && t > 8.1f) { step = 4; c.go(gx, gz, true, Act.STAND) }
            if (step in 3..4 && t > 8.6f) { step = 5; gust(c.at.x, c.at.z, 1.6f); from.set(c.at) }
            val early = smooth(2.4f, 4.2f, t); val d = size * mix(2.9f, 4.4f, early); val u = mix(0.45f * side, -0.95f * side, early)
            look.set(c.at.x, c.at.y + c.tall * 0.55f, c.at.z); at.set(look.x + sin(u) * d, max(look.y + d * mix(0.14f, 0.24f, early), land.height(look.x + sin(u) * d, look.z + cos(u) * d) + 0.4f), look.z + cos(u) * d)
            if (t < 8.6f) { last.set(at); lastLook.set(look) } else { val k = smooth(8.6f, 12.8f, t); at.set(mix(last.x, sx, k), mix(last.y, land.height(sx, 2f) + 7.4f, k), mix(last.z, 17.5f, k)); look.set(mix(look.x, sx, k), mix(look.y, land.height(sx, -3f) + 1.0f, k), mix(look.z, -4f, k)) }
            mix(0.60f, 0.86f, smooth(8.6f, 12.5f, t))
        }, c)
    }

    /** 연출의 대목을 알리고, 끝나면 원래 시간으로 돌아온다. */
    private fun direct() {
        val r = reel ?: return
        if (r == Reel.FAMILY) { reelClock += 1 / 60f; if (reelStep < 0) { reelStep = 0; happenings += Happening.Cue(r, reelId, 0) }; return }
        val step = lens.filmTime.toInt(); if (step > reelStep) { reelStep = step; happenings += Happening.Cue(r, reelId, step) }
        if (lens.film == null) end()
    }
    fun skip() { if (reel != null) { lens.play(null); end() } }
    private fun end() {
        val r = reel ?: return; reel = null; val c = homes[reelId]
        hourHeld?.let { hour = it }; hourHeld = null
        if (c != null) { c.scripted = false; if (r == Reel.RELEASE) { c.atHome = false; val s = c.species; c.hold(); herd.settle(c) ; c.begin(if (s.perches) Act.PERCH else Act.STAND, 3f) } else if (r == Reel.RESCUE) c.begin(Act.LIE, 6f) }
        if (r == Reel.OPEN) for (i in 0..2) scene.mist[i] = mistTo[i]
        happenings += Happening.Ended(r, reelId)
    }
    val reelSeconds get() = lens.filmTime

    fun glance(): Glance {
        val e = scene.eye; val marks = ArrayList<Mark>()
        for ((k, c) in homes) { if (k.last() == '+' || k.last() == '*') continue; ray.set(c.at).add(0f, c.tall * (if (c.resting) 0.75f else 1.12f) + 0.12f, 0f); if (e.project(ray, screen) && screen[0] in -0.05f..1.05f && screen[1] in -0.05f..1.05f && screen[2] < 34f) marks += Mark(k, screen[0], screen[1], c.seen, !c.atHome, c.extent / screen[2]) }
        return Glance(marks, scene.light.night, hour, Region.at(e.look.x), reel, veil, lens.follow?.key, lens.follow?.seen, e.look.x)
    }

    companion object {
        const val CHAIN_SECONDS = 1.8f; const val GUST_REACH = 3.9f
        /** 하루가 도는 빠르기(시/초). 낮은 천천히, 밤은 조금 빠르게. */
        const val DAY_SPEED = 0.019f; const val NIGHT_SPEED = 0.034f
        /** 가꿀 때마다 눈이 향하는 자리. */
        val PLACES = floatArrayOf(1f, 3f, -5f, 20.5f, 22.5f, 26f, -21f, -31f, -37.5f)
        fun life(levels: Int): Float = 1f - exp(-levels / 46f)
    }
}
