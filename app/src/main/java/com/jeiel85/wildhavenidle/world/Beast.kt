package com.jeiel85.wildhavenidle.world

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** 구워 둔 파일을 이름으로 연다. 앱은 assets, PC 미리 보기는 폴더에서 읽는다. */
fun interface Source { fun open(name: String): ByteBuffer }

/** 동물 한 종의 그물과 뼈. */
class Beast(val name: String, data: ByteBuffer) {
    val vertexCount: Int
    val indexCount: Int
    val fur: Float
    val bones: List<String>
    val parent: IntArray
    val head: Array<Vec>
    val vertices: ByteBuffer
    val indices: ByteBuffer
    /** 털이 있는 삼각형의 꼭짓점 수. 눈, 코, 수염처럼 털이 없는 조각은 그 뒤에 모여 있어 털을 겹쳐 그릴 때 뺀다. */
    val furry: Int

    init {
        data.order(ByteOrder.LITTLE_ENDIAN); data.position(0)
        require(data.int == 0x31424857) { "$name: 동물 파일이 아닙니다" }
        vertexCount = data.int; indexCount = data.int; val n = data.int; fur = data.float
        val names = ArrayList<String>(); parent = IntArray(n)
        head = Array(n) { i ->
            val b = ByteArray(8); data.get(b); names += String(b, Charsets.US_ASCII).trimEnd('\u0000'); parent[i] = data.int
            Vec(data.float, data.float, data.float)
        }
        bones = names
        vertices = slice(data, vertexCount * STRIDE); indices = slice(data, indexCount * 2)
        fun bare(i: Int) = vertices.get((indices.getShort(i * 2).toInt() and 0xFFFF) * STRIDE + 15) <= 2
        var k = indexCount; while (k > 0 && bare(k - 1) && bare(k - 2) && bare(k - 3)) k -= 3
        furry = k
    }

    private fun slice(data: ByteBuffer, size: Int): ByteBuffer {
        val out = Gl.bytes(size); val end = data.limit(); data.limit(data.position() + size); out.put(data); data.limit(end); out.flip(); return out
    }

    fun bone(name: String): Int = bones.indexOf(name)
    /** 눈알의 한가운데(오른쪽 눈은 x를 뒤집은 자리)와 반지름, 그리고 눈꺼풀이 될 눈가의 빛깔. */
    val eye = FloatArray(4); val lid = FloatArray(3)
    /** 왼쪽 눈이 보는 쪽. 눈알의 첫 꼭짓점이 눈동자 한가운데다. */
    val gaze = Vec(0f, 0f, 1f)

    init {
        val b = bone("eyeL"); if (b >= 0) {
            val h = head[b]; var r = 0f; val skin = FloatArray(4); var pole = -1
            for (pass in 0..1) for (i in 0 until vertexCount) {
                val o = i * STRIDE; val x = abs(vertices.getFloat(o)) - abs(h.x); val y = vertices.getFloat(o + 4) - h.y; val z = vertices.getFloat(o + 8) - h.z; val d = sqrt(x * x + y * y + z * z); val glossy = (vertices.get(o + 19).toInt() and 255) > 229
                if (pass == 0) { if (glossy && vertices.get(o + 20).toInt() == b) { if (pole < 0) { pole = i; gaze.set(x / d, y / d, z / d) }; r = max(r, d) } } else if (!glossy && d > r * 1.5f && d < r * 3.2f) { for (k in 0..2) skin[k] += (vertices.get(o + 16 + k).toInt() and 255) / 255f; skin[3] += 1f }
            }
            eye[0] = abs(h.x); eye[1] = h.y; eye[2] = h.z; eye[3] = r; for (k in 0..2) lid[k] = skin[k] / max(1f, skin[3])
        }
    }
    /** 어깨나 엉덩이에서 발바닥까지. 걸음 폭과 몸짓의 자가 된다. */
    val legLength: Float = bone("hl1").let { if (it >= 0) head[it].y else 0.1f }

    companion object { const val STRIDE = 28 }
}

