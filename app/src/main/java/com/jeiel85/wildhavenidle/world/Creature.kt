package com.jeiel85.wildhavenidle.world

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 지금 하는 일. */
enum class Act { STAND, WALK, RUN, GRAZE, DRINK, SIT, LIE, SLEEP, REAR, DIG, SWIM, FLY, PERCH, GREET }

/** 몸 하나: 자리, 걸음, 자세. 무엇을 할지는 [Herd]가 정하고, 여기서는 그 일을 몸으로 옮긴다. */
class Creature(val species: Species, val beast: Beast, private val land: Land, seed: Int, val baby: Boolean = false) {
    val rng = Random(seed)
    val scale = species.scale * SIZE * (if (baby) 0.52f else 1f)
    val at = Vec(species.x, 0f, species.z); var yaw = rng.nextFloat() * TAU
    var act = Act.STAND; var clock = 0f; var until = 2f
    val goal = Vec(); var hurry = false; var after = Act.STAND; var hasGoal = false
    /** 회복한 정도(0~1). 낮으면 느리고 고개를 숙인다. */
    var vigor = 1f
    /** 회복하는 보금자리에서 산다. 거짓이면 야생으로 돌아간 동물. */
    var atHome = true
    /** 제 서식지가 열릴 때까지 숲에서 지낸다. */
    var guest = false
    val baseX: Float get() = if (guest) -12.4f else if (atHome) species.x else species.wildX
    val baseZ: Float get() = if (guest) (if (atHome) -0.2f else -10.5f) else if (atHome) species.z else species.wildZ
    /** 연출이 몸을 이끄는 동안에는 스스로 할 일을 고르지 않는다. */
    var scripted = false
    var drinkYaw = 0f
    /** 지켜보는 쪽에서 부르는 이름. 짝은 +, 새끼는 *가 붙는다. */
    var key = species.id
    /** 곧 하도록 이끄는 일. */
    var wish: Act? = null
    val look = Vec(); var lookFor = 0f
    val cast = Cast(beast, Pose(beast)).also { it.radius = beast.head.maxOf { h -> h.y } * scale * 0.75f }
    private val pose get() = cast.pose
    /** 몸의 키와, 키와 몸길이를 함께 본 크기. 지켜보는 눈이 얼마나 물러설지 정한다. */
    val tall = beast.head.maxOf { it.y } * scale
    val extent = maxOf(tall, (beast.head.maxOf { it.z } - beast.head.minOf { it.z }) * scale * 0.9f)
    var speed = 0f; private set
    private var phase = rng.nextFloat(); private var turning = 0f; private var life = rng.nextFloat() * 20
    // 자세: 뒷몸과 앞몸을 낮춘 정도, 발을 눕힌 정도, 고개
    private var hind = 0f; private var fore = 0f; private var flat = 0f; private var tuck = 0f; private var bend = 0f; private var droop = 0f; private var shut = 0f; private var curl = 0f
    private var headYaw = 0f; private var headPitch = 0f; private var wing = 0f; private var swim = 0f; private var tailYaw = 0f; private var pitch = 0f; private var roll = 0f; private var groundY = 0f; private var air = 0f; private var hop = 0f
    private var blink = 2f; private var ear = 0f; private var earSide = 1; private var earNext = 1f
    /** 날아가는 길. */
    private val from = Vec(); private val to = Vec(); private var flight = 0f; private var flightTime = 1f; var perchLift = 0f
    var ripple = 0f

