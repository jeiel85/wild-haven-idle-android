package com.jeiel85.wildhavenidle.world

import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** 보는 눈. 어디에서 어디를 보고, 어디에 초점이 맞는지. */
class Eye {
    val at = Vec(0f, 5f, 18f); val look = Vec(0f, 1.2f, 0f)
    /** 세로 화각(라디안). */
    var fov = 0.52f
    /** 초점이 맞는 앞뒤 너비와, 그 밖에서 흐려지는 거리. */
    var depth = 5f; var falloff = 26f; var blur = 1f
    val view = FloatArray(16); val projection = FloatArray(16); val both = FloatArray(16); val inverse = FloatArray(16)
    val focus get() = at.distance(look)

    fun settle(aspect: Float) {
        Mat.lookAt(view, at, look, UP); Mat.perspective(projection, fov, aspect, 0.25f, 260f); Mat.multiply(both, projection, view); Mat.invert(inverse, both)
    }
    /** 세계의 점이 화면 어디에 오는지. x, y는 0~1(위가 0), 뒤에 있으면 false. */
    fun project(p: Vec, out: FloatArray): Boolean {
        Mat.transform(both, p.x, p.y, p.z, tmp); if (tmp[3] <= 0.01f) return false
        out[0] = tmp[0] / tmp[3] * 0.5f + 0.5f; out[1] = 0.5f - tmp[1] / tmp[3] * 0.5f; out[2] = tmp[3]; return true
    }
    /** 화면의 점에서 뻗는 광선의 방향. */
    fun ray(x: Float, y: Float, out: Vec): Vec {
        Mat.transform(inverse, x * 2 - 1, 1 - y * 2, 1f, tmp); return out.set(tmp[0] / tmp[3] - at.x, tmp[1] / tmp[3] - at.y, tmp[2] / tmp[3] - at.z).unit()
    }
    private val tmp = FloatArray(4)
    companion object { val UP = Vec(0f, 1f, 0f) }
}

/** 그릴 동물 한 마리. */
class Cast(val beast: Beast, val pose: Pose) {
    val at = Vec(); var radius = 0.5f; var wet = 0f; var glow = 0f; /** 눈을 감은 정도. */ var lid = 0f; val tint = Vec(1f, 1f, 1f); var visible = true
}

/** 한 장면에 필요한 모든 것. */
class Scene {
    val eye = Eye(); val light = Daylight(); var time = 0f
    /** 시설 아홉과 서식지 셋이 되살아난 정도(0~1). */
    val grow = FloatArray(12)
    val gusts = FloatArray(16)
    /** 아직 열지 않은 서식지를 덮은 안개: 숲, 습지, 산. */
    val mist = FloatArray(3)
    var rain = 0f
    /** 지켜보는 동물을 가리는 풀과 나무를 치운다: x, z, 반지름, 세기. */
    val clear = FloatArray(4)
    /** 풀을 눕히고 땅에 그늘을 지우는 몸: x, z, 반지름, 짙기. */
    val bodies = FloatArray(BODIES * 4)
    /** 물 위에 번지는 동그라미: x, z, 반지름, 세기. */
    val rings = FloatArray(32)
    /** 물에 비친 모습을 셈하는 수면의 높이. */
    var mirrorLevel = 0f
    val cast = ArrayList<Cast>()
    val motes = Motes()
    companion object { const val BODIES = 16 }
}

/** 화면을 그리는 곳. 해 그림자 → 물에 비친 모습 → 본 장면 → 초점과 빛 번짐의 차례로 그린다. */
class Stage(private val gl: Gl, private val source: Source) {
    private val common = text("common"); private val light = text("light"); private val groundText = text("ground")
    private val sky = make("screen", "sky", lit = false); private val beastP = make("beast", "beast", lit = true)
    private val beastDepth = Program(gl, HEAD + common + text("beast.vert", raw = true), HEAD + text("depth.frag", raw = true), "beast-depth")
    private val shrink = plain("shrink"); private val blur = plain("blur"); private val glow = plain("glow"); private val develop = plain("develop")
    private val noise = gl.texture(256, 256, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, source.open("noise.bin"), Gl.LINEAR, Gl.REPEAT, mips = true)
    private val empty = gl.vertexArray()
    private val meshes = HashMap<String, BeastMesh>()
    private val shadowMap = gl.texture(SHADOW, SHADOW, Gl.DEPTH24, Gl.DEPTH, Gl.UNSIGNED_INT, null, Gl.LINEAR, Gl.CLAMP, compare = true)
    private val shadowFrame = gl.frame(SHADOW, SHADOW, 0, shadowMap, false)
    val valley = if (exists("land.bin")) ValleyPainter(gl, source, this) else null
    private val motes = MotePainter(gl, this)