/** 뼈마다의 회전과 자리. 모두 세계 좌표로 셈해 그리는 쪽에 3×4 행렬로 넘긴다. */
class Pose(val beast: Beast) {
    private val n = beast.bones.size
    /** 부모에 대한 회전(쉬는 자세가 0). */
    val local = FloatArray(n * 4)
    val world = FloatArray(n * 4)
    val at = Array(n) { Vec() }
    /** 이 뼈와 그 아래를 함께 키우는 배수. 새끼의 큰 머리와 접었다 펴는 날개에 쓴다. */
    val grow = FloatArray(n) { 1f }
    /** 이 뼈의 살만 부풀린다. 숨쉬기에 쓴다. */
    val puff = FloatArray(n) { 1f }
    /** 이 뼈에서 다음 뼈까지의 길이를 늘이는 배수. 풀을 뜯을 때 목을 길게 뻗는 데 쓴다. */
    val reach = FloatArray(n) { 1f }
    private val size = FloatArray(n) { 1f }
    val skin = FloatArray(n * 12)
    /** 그물을 키우거나 줄인 배수. 털 길이도 함께 바뀐다. */
    var skinScale = 1f; private set
    private val held = BooleanArray(n)
    private val t = FloatArray(4)
    private val v = Vec()
    val count get() = n

    fun reset() { for (i in 0 until n) { Quat.identity(local, i * 4); held[i] = false; puff[i] = 1f; reach[i] = 1f } }

    fun turn(bone: Int, pitch: Float, yaw: Float = 0f, roll: Float = 0f) { if (bone >= 0) Quat.euler(local, bone * 4, pitch, yaw, roll) }

    /** 발처럼 세계 좌표로 이미 정해진 뼈. */
    fun hold(bone: Int, q: FloatArray, from: Int, p: Vec) { for (i in 0..3) world[bone * 4 + i] = q[from + i]; at[bone].set(p); held[bone] = true }

    /** 뿌리의 자리와 방향에서 시작해 차례로 이어 붙인다. 부모가 언제나 앞에 있다. */
    fun solve(from: Int = 0, until: Int = n, scale: Float = 1f) {
        for (i in from until until) {
            val p = beast.parent[i]
            size[i] = grow[i] * (if (p < 0) 1f else size[p])
            if (p < 0 || held[i]) continue
            mul(t, 0, world, p * 4, local, i * 4); for (k in 0..3) world[i * 4 + k] = t[k]
            val h = beast.head[i]; val o = beast.head[p]
            rotate(world, p * 4, (h.x - o.x) * scale * size[p] * reach[p], (h.y - o.y) * scale * size[p] * reach[p], (h.z - o.z) * scale * size[p] * reach[p], v); at[i].set(at[p]).add(v)
        }
    }

    fun bake(scale: Float) {
        skinScale = scale
        for (i in 0 until n) {
            val q = i * 4; val x = world[q]; val y = world[q + 1]; val z = world[q + 2]; val w = world[q + 3]; val s = scale * size[i] * puff[i]
            val m = i * 12
            skin[m] = (1 - 2 * (y * y + z * z)) * s; skin[m + 1] = 2 * (x * y - z * w) * s; skin[m + 2] = 2 * (x * z + y * w) * s
            skin[m + 4] = 2 * (x * y + z * w) * s; skin[m + 5] = (1 - 2 * (x * x + z * z)) * s; skin[m + 6] = 2 * (y * z - x * w) * s
            skin[m + 8] = 2 * (x * z - y * w) * s; skin[m + 9] = 2 * (y * z + x * w) * s; skin[m + 10] = (1 - 2 * (x * x + y * y)) * s
            val h = beast.head[i]
            skin[m + 3] = at[i].x - (skin[m] * h.x + skin[m + 1] * h.y + skin[m + 2] * h.z)
            skin[m + 7] = at[i].y - (skin[m + 4] * h.x + skin[m + 5] * h.y + skin[m + 6] * h.z)
            skin[m + 11] = at[i].z - (skin[m + 8] * h.x + skin[m + 9] * h.y + skin[m + 10] * h.z)
        }
    }

    companion object {
        fun mul(o: FloatArray, oo: Int, a: FloatArray, ia: Int, b: FloatArray, ib: Int) {
            val ax = a[ia]; val ay = a[ia + 1]; val az = a[ia + 2]; val aw = a[ia + 3]; val bx = b[ib]; val by = b[ib + 1]; val bz = b[ib + 2]; val bw = b[ib + 3]
            o[oo] = aw * bx + ax * bw + ay * bz - az * by; o[oo + 1] = aw * by - ax * bz + ay * bw + az * bx
            o[oo + 2] = aw * bz + ax * by - ay * bx + az * bw; o[oo + 3] = aw * bw - ax * bx - ay * by - az * bz
        }

        fun rotate(q: FloatArray, i: Int, x: Float, y: Float, z: Float, out: Vec): Vec {
            val a = q[i]; val b = q[i + 1]; val c = q[i + 2]; val w = q[i + 3]
            val tx = 2 * (b * z - c * y); val ty = 2 * (c * x - a * z); val tz = 2 * (a * y - b * x)
            return out.set(x + w * tx + b * tz - c * ty, y + w * ty + c * tx - a * tz, z + w * tz + a * ty - b * tx)
        }

        /** [from]을 [to] 쪽으로 돌리는 가장 짧은 회전. 둘 다 길이가 1이라고 본다. */
        fun between(o: FloatArray, from: Vec, to: Vec) {
            val d = from.dot(to)
            if (d < -0.9999f) { Quat.axis(o, 0, 1f, 0f, 0f, (Math.PI).toFloat()); return }
            val s = sqrt((1 + d) * 2); o[0] = (from.y * to.z - from.z * to.y) / s; o[1] = (from.z * to.x - from.x * to.z) / s; o[2] = (from.x * to.y - from.y * to.x) / s; o[3] = s / 2
        }
    }
}