    private val b = beast.bones.withIndex().associate { it.value to it.index }
    private fun bone(n: String) = b[n] ?: -1
    private val root = bone("root"); private val spine = bone("spine"); private val chest = bone("chest"); private val neck1 = bone("neck1"); private val neck2 = bone("neck2"); private val head = bone("head"); private val jaw = bone("jaw")
    private val earL = bone("earL"); private val earR = bone("earR"); private val eyeL = bone("eyeL"); private val eyeR = bone("eyeR"); private val tails = IntArray(5) { bone("tail${it + 1}") }.filter { it >= 0 }.toIntArray()
    private val wings = arrayOf(intArrayOf(bone("wL1"), bone("wL2"), bone("wL3")), intArrayOf(bone("wR1"), bone("wR2"), bone("wR3")))
    private val bird = species.gait == Gait.BIRD
    private class Step(val leg: Leg, val offset: Float) { val foot = Vec(); val from = Vec(); val to = Vec(); var t = -1f; var was = 0f; var set = false }
    private val legs: List<Step> = if (bird) listOf(Step(Leg(beast, "hl", false), 0f), Step(Leg(beast, "hr", false), 0.5f))
        else if (species.gait == Gait.BOUND) listOf(Step(Leg(beast, "hl", false), 0f), Step(Leg(beast, "hr", false), 0.04f), Step(Leg(beast, "fl", true), 0.46f), Step(Leg(beast, "fr", true), 0.54f))
        else listOf(Step(Leg(beast, "hl", false), 0f), Step(Leg(beast, "fl", true), 0.25f), Step(Leg(beast, "hr", false), 0.5f), Step(Leg(beast, "fr", true), 0.75f))
    private val legLength = beast.legLength * scale; private val small = species.gait == Gait.BOUND
    private val rootRest = beast.head[root]
    private val bodyLength = if (bird) 0.2f else (beast.head[bone("fl1")].z - beast.head[bone("hl1")].z)
    private val noseRest = Vec().set(beast.head[if (jaw >= 0) jaw else head]).let { j -> Vec(j.x, j.y, j.z + (j.z - beast.head[neck2].z) * (if (bird) 1.1f else 0.9f)) }
    private val reachAngle: Float; private val reachBow: Float; private var reachLong = 1f
    private val q = FloatArray(4); private val v = Vec(); private val home = Vec()

    init {
        // 고개를 숙여 코가 땅에 닿는 각과, 모자라면 앞몸을 얼마나 낮출지 미리 찾는다.
        var angle = 1.9f; var bow = 0.24f; val far = if (bird) 1f else 1.5f
        search@ for (k in 0..16) { // 먼저 목을 뻗고, 그래도 모자랄 때만 앞몸을 조금 낮춘다.
            val drop = clamp(k * 0.03f, 0f, 0.24f); reachLong = mix(1f, far, clamp(k / 10f)); for (a in 2..54) if (noseHeight(a * 0.05f, drop) < 0.045f) { angle = a * 0.05f; bow = drop; break@search }
        }
        reachAngle = angle; reachBow = bow
        pose.grow[head] = if (baby) 1.28f else 1f
        for (w in wings) if (w[0] >= 0) pose.grow[w[0]] = 0.001f
        groundY = land.height(at.x, at.z); at.y = groundY
    }

    private fun noseHeight(a: Float, bow: Float): Float {
        pose.reset(); Quat.euler(pose.world, 0, bow * legUnit() / max(0.1f, bodyLength), 0f, 0f); pose.at[root].set(rootRest); if (bird) { Quat.euler(pose.world, 0, a * 0.42f, 0f, 0f) }
        bendNeck(a); pose.reach[neck1] = reachLong; pose.reach[neck2] = reachLong; pose.solve(); val n = Vec(); Pose.rotate(pose.world, head * 4, noseRest.x - beast.head[head].x, noseRest.y - beast.head[head].y, noseRest.z - beast.head[head].z, n); n.add(pose.at[head]); return n.y / beast.head[head].y
    }
    private fun legUnit() = beast.legLength
    private fun bendNeck(a: Float, yaw: Float = 0f, extra: Float = 0f) { if (bird) { pose.turn(neck1, a * 0.62f, yaw * 0.3f); pose.turn(neck2, a * 0.50f, yaw * 0.3f); pose.turn(head, -a * 0.05f + extra, yaw * 0.5f) } else { pose.turn(neck1, a * 0.60f, yaw * 0.34f); pose.turn(neck2, a * 0.42f, yaw * 0.30f); pose.turn(head, a * -0.40f + extra, yaw * 0.42f) } }

