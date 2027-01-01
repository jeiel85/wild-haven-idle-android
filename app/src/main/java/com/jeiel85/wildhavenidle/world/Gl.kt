package com.jeiel85.wildhavenidle.world

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * OpenGL ES 3.0 가운데 이 게임이 쓰는 만큼. 안드로이드는 `GLES30`, PC 미리 보기(tools/desk)는 LWJGL이 맡는다.
 * 그리는 코드가 한 벌이라 PC에서 본 화면과 기기의 화면이 같다.
 */
interface Gl {
    fun program(vertex: String, fragment: String, name: String): Int
    fun use(program: Int)
    fun uniform(program: Int, name: String): Int
    fun set1i(at: Int, v: Int)
    fun set1f(at: Int, v: Float)
    fun set2f(at: Int, x: Float, y: Float)
    fun set3f(at: Int, x: Float, y: Float, z: Float)
    fun set4f(at: Int, x: Float, y: Float, z: Float, w: Float)
    fun set1fv(at: Int, v: FloatArray, count: Int)
    fun set4fv(at: Int, v: FloatArray, count: Int)
    fun setMat4(at: Int, v: FloatArray, count: Int = 1)

    fun buffer(target: Int, data: ByteBuffer, usage: Int = STATIC): Int
    /** 쓰던 버퍼의 내용을 새로 채운다. */
    fun refill(target: Int, buffer: Int, data: ByteBuffer)
    fun bindBuffer(target: Int, buffer: Int)
    fun vertexArray(): Int
    fun bindVertexArray(id: Int)
    fun attribute(index: Int, size: Int, type: Int, normalized: Boolean, stride: Int, offset: Int, divisor: Int = 0)
    fun attributeInt(index: Int, size: Int, type: Int, stride: Int, offset: Int)
    fun drawElements(count: Int, offsetBytes: Int = 0, type: Int = UNSIGNED_SHORT)
    fun drawElementsInstanced(count: Int, offsetBytes: Int, instances: Int, type: Int = UNSIGNED_SHORT)
    fun drawArrays(mode: Int, first: Int, count: Int)
    fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int)

    fun texture(width: Int, height: Int, internal: Int, format: Int, type: Int, data: ByteBuffer?, filter: Int, wrap: Int, mips: Boolean = false, compare: Boolean = false): Int
    fun bindTexture(unit: Int, texture: Int)
    /** [color]가 0이면 깊이만 그린다. [samples]가 1보다 크면 나중에 [resolve]로 옮겨야 읽을 수 있다. */
    fun frame(width: Int, height: Int, color: Int, depthTexture: Int, depthBuffer: Boolean, samples: Int = 1, colorFormat: Int = RGBA8): Int
    fun bindFrame(frame: Int, width: Int, height: Int)
    fun resolve(from: Int, to: Int, width: Int, height: Int)
    fun deleteFrame(frame: Int)
    fun deleteTexture(texture: Int)
    fun discardDepth()

    fun enable(what: Int)
    fun disable(what: Int)
    fun depthMask(on: Boolean)
    fun depthFunc(f: Int)
    fun colorMask(on: Boolean)
    fun blend(src: Int, dst: Int)
    fun cull(face: Int)
    fun polygonOffset(factor: Float, units: Float)
    fun clear(r: Float, g: Float, b: Float, a: Float, color: Boolean = true, depth: Boolean = true)
    fun hasExtension(name: String): Boolean
    fun error(): Int
    fun finish()

    companion object {
        const val ARRAY = 0x8892; const val ELEMENTS = 0x8893; const val STATIC = 0x88E4; const val DYNAMIC = 0x88E8
        const val BYTE = 0x1400; const val UNSIGNED_BYTE = 0x1401; const val SHORT = 0x1402; const val UNSIGNED_SHORT = 0x1403
        const val UNSIGNED_INT = 0x1405; const val FLOAT = 0x1406; const val HALF_FLOAT = 0x140B
        const val TRIANGLES = 4; const val TRIANGLE_STRIP = 5; const val POINTS = 0
        const val RGBA = 0x1908; const val RGB = 0x1907; const val RGBA8 = 0x8058; const val RGB8 = 0x8051; const val RED = 0x1903; const val R8 = 0x8229
        const val RGBA16F = 0x881A; const val R11G11B10F = 0x8C3A
        const val DEPTH = 0x1902; const val DEPTH24 = 0x81A6; const val DEPTH16 = 0x81A5
        const val LINEAR = 0x2601; const val NEAREST = 0x2600; const val CLAMP = 0x812F; const val REPEAT = 0x2901
        const val DEPTH_TEST = 0x0B71; const val CULL_FACE = 0x0B44; const val BLEND = 0x0BE2; const val POLYGON_OFFSET = 0x8037; const val ALPHA_TO_COVERAGE = 0x809E
        const val BACK = 0x0405; const val FRONT = 0x0404; const val LEQUAL = 0x0203; const val LESS = 0x0201; const val EQUAL = 0x0202
        const val ONE = 1; const val ZERO = 0; const val SRC_ALPHA = 0x0302; const val ONE_MINUS_SRC_ALPHA = 0x0303

        fun bytes(size: Int): ByteBuffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())
    }
}

/** 이름으로 부르는 셰이더 프로그램. uniform 자리는 처음 쓸 때 한 번만 찾는다. */
class Program(val gl: Gl, vertex: String, fragment: String, name: String) {
    val id = gl.program(vertex, fragment, name)
    private val at = HashMap<String, Int>()
    fun at(name: String): Int = at.getOrPut(name) { gl.uniform(id, name) }
    fun use(): Program { gl.use(id); return this }
    fun f(name: String, v: Float) = gl.set1f(at(name), v)
    fun i(name: String, v: Int) = gl.set1i(at(name), v)
    fun v2(name: String, x: Float, y: Float) = gl.set2f(at(name), x, y)
    fun v3(name: String, v: Vec) = gl.set3f(at(name), v.x, v.y, v.z)
    fun v4(name: String, x: Float, y: Float, z: Float, w: Float) = gl.set4f(at(name), x, y, z, w)
    fun fv(name: String, v: FloatArray, count: Int = v.size) = gl.set1fv(at(name), v, count)
    fun v4v(name: String, v: FloatArray, count: Int = v.size / 4) = gl.set4fv(at(name), v, count)
    fun m4(name: String, v: FloatArray, count: Int = 1) = gl.setMat4(at(name), v, count)
}
