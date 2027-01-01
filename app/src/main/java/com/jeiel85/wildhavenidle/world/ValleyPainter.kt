package com.jeiel85.wildhavenidle.world

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 골짜기의 땅과 물과 식물을 그린다. */
class ValleyPainter(private val gl: Gl, source: Source, private val stage: Stage) {
    val land = Land(source.open("land.bin"))
    private val maskT = gl.texture(land.maskWidth, land.maskHeight, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, land.mask, Gl.LINEAR, Gl.CLAMP, mips = true)
    private val leafT = gl.texture(128, 128, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, source.open("leaf.bin"), Gl.LINEAR, Gl.CLAMP, mips = true)
    private val landP = stage.make("land", "land", lit = true, ground = true); private val landMirror = stage.make("land", "land", lit = true, ground = true, mirror = true)
    private val grassP = stage.make("flora", "flora", lit = true, ground = true, define = "#define GRASS\n")
    private val floraP = stage.make("flora", "flora", lit = true, ground = true); private val floraMirror = stage.make("flora", "flora", lit = true, ground = true, mirror = true); private val floraDepth = stage.depth("flora", ground = true, leaf = true)
    private val landDepth = stage.depth("land", ground = true)
    private val waterP = stage.make("water", "water", lit = true, ground = true)

    private class Chunk(val start: Int, val count: Int, val center: Vec, val radius: Float)
    private val chunks = ArrayList<Chunk>()
    private val landVao: Int; private val waterVao: Int; private val waterCount: Int; private val fallVao: Int; private val fallCount: Int

    private class Kind(val name: String, val vao: Int, val spots: Int, val indexCount: Int, /** 줄기처럼 늘 그리는 앞부분. */ val solid: Int, val reach: Float, val tall: Float, val starts: IntArray, val counts: IntArray, val thresholds: ByteArray, val channels: ByteArray, val mask: IntArray)
    /** 걸음을 막는 것들: x, z, 반지름, 자라는 채널, 문턱. */
    val trunks = ArrayList<FloatArray>()
    private val kinds = ArrayList<Kind>(); private val cx: Int; private val cb: Int; private val bands: FloatArray