    fun begin(a: Act, seconds: Float) { act = a; clock = 0f; until = seconds }
    /** 곧장 갈 수 없을 때 차례로 지날 자리. */
    private val way = ArrayDeque<Vec>()
    fun go(x: Float, z: Float, run: Boolean, then: Act) { way.clear(); goal.set(x, 0f, z); hurry = run; after = then; hasGoal = true; begin(if (run) Act.RUN else Act.WALK, 40f) }
    fun follow(route: List<Vec>, run: Boolean, then: Act) { go(route[0].x, route[0].z, run, then); way += route.drop(1) }
    fun fly(x: Float, y: Float, z: Float, then: Act, lift: Float = 0f) { from.set(at); to.set(x, y, z); flight = 0f; flightTime = max(1.1f, from.distance(to) / species.run + 0.5f); after = then; perchLift = lift; begin(Act.FLY, 60f) }
    fun put(x: Float, z: Float, lift: Float = 0f) { at.set(x, land.height(x, z) + lift, z); groundY = at.y; perchLift = lift; legs.forEach { it.set = false } }
    /** 걷던 길을 잊고 멈춘다. */
    fun hold() { hasGoal = false; way.clear(); speed = 0f; wing = 0f; air = 0f; hind = 0f; fore = 0f; flat = 0f; tuck = 0f; bend = 0f; droop = 0f; shut = 0f; curl = 0f; legs.forEach { it.set = false } }
    /** 보는 사람의 눈에 보이는 모습. 물에 떠 있으면 서거나 걷는 일도 헤엄이다. */
    val seen get() = if (swim > 0.6f && (act == Act.STAND || act == Act.WALK || act == Act.RUN || act == Act.GREET)) Act.SWIM else act
    val resting get() = act == Act.LIE || act == Act.SLEEP || act == Act.SIT

    fun update(dt: Float, water: Float, time: Float) {
        clock += dt; life += dt
        val depth = water - land.height(at.x, at.z)
        if (act == Act.FLY) fly(dt) else move(dt, water, depth)
        posture(dt, depth); shape(dt, water, time)
        cast.at.set(at)
    }

    private fun move(dt: Float, water: Float, depth: Float) {
        var want = 0f; var turn = 0f
        if (hasGoal && (act == Act.WALK || act == Act.RUN || act == Act.SWIM)) {
            val dx = goal.x - at.x; val dz = goal.z - at.z; val d = sqrt(dx * dx + dz * dz); val face = atan2(dx, dz); val off = wrapAngle(face - yaw)
            val top = (if (hurry) species.run else species.walk) * (if (baby) 1.12f else 1f) * mix(0.55f, 1f, vigor) * (if (swim > 0.5f) 0.7f else 1f)
            want = top * (if (way.isEmpty()) clamp(d / (0.25f + top * 0.45f), 0.25f, 1f) else 1f) * clamp(1.25f - abs(off) * 0.75f, 0.12f, 1f); turn = off
            if (way.isNotEmpty()) { if (d < 0.25f + speed * 0.12f) goal.set(way.removeFirst()) }
            else if (d < 0.10f + speed * 0.06f) { hasGoal = false; begin(after, 3f + rng.nextFloat() * 5f) }
        }
        speed = ease(speed, want, if (want > speed) 2.6f else 4.5f, dt); val rate = clamp(turn * 2.6f, -1f, 1f) * (if (hurry) 3.2f else 2.0f); turning = ease(turning, rate, 6f, dt); yaw += turning * dt
        at.x = clamp(at.x + sin(yaw) * speed * dt, land.x0 + 1f, land.x1 - 1f); at.z = clamp(at.z + cos(yaw) * speed * dt, land.z0 + 1f, land.z1 - 0.5f)
        val deep = species.swims && depth > legLength * 0.55f; swim = ease(swim, if (deep) 1f else 0f, 4f, dt)
        // 앞뒤 발이 디딘 땅의 높이로 몸을 기울인다.
        val l = bodyLength * scale * 0.5f; val f = land.height(at.x + sin(yaw) * l, at.z + cos(yaw) * l); val r = land.height(at.x - sin(yaw) * l, at.z - cos(yaw) * l); val sideX = cos(yaw) * 0.12f; val sideZ = -sin(yaw) * 0.12f
        pitch = ease(pitch, if (bird) 0f else -atan2(f - r, 2 * l) * (1 - swim), 7f, dt); roll = ease(roll, atan2(land.height(at.x + sideX, at.z + sideZ) - land.height(at.x - sideX, at.z - sideZ), 0.24f) * 0.35f * (1 - swim), 6f, dt)
        val g = (if (bird) land.height(at.x, at.z) else (f + r) / 2) + perchLift; groundY = if (abs(g - groundY) > 1.2f) g else ease(groundY, g, 12f, dt)
        at.y = mix(groundY, water - (if (species.floats) 0.075f else 0.115f) * scale + sin(life * 1.9f) * 0.006f, swim); ripple = if (swim > 0.5f) speed else 0f
        wing = ease(wing, if (act == Act.GREET && bird) 0.9f else 0f, 7f, dt); air = ease(air, 0f, 9f, dt)
    }