/** 네 다리 가운데 하나. 뼈 넷을 땅의 발자리에 맞춰 접는다. */
class Leg(private val beast: Beast, name: String, val front: Boolean) {
    private val b = IntArray(4) { beast.bone("$name${it + 1}") }
    fun bone(i: Int) = b[i]
    private val rest = Array(3) { Vec().set(beast.head[b[it + 1]]).add(beast.head[b[it]], -1f) }
    private val len = FloatArray(3) { rest[it].length() }
    /** 가만히 섰을 때 발이 놓이는 자리(몸 기준). */
    val home = beast.head[b[3]].copy()
    val hip = beast.head[b[0]].copy()
    private val q = FloatArray(4); private val r = FloatArray(4)
    private val u = Vec(); private val w = Vec(); private val hock = Vec(); private val knee = Vec(); private val side = Vec(); private val a = Vec(); private val f = Vec()

    /**
     * 발을 [foot]에 둔다. [flat]이 1이면 발목 아래를 땅에 눕힌다(앉거나 엎드릴 때). [flick]은 발끝을 뒤로 젖히는 각.
     * [body]는 몸통 뼈의 회전(세계)으로, 다리를 접는 방향을 정한다.
     */
    fun place(pose: Pose, foot: Vec, flat: Float, flick: Float, scale: Float, yaw: Float, body: Int) {
        val wq = pose.world; val hipAt = pose.at[b[0]]
        // 발목의 자리: 쉬는 자세의 정강이 방향에서 시작해, 눕힐수록 앞을 향하게 한다.
        Pose.rotate(wq, body, rest[2].x, rest[2].y, rest[2].z, u)
        val fx = sin(yaw); val fz = cos(yaw)
        val along = u.x * fx + u.z * fz
        var ang = atan2(u.y, along); val lying = if (front) -0.10f else -0.06f
        ang = mix(ang, lying, flat) - flick
        val sx = u.x - along * fx; val sz = u.z - along * fz; val lat = sqrt(max(0f, len[2] * len[2] - (sx * sx + sz * sz)))
        u.set(sx + cos(ang) * lat * fx, sin(ang) * lat, sz + cos(ang) * lat * fz)
        hock.set(foot).add(u, -scale)
        // 허벅지와 정강이는 두 마디로 푼다.
        val l1 = len[0] * scale; val l2 = len[1] * scale
        a.set(hock).add(hipAt, -1f); var d = a.length(); val reach = (l1 + l2) * 0.998f
        if (d > reach) { a.scale(reach / d); hock.set(hipAt).add(a); d = reach }
        val least = abs(l1 - l2) * 1.02f + 1e-4f; if (d < least) { a.unit().scale(least); hock.set(hipAt).add(a); d = least }
        a.scale(1f / d)
        // 무릎은 앞으로, 팔꿈치는 뒤로 나온다.
        val s = if (front) -1f else 1f
        side.set(fx * s, 0f, fz * s); val k = side.dot(a); side.add(a, -k).unit()
        val c = clamp((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), -1f, 1f); val sn = sqrt(1 - c * c)
        knee.set(hipAt).add(a, c * l1).add(side, sn * l1)
        aim(pose, 0, hipAt, knee, body); aim(pose, 1, knee, hock, body); aim(pose, 2, hock, f.set(hock).add(u, scale), body)
        // 발은 땅과 나란히.
        Quat.euler(q, 0, flick * 1.3f, yaw, 0f); pose.hold(b[3], q, 0, f)
    }

    private fun aim(pose: Pose, i: Int, from: Vec, to: Vec, body: Int) {
        Pose.rotate(pose.world, body, rest[i].x, rest[i].y, rest[i].z, w).unit()
        dir.set(to).add(from, -1f).unit(); Pose.between(q, w, dir); Pose.mul(r, 0, q, 0, pose.world, body); pose.hold(b[i], r, 0, from)
    }
    private val dir = Vec()
}