    private var width = 0; private var height = 0; private var main = 0; private var flat = 0; private var color = 0
    private var half = 0; private var halfT = 0; private var half2 = 0; private var half2T = 0; private var glowF = 0; private var glowT = 0; private var sw = 0; private var sh = 0
    private var made = 0
    private val shadow = FloatArray(16); private val shadowView = FloatArray(16); private val shadowProjection = FloatArray(16)
    /** 느린 기기에서 줄이는 것: 여러 번 찍는 가장자리, 털의 겹, 풀의 수. */
    var samples = 4; var shells = 14; var lush = 1f; var leaves = 1f; var reflections = true
    private val mirrorT = gl.texture(MIRROR_W, MIRROR_H, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); private val mirrorF = gl.frame(MIRROR_W, MIRROR_H, mirrorT, 0, true)
    private val flip = FloatArray(16); private val mirrorView = FloatArray(16); private val mirrorInverse = FloatArray(16)

    private class BeastMesh(val vao: Int)

    private fun exists(name: String) = runCatching { source.open(name) }.isSuccess
    private fun read(name: String): String { val b = source.open("glsl/$name"); val a = ByteArray(b.remaining()); b.get(a); return String(a, Charsets.UTF_8) }
    private fun text(name: String, raw: Boolean = false) = read(if (raw) name else "$name.glsl") + "\n"
    private fun plain(name: String) = Program(gl, HEAD + "precision highp float;\n" + text("screen.vert", true), HEAD + text("$name.frag", true), name)

    /** [ground]는 땅의 빛깔 셈을, [mirror]는 물에 비칠 때 수면 아래를 버리는 줄을 넣는다. */
    fun make(vertex: String, fragment: String, lit: Boolean, ground: Boolean = false, mirror: Boolean = false, define: String = ""): Program {
        val g = if (ground) groundText else ""; val clip = if (mirror) "uniform highp float uClip;\n#define CLIP if(vWorld.y<uClip) discard;\n" else "#define CLIP\n"
        return Program(gl, HEAD + define + common + g + text("$vertex.vert", true), HEAD + define + clip + common + (if (lit) light else "") + g + text("$fragment.frag", true), "$vertex+$fragment$define")
    }
    fun depth(vertex: String, ground: Boolean = false, leaf: Boolean = false) = Program(gl, HEAD + common + (if (ground) groundText else "") + text("$vertex.vert", true), HEAD + text(if (leaf) "leafdepth.frag" else "depth.frag", true), "$vertex-depth")

    private fun mesh(b: Beast) = meshes.getOrPut(b.name) {
        val vao = gl.vertexArray(); gl.bindVertexArray(vao); gl.buffer(Gl.ARRAY, b.vertices); gl.buffer(Gl.ELEMENTS, b.indices); val s = Beast.STRIDE
        gl.attribute(0, 3, Gl.FLOAT, false, s, 0); gl.attribute(1, 4, Gl.BYTE, true, s, 12); gl.attribute(2, 4, Gl.UNSIGNED_BYTE, true, s, 16)
        gl.attributeInt(3, 4, Gl.UNSIGNED_BYTE, s, 20); gl.attribute(4, 4, Gl.UNSIGNED_BYTE, true, s, 24); gl.bindVertexArray(0); BeastMesh(vao)
    }

    fun resize(w: Int, h: Int) {
        if (w == width && h == height && samples == made) return
        if (main != 0) { setOf(main, flat, half, half2, glowF).forEach(gl::deleteFrame); listOf(color, halfT, half2T, glowT).forEach(gl::deleteTexture) }
        width = w; height = h; made = samples
        fun tex(a: Int, b: Int) = gl.texture(a, b, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP)
        color = tex(w, h); flat = gl.frame(w, h, color, 0, samples <= 1); main = if (samples > 1) gl.frame(w, h, 0, 0, true, samples) else flat
        sw = max(1, w / 3); sh = max(1, h / 3); halfT = tex(sw, sh); half = gl.frame(sw, sh, halfT, 0, false); half2T = tex(sw, sh); half2 = gl.frame(sw, sh, half2T, 0, false); glowT = tex(sw, sh); glowF = gl.frame(sw, sh, glowT, 0, false)
    }