    private fun fly(dt: Float) {
        flight = min(1f, flight + dt / flightTime); val t = flight; val k = t * t * (3 - 2 * t); val d = from.distance(to); val h = 0.5f + d * 0.13f
        at.set(mix(from.x, to.x, k), mix(from.y, to.y, k) + sin(k * PI.toFloat()) * h, mix(from.z, to.z, k)); groundY = at.y
        yaw = easeAngle(yaw, atan2(to.x - from.x, to.z - from.z), 5f, dt); speed = d / flightTime; pitch = ease(pitch, mix(-0.35f, 0.25f, smooth(0.5f, 0.9f, t)) * (if (t > 0.88f) -2f else 1f), 5f, dt); roll = ease(roll, 0f, 4f, dt); air = ease(air, 1f, 8f, dt)
        wing = ease(wing, if (t > 0.97f) 0f else 1f, 10f, dt); swim = ease(swim, 0f, 5f, dt)
        if (flight >= 1f) { speed = 0f; groundY = at.y; legs.forEach { it.set = false }; begin(after, 6f + rng.nextFloat() * 8f) }
    }

    private fun posture(dt: Float, depth: Float) {
        var h = 0f; var f = 0f; var fl = 0f; var tk = 0f; var bd = 0f; var dr = 0f; var sh = 0f; var cu = 0f
        when (act) {
            Act.GRAZE, Act.DRINK, Act.DIG -> { val k = if (act == Act.GRAZE) clamp(0.97f + 0.05f * sin(life * 5.5f)) else if (act == Act.DIG) 0.90f + 0.10f * sin(life * 7f) else 0.98f; bd = reachAngle * k; f = reachBow }
            Act.SIT -> if (!bird) { h = 0.66f; f = 0.02f; fl = 1f }
            // 뛰는 작은 동물은 다리가 짧고 허벅지가 커서, 더 낮추면 엉덩이가 발목 밑으로 내려가 몸이 뒤집힌다. 웅크린 채 쉰다.
            Act.LIE -> { h = if (bird) 0.72f else if (small) 0.50f else 0.74f; f = if (small) 0.58f else 0.74f; fl = 1f; tk = 1f }
            Act.SLEEP -> { h = if (bird) 0.72f else if (small) 0.50f else 0.78f; f = if (small) 0.62f else 0.80f; fl = 1f; tk = 1f; bd = if (bird) 0f else reachAngle * (if (small) 0.25f else 0.62f); sh = 1f; cu = if (small) 0f else 1f }
            Act.REAR -> { h = 0.34f; f = -1.25f; fl = 0.9f }
            else -> {}
        }
        if (vigor < 0.5f && !resting && bd == 0f) { dr = (0.5f - vigor) * 0.9f }
        val r = if (act == Act.GRAZE || act == Act.DRINK) 3.2f else 4f
        hind = ease(hind, h, r, dt); fore = ease(fore, f, r, dt); flat = ease(flat, fl, 5f, dt); tuck = ease(tuck, tk, 4f, dt); bend = ease(bend, bd, if (act == Act.DIG) 9f else 3f, dt); droop = ease(droop, dr, 2f, dt); shut = ease(shut, sh, 3f, dt); curl = ease(curl, cu, 1.6f, dt)
        // 바라볼 것이 있으면 고개를 돌린다.
        var ty = 0f; var tp = 0f
        if (lookFor > 0f && act != Act.SLEEP && bend < 0.3f) {
            lookFor -= dt; val dx = look.x - at.x; val dz = look.z - at.z; val a = wrapAngle(atan2(dx, dz) - yaw); val lim = if (bird) 1.9f else 1.15f; if (abs(a) < 2.3f) { ty = clamp(a, -lim, lim); tp = clamp(-atan2(look.y - at.y - beast.head[head].y * scale, sqrt(dx * dx + dz * dz)), -0.6f, 0.5f) }
        } else if (rng.nextFloat() < dt * 0.35f) { val a = yaw + (rng.nextFloat() - 0.5f) * 2f; look.set(at.x + sin(a) * 4, at.y + 0.4f + rng.nextFloat() * 0.8f, at.z + cos(a) * 4); lookFor = 1f + rng.nextFloat() * 2f }
        val hr = if (bird) 9f else 4.5f; headYaw = ease(headYaw, ty, hr, dt); headPitch = ease(headPitch, tp, hr, dt)
    }

