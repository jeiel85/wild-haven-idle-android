package com.jeiel85.wildhavenidle.world

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.sqrt

/** 골짜기의 땅. 그리는 쪽과 걷는 동물이 같은 높이를 읽는다. */
class Land(data: ByteBuffer) {
    val nx: Int; val nz: Int; val x0: Float; val z0: Float; val dx: Float; val dz: Float
    val heights: FloatArray; val normals: ByteArray; val levels: FloatArray; val flow: ByteArray
    val maskWidth: Int; val maskHeight: Int; val mask: ByteBuffer

    init {
        data.order(ByteOrder.LITTLE_ENDIAN); data.position(0); require(data.int == 0x314C4857) { "땅 파일이 아닙니다" }
        nx = data.int; nz = data.int; x0 = data.float; z0 = data.float; dx = data.float; dz = data.float; val lo = data.float; val hi = data.float; maskWidth = data.int; maskHeight = data.int
        val n = nx * nz; heights = FloatArray(n) { lo + (data.short.toInt() and 0xffff) / 65535f * (hi - lo) }
        normals = ByteArray(n * 4); data.get(normals); levels = FloatArray(n) { val v = data.short.toInt() and 0xffff; if (v == 65535) NONE else v / 60000f * 12 - 1 }
        flow = ByteArray(n * 2); data.get(flow); mask = Gl.bytes(maskWidth * maskHeight * 4); mask.put(data); mask.flip()
    }

    val x1 get() = x0 + dx * (nx - 1); val z1 get() = z0 + dz * (nz - 1)

    private inline fun sample(x: Float, z: Float, at: (Int) -> Float): Float {
        val u = clamp((x - x0) / dx, 0f, nx - 1.001f); val v = clamp((z - z0) / dz, 0f, nz - 1.001f); val i = u.toInt(); val j = v.toInt(); val f = u - i; val g = v - j; val k = j * nx + i
        return mix(mix(at(k), at(k + 1), f), mix(at(k + nx), at(k + nx + 1), f), g)
    }
    fun height(x: Float, z: Float): Float = sample(x, z) { heights[it] }
    /** 물이 다 찼을 때의 수면. 물길이 없는 곳은 [NONE]. */
    fun level(x: Float, z: Float): Float {
        val i = ((x - x0) / dx + 0.5f).toInt().coerceIn(0, nx - 1); val j = ((z - z0) / dz + 0.5f).toInt().coerceIn(0, nz - 1); return levels[j * nx + i]
    }
    /** 기울기. 1이면 45도. */
    fun slope(x: Float, z: Float): Float { val a = height(x + 0.3f, z) - height(x - 0.3f, z); val b = height(x, z + 0.3f) - height(x, z - 0.3f); return sqrt(a * a + b * b) / 0.6f }
    fun rock(x: Float, z: Float): Float = maskAt(x, z, 0)
    fun trail(x: Float, z: Float): Float = maskAt(x, z, 2)
    private fun maskAt(x: Float, z: Float, c: Int): Float {
        val i = ((x - x0) / (x1 - x0) * (maskWidth - 1)).toInt().coerceIn(0, maskWidth - 1); val j = ((z - z0) / (z1 - z0) * (maskHeight - 1)).toInt().coerceIn(0, maskHeight - 1)
        return (mask.get((j * maskWidth + i) * 4 + c).toInt() and 255) / 255f
    }

    companion object {
        const val NONE = -20f
        /** 되살아나기 전에는 물이 이만큼 낮다. */
        const val DROUGHT = 0.42f
        fun bloom(level: Int, slow: Float = 28f): Float = 1f - exp(-level / slow)
    }
}

/** 서식지의 경계와 되살아난 정도를 자리로 읽는다. */
object Region {
    const val FOREST = 0; const val WETLAND = 1; const val MOUNTAIN = 2
    fun wet(x: Float) = smooth(13f, 18f, x)
    fun high(x: Float) = smooth(-12f, -17f, x)
    fun at(x: Float) = if (x < -14.5f) MOUNTAIN else if (x > 15.5f) WETLAND else FOREST
    fun life(grow: FloatArray, x: Float): Float { val w = wet(x); val m = high(x); return grow[9] * (1 - w - m) + grow[10] * w + grow[11] * m }
    /** 물이 준 깊이. 셰이더의 drought와 같은 셈이다. */
    fun drought(grow: FloatArray, x: Float): Float = Land.DROUGHT * (1 - smooth(0f, 0.55f, life(grow, x))) * (1 - 0.25f * high(x))
}
