package com.jeiel85.wildhavenidle.world

/** 공중에 떠다니는 것들: 거두는 빛, 나비, 꽃가루, 반딧불이, 물보라, 햇살 줄기. */
class Motes {
    /** 거두는 빛의 자리와 크기. 크기가 0이면 그리지 않는다. */
    val lights = FloatArray(LIGHTS * 4); var lightCount = 0
    /** 금빛인 것의 자리를 비트로 적는다. */
    var goldMask = 0
    /** 나비의 자리와 방향. 첫째는 잡으면 생산이 늘어나는 금빛 나비다. */
    val wings = FloatArray(WINGS * 4); var wingCount = 0
    companion object { const val LIGHTS = 32; const val WINGS = 8 }
}

/** [Motes]를 그린다. 점 하나마다 네모 한 장이고, 자리는 대부분 셰이더가 셈한다. */
class MotePainter(private val gl: Gl, private val stage: Stage) {
    private val p = stage.make("mote", "mote", lit = false)
    private val right = Vec(); private val up = Vec(); private val spots = FloatArray(Motes.LIGHTS * 4)

    fun draw(s: Scene, rich: Float, empty: Int) {
        stage.share(p, s); val v = s.eye.view; right.set(v[0], v[4], v[8]); up.set(v[1], v[5], v[9]); p.v3("uLook", s.eye.look); p.v3("uRight", right); p.v3("uUp", up); p.f("uSpan", clamp(s.eye.focus, 6f, 26f))
        gl.enable(Gl.BLEND); gl.depthMask(false); gl.disable(Gl.CULL_FACE); gl.bindVertexArray(empty)
        fun go(kind: Int, n: Int, amount: Float, add: Boolean) { if (n <= 0 || amount <= 0.01f) return; gl.blend(Gl.SRC_ALPHA, if (add) Gl.ONE else Gl.ONE_MINUS_SRC_ALPHA); p.i("uKind", kind); p.f("uAmount", amount); gl.drawArraysInstanced(Gl.TRIANGLE_STRIP, 0, 4, n) }
        val l = s.light; val life = Region.life(s.grow, s.eye.look.x)
        if (s.eye.look.x < -18f) go(4, (26 * rich).toInt(), mix(0.35f, 1f, s.grow[7]), false)
        // 해가 낮을 때만 나무 사이로 줄기가 보인다.
        go(5, 10, (1 - l.night) * smooth(0.95f, 0.45f, l.sun.y) * mix(0.25f, 1f, life), true)
        go(0, (90 * rich).toInt(), mix(0.5f, 1f, life), true); go(1, (54 * rich).toInt(), l.night * life, true)
        val m = s.motes
        if (m.wingCount > 0) { m.wings.copyInto(spots); p.v4v("uSpot", spots, Motes.LIGHTS); go(3, m.wingCount, 1f, false) }
        if (m.lightCount > 0) { m.lights.copyInto(spots); p.v4v("uSpot", spots, Motes.LIGHTS); p.i("uGold", m.goldMask); go(2, m.lightCount, 1f, false) }
        gl.bindVertexArray(0); gl.depthMask(true); gl.disable(Gl.BLEND); gl.enable(Gl.CULL_FACE)
    }
}