    private fun shape(dt: Float, water: Float, time: Float) {
        val p = pose; p.reset(); val moving = smooth(0.03f, 0.25f, speed); val running = smooth(species.walk * 1.2f, species.run * 0.9f, speed); val bound = species.gait == Gait.BOUND
        val stride = legLength * (if (bird) 1.5f else if (bound) mix(1.9f, 3.6f, running) else mix(1.55f, 2.7f, running)); if (act != Act.FLY && swim < 0.5f) phase += speed * dt / max(0.05f, stride) else phase += dt * 1.6f
        val duty = if (bound) mix(0.56f, 0.42f, running) else mix(0.66f, 0.44f, running); val a = phase * TAU
        val lively = mix(0.4f, 1f, vigor)
        hop = if (bound) max(0f, sin(a + 0.6f)) * moving * legLength * mix(0.15f, 0.28f, running) else running * abs(sin(a)) * legLength * 0.10f
        val bob = if (bound) 0f else sin(a * 2) * 0.028f * legLength * moving
        // 몸통
        val drop = hind * legLength; val frontDelta = (fore - hind) * legUnit(); val lean = if (bird) 0f else atan2(frontDelta, bodyLength); val neckUp = lean + (if (bird) 0f else pitch)
        val flex = if (bound) sin(a) * 0.20f * moving * (0.4f + 0.6f * running) else 0f
        val birdBow = if (bird) bend * 0.42f else 0f; val flying = air
        Quat.euler(q, 0, lean + pitch - flex + birdBow + flying * 0.25f, yaw, roll + (if (flying > 0.1f) -turning * 0.3f else 0f) + sin(a) * 0.03f * moving * (if (bird) 1.5f else 1f))
        for (i in 0..3) p.world[i] = q[i]
        p.at[root].set(0f, 0f, 0f); val lift = at.y + rootRest.y * scale - drop + bob + hop
        val rz = rootRest.z * scale; p.at[root].set(at.x + sin(yaw) * rz, lift, at.z + cos(yaw) * rz)
        val sway = sin(a) * 0.05f * moving * (if (bound) 0f else 1f) + (if (swim > 0.1f) sin(life * 6) * 0.14f * swim * clamp(speed * 2) else 0f); val arc = clamp(turning * 0.22f, -0.3f, 0.3f)
        p.turn(spine, flex * 0.9f + tuck * 0.06f * (if (bird) 0f else 1f), arc * 0.5f + sway + curl * (if (bird) 0f else 0.60f)); p.turn(chest, flex * 0.8f, arc * 0.5f - sway + curl * (if (bird) 0f else 0.62f))
        val breath = sin(life * (if (act == Act.SLEEP) 1.5f else mix(2.2f, 7f, running))) * (if (act == Act.SLEEP) 0.020f else 0.011f); p.puff[spine] = 1 + breath; p.puff[chest] = 1 + breath * 0.7f
        // 목은 몸이 기울어도 머리를 수평으로 지키고, 할 일에 따라 숙인다.
        val nod = (if (bird) 0f else sin(a * 2 + 0.7f) * 0.045f * moving) + droop; val level = -neckUp * (1 - smooth(0.05f, 0.4f, bend)) * 0.92f
        bendNeck(bend, headYaw + curl * (if (bird) 2.3f else 1.35f), 0f); val stretch = running * (if (bird) 0f else 0.30f) + flying * 0.5f
        addPitch(neck1, level * 0.5f + nod + stretch + headPitch * 0.25f + flex * -0.5f); addPitch(neck2, level * 0.3f + headPitch * 0.25f); addPitch(head, level * 0.2f - stretch * 0.9f + headPitch * 0.5f - droop * 0.35f - (if (bird) birdBow * 0.0f else 0f) + curl * (if (bird) 0.5f else 0f))
        val out = mix(1f, reachLong, smooth(0.35f, 0.95f, bend / max(0.1f, reachAngle)) * (if (act == Act.SLEEP) 0f else 1f)); p.reach[neck1] = out; p.reach[neck2] = out
        if (species.mesh == "heron" && flying > 0.01f) { addPitch(neck1, -1.0f * flying); addPitch(neck2, 1.55f * flying); addPitch(head, -0.6f * flying) } // 왜가리는 목을 접고 난다.
        if (jaw >= 0) { val chew = if (act == Act.GRAZE) max(0f, sin(life * 9f)) * 0.13f else if (act == Act.DRINK) max(0f, sin(life * 12f)) * 0.10f else 0f; p.turn(jaw, chew) }
        // 귀와 눈과 꼬리
        earNext -= dt; if (earNext < 0) { ear = 1f; earSide = if (rng.nextBoolean()) 1 else -1; earNext = 1.2f + rng.nextFloat() * 4.5f }; ear = max(0f, ear - dt * 3.6f); val tw = sin(ear * PI.toFloat() * 2) * 0.35f * ear; val back = running * 0.55f + (1 - lively) * 0.45f + shut * 0.3f + (if (species.mesh == "rabbit") tuck * 1.2f else 0f) // 쉬는 멧토끼는 귀를 등에 붙인다.
        if (earL >= 0) { p.turn(earL, -back, if (earSide > 0) tw else 0f, back * -0.25f); p.turn(earR, -back, if (earSide < 0) tw else 0f, back * 0.25f) }
        blink -= dt; if (blink < 0) blink = 1.6f + rng.nextFloat() * 4f; val lid = max(shut, smooth(0.16f, 0.08f, blink)); cast.lid = max(lid, (1 - lively) * 0.35f)
        tailYaw = ease(tailYaw, -turning * 0.35f, 4f, dt)
        for ((i, t) in tails.withIndex()) { val w = sin(life * mix(1.3f, 5f, running) - i * 0.75f) * (0.05f + 0.07f * moving) * lively * (1 + i * 0.35f); val up = if (bird) 0f else (-running * 0.22f + hind * 0.34f * (if (i == 0) 1f else 0.25f)) + lean * (if (i == 0) 0.85f else 0f); p.turn(t, up + (if (swim > 0.1f) sin(life * 7 - i) * 0.12f * swim else 0f) - flex * 0.6f, tailYaw + w - curl * 0.62f) }
        wingsPose(time)
        // 몸통까지 세우고 다리를 땅에 맞춘다.
        p.solve(scale = scale)
        if (act == Act.FLY || flying > 0.5f) { for (s in legs) { s.set = false }; trail(flying) } else if (swim > 0.5f) { for ((i, s) in legs.withIndex()) { s.set = false; paddle(s, i) } } else { for (s in legs) walk(s, dt, duty, moving, stride) }
        p.solve(scale = scale); p.bake(scale); cast.wet = if (species.floats) 0f else max(swim, cast.wet - dt * 0.05f)
    }