    /** 모든 셰이더가 함께 쓰는 값. */
    fun share(p: Program, s: Scene, view: FloatArray = s.eye.both): Program {
        p.use(); val l = s.light
        p.m4("uView", view); p.v3("uEye", s.eye.at); p.v4("uSun", l.sun.x, l.sun.y, l.sun.z, l.shade); p.v3("uSunColor", l.sunColor); p.v3("uSky", l.sky); p.v3("uGround", l.ground)
        p.v3("uHaze", l.haze); p.v3("uHazeSun", l.hazeSun); p.v4("uAir", l.thick, l.low, l.exposure, l.night); p.f("uTime", s.time); p.v4v("uGust", s.gusts, 4); p.m4("uShadow", shadow)
        p.v4("uMist", s.mist[0], s.mist[1], s.mist[2], s.rain); p.i("tShadow", 1); p.i("tNoise", 0); p.f("uClip", s.mirrorLevel - 0.03f); return p
    }

    fun render(s: Scene, to: Int, w: Int, h: Int) {
        valley?.triangles = 0; s.eye.settle(width.toFloat() / height); aimShadow(s); planesOf = null
        gl.bindTexture(0, noise)
        gl.enable(Gl.DEPTH_TEST); gl.enable(Gl.CULL_FACE); gl.cull(Gl.BACK); gl.depthFunc(Gl.LEQUAL); gl.depthMask(true); gl.disable(Gl.BLEND)
        gl.bindFrame(shadowFrame, SHADOW, SHADOW); gl.clear(0f, 0f, 0f, 0f, color = false)
        gl.enable(Gl.POLYGON_OFFSET); gl.polygonOffset(1.6f, 3f)
        valley?.shadow(s, shadow); beasts(s, beastDepth, shadow, 1); gl.disable(Gl.POLYGON_OFFSET)
        gl.bindTexture(1, shadowMap)
        if (valley != null && reflections) reflect(s, valley)
        gl.bindFrame(main, width, height); gl.clear(0f, 0f, 0f, 1f)
        gl.enable(Gl.ALPHA_TO_COVERAGE); gl.disable(Gl.ALPHA_TO_COVERAGE)
        valley?.solid(s, s.eye.both)
        beasts(s, beastP, s.eye.both, shells)
        backdrop(s, s.eye.both, s.eye.inverse)
        valley?.water(s, if (reflections) mirrorT else 0)
        motes.draw(s, lush, empty)
        if (main != flat) gl.resolve(main, flat, width, height)
        finish(s, to, w, h)
    }

    fun backdrop(s: Scene, view: FloatArray, inverse: FloatArray) {
        val p = share(sky, s, view); p.m4("uUnview", inverse); p.v3("uZenith", s.light.zenith); p.v3("uHorizon", s.light.horizon)
        gl.depthMask(false); gl.bindVertexArray(empty); gl.drawArrays(Gl.TRIANGLES, 0, 3); gl.depthMask(true)
    }

    fun beasts(s: Scene, p: Program, view: FloatArray, layers: Int, far: Float = 46f) {
        share(p, s, view)
        for (c in s.cast) {
            if (!c.visible) continue
            val d = c.at.distance(s.eye.at); if (d > far) continue
            if (layers > 1 && !inView(s.eye.both, c.at, c.radius * 1.6f)) continue
            // 멀수록 털을 덜 겹친다.
            val n = if (layers <= 1) 1 else (layers * clamp(1.5f - d * max(0.35f, s.eye.fov) * 0.05f / max(0.25f, c.radius), 0.28f, 1f)).toInt().coerceAtLeast(3)
            p.v4v("uBone", c.pose.skin, c.pose.count * 3); p.f("uShells", n.toFloat()); p.f("uFur", if (c.beast.fur > 0) c.beast.fur * c.pose.skinScale else 0f); p.f("uWet", c.wet); p.f("uGlow", c.glow); p.v3("uTint", c.tint); p.f("uBody", c.radius * 2.4f); val e = c.beast.eye; p.v4("uEyeAt", e[0], e[1], e[2], e[3]); val k = c.beast.lid; p.v4("uLid", k[0], k[1], k[2], c.lid); p.v3("uGaze", c.beast.gaze); p.i("uCoat", COATS[c.beast.name] ?: 0)
            val m = mesh(c.beast); gl.bindVertexArray(m.vao); gl.drawElementsInstanced(c.beast.furry, 0, n); if (c.beast.furry < c.beast.indexCount) gl.drawElementsInstanced(c.beast.indexCount - c.beast.furry, c.beast.furry * 2, 1)
        }
        gl.bindVertexArray(0)
    }
    /** 수면을 거울 삼아 뒤집은 눈으로 한 번 더 작게 그린다. */
    private fun reflect(s: Scene, valley: ValleyPainter) {
        Mat.identity(flip); flip[5] = -1f; flip[13] = 2 * s.mirrorLevel; Mat.multiply(mirrorView, s.eye.both, flip); Mat.invert(mirrorInverse, mirrorView); planesOf = null
        gl.bindFrame(mirrorF, MIRROR_W, MIRROR_H); gl.clear(0f, 0f, 0f, 1f); val y = s.eye.at.y; s.eye.at.y = 2 * s.mirrorLevel - y
        valley.mirror(s, mirrorView); gl.cull(Gl.FRONT); beasts(s, beastP, mirrorView, 1, 30f); gl.cull(Gl.BACK); gl.disable(Gl.CULL_FACE); backdrop(s, mirrorView, mirrorInverse); gl.enable(Gl.CULL_FACE); s.eye.at.y = y
    }