    init {
        val n = land.nx * land.nz; val v = Gl.bytes(n * 16)
        for (j in 0 until land.nz) for (i in 0 until land.nx) { val k = j * land.nx + i; v.putFloat(land.x0 + i * land.dx).putFloat(land.heights[k]).putFloat(land.z0 + j * land.dz); v.put(land.normals, k * 4, 4) }
        v.flip(); val step = 32; val idx = Gl.bytes((land.nx - 1) * (land.nz - 1) * 12); var at = 0
        for (cz in 0 until (land.nz - 1) / step) for (c in 0 until (land.nx - 1) / step) {
            val s = at
            for (j in cz * step until (cz + 1) * step) for (i in c * step until (c + 1) * step) {
                val a = j * land.nx + i; val b = a + 1; val d = a + land.nx; val e = d + 1
                // 두 대각선 가운데 덜 꺾이는 쪽으로 나눈다.
                if (kotlin.math.abs(land.heights[a] - land.heights[e]) < kotlin.math.abs(land.heights[b] - land.heights[d])) { for (q in intArrayOf(a, d, e, a, e, b)) idx.putShort(q.toShort()) } else { for (q in intArrayOf(a, d, b, b, d, e)) idx.putShort(q.toShort()) }
                at += 6
            }
            val x = land.x0 + (c + 0.5f) * step * land.dx; val z = land.z0 + (cz + 0.5f) * step * land.dz; chunks += Chunk(s, at - s, Vec(x, land.height(x, z), z), step * land.dx * 0.8f)
        }
        idx.flip(); landVao = gl.vertexArray(); gl.bindVertexArray(landVao); gl.buffer(Gl.ARRAY, v); gl.buffer(Gl.ELEMENTS, idx); gl.attribute(0, 3, Gl.FLOAT, false, 16, 0); gl.attribute(1, 4, Gl.BYTE, true, 16, 12)

        // 물: 수면이 정해진 칸만 모은다.
        val used = HashMap<Int, Int>(); val wv = ArrayList<Float>(); val wi = ArrayList<Int>()
        fun point(k: Int): Int = used.getOrPut(k) {
            val i = k % land.nx; val j = k / land.nx; wv += listOf(land.x0 + i * land.dx, land.levels[k], land.z0 + j * land.dz, land.flow[k * 2] / 127f, land.flow[k * 2 + 1] / 127f, land.levels[k] - land.heights[k], 0f); used.size
        }
        for (j in 0 until land.nz - 1) for (i in 0 until land.nx - 1) {
            val a = j * land.nx + i; val q = intArrayOf(a, a + 1, a + land.nx, a + land.nx + 1); if (q.any { land.levels[it] == Land.NONE } || q.all { land.levels[it] < land.heights[it] - 0.12f }) continue
            if (q.maxOf { land.levels[it] } - q.minOf { land.levels[it] } > 1f) continue // 폭포가 대신한다.
            val p = q.map(::point); wi += listOf(p[0], p[2], p[1], p[1], p[2], p[3])
        }
        waterCount = wi.size; waterVao = sheet(wv, wi)
        // 폭포: 턱을 넘어 둥글게 떨어지는 천 한 장.
        val fv = ArrayList<Float>(); val fi = ArrayList<Int>(); val cols = 12; val rows = 18; val fx = -31.95f; val topY = 9.28f; val lowY = 4.60f
        for (r in 0..rows) for (c in 0..cols) {
            val t = r / rows.toFloat(); val u = c / cols.toFloat() * 2 - 1; val w = mix(1.02f, 1.5f, t); val out = 1.15f * kotlin.math.sqrt(t) + 0.16f * (1 - u * u) + 0.10f * kotlin.math.sin(u * 7f); val y = if (r == 0) topY else topY - (topY - lowY) * t * t * 0.55f - (topY - lowY) * t * 0.45f
            fv += listOf(fx + u * w, y, -18.45f + out, 0f, 1f, 0.5f, t * 0.98f + 0.02f)
            if (r < rows && c < cols) { val a = r * (cols + 1) + c; fi += listOf(a, a + cols + 1, a + 1, a + 1, a + cols + 1, a + cols + 2) }
        }
        fallCount = fi.size; fallVao = sheet(fv, fi)

        val d = source.open("flora.bin").order(ByteOrder.LITTLE_ENDIAN); require(d.int == 0x31464857) { "식물 파일이 아닙니다" }
        val count = d.int; cx = d.int; cb = d.int; bands = FloatArray(cb + 1) { d.float }
        repeat(count) {
            val b = ByteArray(8); d.get(b); val name = String(b, Charsets.US_ASCII).trimEnd('\u0000'); val nv = d.int; val ni = d.int; val solid = d.int; val spots = d.int; val reach = d.float; val tall = d.float
            val vb = cut(d, nv * 20); val ib = cut(d, ni * 2); d.position(d.position() + (ni * 2) % 4)
            val counts = IntArray(cx * cb) { d.int }; val starts = IntArray(cx * cb); for (i in 1 until starts.size) starts[i] = starts[i - 1] + counts[i - 1]
            val sb = cut(d, spots * 12); val th = ByteArray(spots) { sb.get(it * 12 + 8) }; val ch = ByteArray(spots) { sb.get(it * 12 + 10) }
            BLOCKS[name]?.let { r -> for (i in 0 until spots) { val k = (sb.get(i * 12 + 7).toInt() and 255) / 100f; trunks += floatArrayOf(sb.getShort(i * 12) / 400f, sb.getShort(i * 12 + 4) / 400f, r * k, (ch[i].toInt() and 255).toFloat(), (th[i].toInt() and 255) / 255f) } }
            val mask = IntArray(cx * cb) { c -> var m = 0; for (i in starts[c] until starts[c] + counts[c]) { val q = ch[i].toInt() and 255; m = m or (if (q >= 128) 1 shl 12 else 1 shl q) }; m }
            val vao = gl.vertexArray(); gl.bindVertexArray(vao); gl.buffer(Gl.ARRAY, vb); gl.attribute(0, 3, Gl.FLOAT, false, 20, 0); gl.attribute(1, 4, Gl.BYTE, true, 20, 12); gl.attribute(2, 4, Gl.UNSIGNED_BYTE, true, 20, 16); gl.buffer(Gl.ELEMENTS, ib)
            val spot = if (spots > 0) gl.buffer(Gl.ARRAY, sb) else 0; gl.bindVertexArray(0)
            kinds += Kind(name, vao, spot, ni, solid, reach, tall, starts, counts, th, ch, mask)
        }
    }