    private val t = FloatArray(4); private val t2 = FloatArray(4)
    private fun addPitch(bone: Int, a: Float) { Quat.euler(t, 0, a, 0f, 0f); Pose.mul(t2, 0, pose.local, bone * 4, t, 0); for (i in 0..3) pose.local[bone * 4 + i] = t2[i] }

    private fun wingsPose(time: Float) {
        if (wings[0][0] < 0) return
        val beat = life * (if (species.scale * beast.head[head].y > 0.7f) 11f else 19f); val glide = if (act == Act.FLY && flight > 0.45f && flight < 0.72f) 0.25f else 1f; val amp = (if (act == Act.GREET) 0.55f else 0.95f) * glide
        for ((i, w) in wings.withIndex()) { val s = if (i == 0) 1f else -1f; pose.grow[w[0]] = max(0.001f, smooth(0.02f, 0.55f, wing)); val k = sin(beat); pose.turn(w[0], 0f, s * (1 - wing) * 1.2f, s * (k * amp + 0.15f)); pose.turn(w[1], 0f, s * -(1 - wing) * 1.6f, s * sin(beat - 0.7f) * amp * 0.45f); pose.turn(w[2], 0f, 0f, s * sin(beat - 1.3f) * amp * 0.5f) }
    }

    /** 나는 동안 다리는 뒤로 뻗는다. */
    private fun trail(k: Float) {
        for (s in legs) { val h = s.leg; val j = pose.at[h.bone(0)]; val len = legLength; v.set(j.x - sin(yaw) * len * 0.95f * k, j.y - len * mix(0.9f, 0.06f, k), j.z - cos(yaw) * len * 0.95f * k); h.place(pose, v, 0f, 0.9f * k, scale, yaw, root) }
    }
    private fun paddle(s: Step, i: Int) {
        val j = pose.at[s.leg.bone(0)]; val a = life * 7 + i * 1.7f; v.set(j.x + sin(yaw) * sin(a) * legLength * 0.3f, j.y - legLength * 0.62f, j.z + cos(yaw) * sin(a) * legLength * 0.3f); s.leg.place(pose, v, 0.2f, 0.4f, scale, yaw, if (s.leg.front) chest else root)
    }