    private val planes = FloatArray(24); private var planesOf: FloatArray? = null
    /** 보는 눈이 바뀔 때마다 화면의 다섯 테두리를 셈해 둔다. */
    private fun frame(m: FloatArray) {
        planesOf = m
        for (k in 0 until 6) { val r = k / 2; val sgn = if (k % 2 == 0) 1f else -1f; var l = 0f; for (c in 0..3) { val v = m[c * 4 + 3] + sgn * m[c * 4 + r]; planes[k * 4 + c] = v; if (c < 3) l += v * v }; l = 1f / kotlin.math.sqrt(max(l, 1e-12f)); for (c in 0..3) planes[k * 4 + c] *= l }
    }
    fun inView(view: FloatArray, at: Vec, r: Float): Boolean {
        if (planesOf !== view) frame(view)
        for (k in 0 until 6) if (planes[k * 4] * at.x + planes[k * 4 + 1] * at.y + planes[k * 4 + 2] * at.z + planes[k * 4 + 3] < -r) return false
        return true
    }

    private fun aimShadow(s: Scene) {
        val e = s.eye; val l = s.light.sun; val span = clamp(e.focus * 0.95f, 7f, 23f)
        val c = Vec(e.look.x, e.look.y, e.look.z - span * 0.18f)
        Mat.lookAt(shadowView, Vec(c.x + l.x * 60, c.y + l.y * 60, c.z + l.z * 60), c, Eye.UP)
        // 그림자 칸에 맞춰 움직여야 가장자리가 떨리지 않는다.
        val unit = 2 * span / SHADOW; val x = shadowView[12]; val y = shadowView[13]; shadowView[12] = (x / unit).toInt() * unit; shadowView[13] = (y / unit).toInt() * unit
        Mat.ortho(shadowProjection, -span, span, -span, span, 5f, 120f); Mat.multiply(shadow, shadowProjection, shadowView)
    }

    private fun finish(s: Scene, to: Int, w: Int, h: Int) {
        gl.disable(Gl.DEPTH_TEST); gl.disable(Gl.CULL_FACE); gl.disable(Gl.BLEND); gl.bindVertexArray(empty)
        val e = s.eye; val f = floatArrayOf(e.focus, e.depth, e.falloff, e.blur)
        fun pass(p: Program, frame: Int, pw: Int, ph: Int, texture: Int) { gl.bindFrame(frame, pw, ph); gl.bindTexture(0, texture); p.use(); p.i("tColor", 0) }
        pass(shrink, half, sw, sh, color); shrink.v2("uStep", 0.75f / width, 0.75f / height); shrink.v4("uFocus", f[0], f[1], f[2], f[3]); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        pass(glow, half2, sw, sh, halfT); glow.v2("uStep", 2.2f / sw, 0f); glow.f("uFirst", 1f); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        pass(glow, glowF, sw, sh, half2T); glow.v2("uStep", 0f, 2.2f / sh); glow.f("uFirst", 0f); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        pass(blur, half2, sw, sh, halfT); blur.v2("uStep", 1.15f / sw, 0f); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        pass(blur, half, sw, sh, half2T); blur.v2("uStep", 0f, 1.15f / sh); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        gl.bindFrame(to, w, h); develop.use(); gl.bindTexture(0, color); gl.bindTexture(2, halfT); gl.bindTexture(3, glowT); develop.i("tColor", 0); develop.i("tSoft", 2); develop.i("tGlow", 3)
        develop.v4("uFocus", f[0], f[1], f[2], f[3]); develop.v4("uGrade", 0.26f, 1.06f, 0.38f, 0.40f); gl.drawArrays(Gl.TRIANGLES, 0, 3)
        gl.bindTexture(0, 0); gl.bindTexture(2, 0); gl.bindTexture(3, 0)
    }

    companion object { const val HEAD = "#version 300 es\n"; const val SHADOW = 2048; const val MIRROR_W = 384; const val MIRROR_H = 640
        /** 꼭짓점으로 담기에는 잔 무늬. 셰이더가 쉬는 자세의 자리에서 셈한다. */
        private val COATS = mapOf("deer" to 1, "lynx" to 2, "hedgehog" to 3)
    }
}