    private fun cut(d: ByteBuffer, size: Int): ByteBuffer { val o = Gl.bytes(size); val end = d.limit(); d.limit(d.position() + size); o.put(d); d.limit(end); o.flip(); return o }
    private fun sheet(v: List<Float>, i: List<Int>): Int {
        val vb = Gl.bytes(v.size * 4); v.forEach(vb::putFloat); vb.flip(); val ib = Gl.bytes(i.size * 2); i.forEach { ib.putShort(it.toShort()) }; ib.flip()
        val vao = gl.vertexArray(); gl.bindVertexArray(vao); gl.buffer(Gl.ARRAY, vb); gl.buffer(Gl.ELEMENTS, ib); gl.attribute(0, 3, Gl.FLOAT, false, 28, 0); gl.attribute(1, 4, Gl.FLOAT, false, 28, 12); gl.bindVertexArray(0); return vao
    }

    private fun ready(p: Program, s: Scene, view: FloatArray): Program {
        stage.share(p, s, view); gl.bindTexture(4, maskT); p.i("tMask", 4); gl.bindTexture(6, leafT); p.i("tLeaf", 6); p.fv("uGrow", s.grow, 12); p.v4v("uBody", s.bodies, Scene.BODIES); p.v4v("uClear", s.clear, 1); return p
    }

    private fun ground(s: Scene, p: Program, view: FloatArray) {
        ready(p, s, view); gl.bindVertexArray(landVao)
        for (c in chunks) if (stage.inView(view, c.center, c.radius)) gl.drawElements(c.count, c.start * 2)
    }

    /** [near]보다 가까운 것만, [which]가 고른 종류만 그린다. */
    private fun plants(s: Scene, p: Program, view: FloatArray, part: Float, leaves: Float, which: (Kind) -> Boolean) {
        ready(p, s, view); val w = (land.x1 - land.x0) / cx
        for (k in kinds) {
            if (k.spots == 0 || !which(k)) continue
            val small = k.name in SMALL; var bound = false
            for (c in 0 until cx * cb) {
                val n = k.counts[c]; if (n == 0) continue
                val x = land.x0 + (c / cb + 0.5f) * w; val z0 = bands[c % cb]; val z1 = bands[c % cb + 1]; val z = (z0 + z1) / 2; val lift = k.tall * 0.5f
                spot.set(x, land.height(x, z) + lift, z); val r = (z1 - z0) / 2 + w / 2 + k.reach + lift
                if (!stage.inView(view, spot, r)) continue
                // 눈에서 멀수록 잎과 풀을 덜 그린다.
                val away = spot.distance(s.eye.at) - r * 0.4f; val near = smooth(34f, 12f, away)
                var m = k.mask[c]; var g = 0f
                if (m and 0x1000 != 0) g = 1f else { var i = 0; while (m != 0) { if (m and 1 != 0) g = maxOf(g, s.grow[i]); m = m shr 1; i++ } }
                // 문턱 차례로 적혀 있어 앞에서부터 자란 만큼만 그린다.
                var lo = k.starts[c]; var hi = k.starts[c] + n; val limit = (g * 255).toInt() + 1
                if (g < 1f) while (lo < hi) { val mid = (lo + hi) ushr 1; if ((k.thresholds[mid].toInt() and 255) <= limit) lo = mid + 1 else hi = mid }
                var live = hi - k.starts[c]
                if (small) live = (live * part * mix(0.45f, 1f, near)).toInt()
                if (live <= 0) continue
                if (!bound) { gl.bindVertexArray(k.vao); gl.bindBuffer(Gl.ARRAY, k.spots); p.f("uTall", k.tall); bound = true }
                val o = k.starts[c] * 12
                gl.attribute(3, 3, Gl.SHORT, false, 12, o, 1); gl.attribute(4, 4, Gl.UNSIGNED_BYTE, true, 12, o + 6, 1); gl.attribute(5, 2, Gl.UNSIGNED_BYTE, false, 12, o + 10, 1)
                // 잎은 섞어서 적어 두었다. 멀거나 그림자·거울일 때는 앞쪽 몫만 그려도 모양이 남는다.
                val leaf = if (k.solid < k.indexCount) k.solid + ((k.indexCount - k.solid) * clamp(leaves * mix(0.35f, 1f, near))).toInt() / 3 * 3 else k.indexCount
                gl.drawElementsInstanced(leaf, 0, live); triangles += leaf / 3 * live; tally?.let { it[k.name] = (it[k.name] ?: 0) + leaf / 3 * live }
            }
        }
        gl.bindVertexArray(0)
    }
    private val spot = Vec()
    /** 이번 장면에 그린 식물의 삼각형 수. 기기별 단계를 정할 때 잰다. */
    var triangles = 0
    /** 종류마다의 삼각형 수. 잴 때만 채운다. */
    var tally: HashMap<String, Int>? = null