    private fun walk(s: Step, dt: Float, duty: Float, moving: Float, stride: Float) {
        val leg = s.leg; val j = pose.at[leg.bone(0)]; val cy = cos(yaw); val sy = sin(yaw); val body = if (leg.front) chest else root
        if (leg.front && fore < -0.3f) { // 앞발을 들고 선 자세: 가슴 앞에 모은다.
            val k = smooth(-0.3f, -0.9f, fore); v.set(j.x + sy * legLength * 0.26f - leg.hip.x * scale * 0.35f * cy, j.y - legLength * mix(0.9f, 0.46f, k), j.z + cy * legLength * 0.26f + leg.hip.x * scale * 0.35f * sy); leg.place(pose, v, 0f, 0.9f * k, scale, yaw, body); s.set = false; return
        }
        // 제자리: 어깨나 엉덩이 아래. 엎드리면 앞발은 앞으로, 뒷발은 몸 밑으로 모은다.
        val ox = (leg.home.x - leg.hip.x) * scale * (if (leg.front) 1f else 1f + hind * 0.35f); val oz = (leg.home.z - leg.hip.z) * scale + (if (leg.front) legLength * (0.48f * tuck + 0.10f * max(0f, fore - tuck)) else legLength * (0.30f * hind + 0.16f * tuck) * (if (bird) 0.4f else 1f)) + bend * (if (leg.front && !bird) 0.03f else 0f)
        home.set(j.x + ox * cy + oz * sy, 0f, j.z - ox * sy + oz * cy)
        if (!s.set) { s.foot.set(home); s.foot.y = land.height(home.x, home.z) + perchLift; s.set = true; s.t = -1f }
        val cycle = if (speed > 0.02f) stride / speed else 1f; val ph = (phase + s.offset) % 1f
        if (moving > 0.15f) {
            if (ph >= duty && s.was < duty && s.t < 0) { s.from.set(s.foot); s.t = 0f }
            if (s.t >= 0) s.t = if (ph >= duty) (ph - duty) / (1 - duty) else 1f
        } else if (s.t < 0) { // 서 있을 때는 발이 제자리에서 멀어졌을 때만 고쳐 딛는다.
            val d = (s.foot.x - home.x) * (s.foot.x - home.x) + (s.foot.z - home.z) * (s.foot.z - home.z); val lim = legLength * 0.16f
            if (d > lim * lim && legs.none { it !== s && it.t >= 0 }) { s.from.set(s.foot); s.t = 0f }
        } else s.t += dt * 3.6f
        s.was = ph
        var up = 0f; var flick = 0f
        if (s.t >= 0) {
            val k = clamp(s.t); val e = k * k * (3 - 2 * k); val ahead = speed * cycle * duty * 0.5f * moving; s.to.set(home.x + sy * ahead, 0f, home.z + cy * ahead); s.to.y = land.height(s.to.x, s.to.z) + perchLift
            s.foot.set(mix(s.from.x, s.to.x, e), mix(s.from.y, s.to.y, e), mix(s.from.z, s.to.z, e)); up = sin(k * PI.toFloat()) * legLength * (if (species.gait == Gait.BOUND) 0.20f else 0.15f); flick = sin(k * PI.toFloat()) * (if (bird) 0.7f else 0.75f) * (1 - k * 0.5f)
            if (s.t >= 1f) { s.foot.set(s.to); s.t = -1f; up = 0f; flick = 0f }
        } else { val dx = s.foot.x - home.x; val dz = s.foot.z - home.z; if (dx * dx + dz * dz > legLength * legLength * 1.7f) s.set = false }
        v.set(s.foot).add(0f, up + hop * 0.75f + leg.home.y * scale, 0f); leg.place(pose, v, flat, flick, scale, yaw, body)
    }

    /** 코끝. 물을 마실 때 동그라미가 번지는 자리. */
    fun nose(out: Vec): Vec { Pose.rotate(pose.world, head * 4, (noseRest.x - beast.head[head].x) * scale, (noseRest.y - beast.head[head].y) * scale, (noseRest.z - beast.head[head].z) * scale, out); return out.add(pose.at[head]) }
    fun headAt(): Vec = pose.at[head]

    /** 화면에서 몸짓이 보이도록 모든 동물을 같은 배수로 키운다. */
    private companion object { const val SIZE = 1.28f }
}