    fun shadow(s: Scene, view: FloatArray) {
        gl.disable(Gl.CULL_FACE); ground(s, landDepth, view)
        plants(s, floraDepth, view, 1f, 0.5f * stage.leaves) { it.tall > 0.34f && it.name !in NO_SHADOW }; gl.enable(Gl.CULL_FACE)
    }
    fun mirror(s: Scene, view: FloatArray) { gl.disable(Gl.CULL_FACE); ground(s, landMirror, view); plants(s, floraMirror, view, 0.5f, 0.3f * stage.leaves) { it.tall > 0.9f || it.name == "azalea" }; gl.enable(Gl.CULL_FACE) }
    fun solid(s: Scene, view: FloatArray) {
        ground(s, landP, view); gl.disable(Gl.CULL_FACE)
        plants(s, floraP, view, stage.lush, stage.leaves) { it.name !in GRASSES }; plants(s, grassP, view, stage.lush, 1f) { it.name in GRASSES }; gl.enable(Gl.CULL_FACE)
    }
    fun water(s: Scene, mirror: Int) {
        val p = ready(waterP, s, s.eye.both); gl.bindTexture(5, mirror); p.i("tMirror", 5); p.f("uLevel", s.mirrorLevel); p.f("uHasMirror", if (mirror != 0) 1f else 0f); p.v4v("uRing", s.rings, 8)
        gl.enable(Gl.BLEND); gl.blend(Gl.SRC_ALPHA, Gl.ONE_MINUS_SRC_ALPHA); gl.depthMask(false); gl.disable(Gl.CULL_FACE)
        gl.bindVertexArray(waterVao); gl.drawElements(waterCount); gl.bindVertexArray(fallVao); gl.drawElements(fallCount); gl.bindVertexArray(0)
        gl.depthMask(true); gl.disable(Gl.BLEND); gl.enable(Gl.CULL_FACE)
    }

    private companion object {
        val BLOCKS = mapOf("oak" to 0.45f, "oak2" to 0.4f, "birch" to 0.3f, "maple" to 0.3f, "pine" to 0.45f, "fir" to 0.5f, "willow" to 0.6f, "crag" to 1.15f, "rock" to 0.55f, "shrub" to 0.6f, "berry" to 0.6f, "azalea" to 0.5f, "log" to 0.7f, "cabin" to 2.2f, "lodge" to 1.5f, "stump" to 0.35f, "dead" to 0.3f, "shelter" to 1.9f, "lantern" to 0.15f)
        val SMALL = setOf("grass", "tall", "clover", "daisy", "butter", "bell", "pink", "iris", "mush", "reed", "cattail"); val GRASSES = setOf("grass", "tall", "clover"); val NO_SHADOW = setOf("tall", "daisy", "butter", "bell", "pink", "lily", "iris")
    }
}
