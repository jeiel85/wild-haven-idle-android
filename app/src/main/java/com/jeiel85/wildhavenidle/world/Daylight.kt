package com.jeiel85.wildhavenidle.world

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** 하루의 빛. [hour]는 0~24이고, 적어 둔 때 사이는 부드럽게 이어진다. */
class Daylight {
    val sun = Vec(); val sunColor = Vec(); val sky = Vec(); val ground = Vec(); val haze = Vec(); val hazeSun = Vec()
    val zenith = Vec(); val horizon = Vec()
    var shade = 0.9f; var thick = 0.02f; var low = 0.3f; var exposure = 1f; var night = 0f
    var hour = 9f; private set

    private class Key(
        val hour: Float, val sun: Int, val power: Float, val sky: Int, val skyPower: Float, val ground: Int, val haze: Int, val hazeSun: Int,
        val zenith: Int, val horizon: Int, val thick: Float, val low: Float, val exposure: Float, val night: Float,
    )

    /** 해와 달은 늘 골짜기 뒤편 왼쪽에서 비춰, 나무와 동물의 가장자리가 빛난다. */
    fun set(hour: Float): Daylight {
        this.hour = ((hour % 24f) + 24f) % 24f; val h = this.hour
        var i = keys.indexOfLast { it.hour <= h }; if (i < 0) i = keys.lastIndex
        val a = keys[i]; val b = keys[(i + 1) % keys.size]
        val span = (b.hour - a.hour + 24f) % 24f; val k = smooth(0f, 1f, ((h - a.hour + 24f) % 24f) / span)
        fun tone(out: Vec, x: Int, y: Int, p: Float = 1f) { out.set(mix(red(x), red(y), k), mix(green(x), green(y), k), mix(blue(x), blue(y), k)).scale(p) }
        tone(sunColor, a.sun, b.sun, mix(a.power, b.power, k)); tone(sky, a.sky, b.sky, mix(a.skyPower, b.skyPower, k)); tone(ground, a.ground, b.ground, 0.55f * mix(a.skyPower, b.skyPower, k))
        tone(haze, a.haze, b.haze); tone(hazeSun, a.hazeSun, b.hazeSun); tone(zenith, a.zenith, b.zenith); tone(horizon, a.horizon, b.horizon)
        thick = mix(a.thick, b.thick, k); low = mix(a.low, b.low, k); exposure = mix(a.exposure, b.exposure, k); night = mix(a.night, b.night, k)
        // 낮에는 해가 왼쪽에서 오른쪽으로 건너가고, 밤에는 달이 같은 길을 간다.
        val day = h in 5.2f..19.2f
        val p = if (day) (h - 5.2f) / 14f else ((h - 19.2f + 24f) % 24f) / 10f
        val az = mix(-1.15f, 0.95f, p); val el = 0.20f + sin(p * PI.toFloat()) * (if (day) 0.72f else 0.55f)
        sun.set(sin(az) * cos(el), sin(el), -cos(az) * cos(el) * 0.75f).unit()
        // 해와 달이 바뀌는 사이에는 그림자가 옅어져 방향이 바뀌어도 튀지 않는다.
        val edge = minOf(kotlin.math.abs(h - 5.2f), kotlin.math.abs(h - 19.2f))
        shade = smooth(0f, 0.7f, edge) * mix(0.94f, 0.78f, night); sunColor.scale(max(0.12f, smooth(0f, 0.6f, edge)))
        return this
    }

    companion object {
        private fun lin(v: Int): Float { val c = v / 255f; return c * c * (0.6f + 0.4f * c) }
        private fun red(c: Int) = lin(c shr 16 and 255); private fun green(c: Int) = lin(c shr 8 and 255); private fun blue(c: Int) = lin(c and 255)
        private val keys = listOf(
            Key(0f, 0xA6BEF0, 1.7f, 0x5672B0, 1.35f, 0x2A3A48, 0x1E3152, 0x40568A, 0x0A1430, 0x233A62, 0.030f, 0.42f, 1.25f, 1f),
            Key(4.3f, 0xA6BEF0, 1.5f, 0x5C78B4, 1.3f, 0x33424F, 0x3A4C78, 0x6A6E9A, 0x1A2A52, 0x5A6490, 0.034f, 0.6f, 1.2f, 0.85f),
            Key(5.8f, 0xFFA868, 3.0f, 0x8E9CD0, 1.1f, 0x7A6A60, 0xC8AEB4, 0xFFC79A, 0x5C7EB8, 0xFFCFA8, 0.034f, 0.75f, 1.0f, 0.15f),
            Key(7.5f, 0xFFDAB0, 4.1f, 0x9DBBE6, 1.05f, 0x8C8258, 0xC6D2D2, 0xFFE2B4, 0x5E97D2, 0xE8E6D2, 0.024f, 0.45f, 0.98f, 0f),
            Key(12f, 0xFFF0D2, 4.7f, 0xA2C6F0, 1.12f, 0x8E9460, 0xBCD6DE, 0xF2F0DA, 0x4E92DA, 0xCFE6EC, 0.018f, 0.16f, 0.92f, 0f),
            Key(16.2f, 0xFFDEB0, 4.4f, 0xA0BEE6, 1.02f, 0x968A58, 0xD2D2C0, 0xFFE6B0, 0x5C96D2, 0xF0E4C4, 0.021f, 0.22f, 0.95f, 0f),
            Key(18.2f, 0xFFA862, 3.9f, 0x9CA2D6, 1.08f, 0x86705E, 0xC6AEBE, 0xFFC08C, 0x5A78B8, 0xFFC79C, 0.027f, 0.42f, 1.0f, 0.08f),
            Key(19.6f, 0xB0A8E0, 1.1f, 0x6A74B4, 1.0f, 0x46465A, 0x6A6490, 0xB07C90, 0x2C3C74, 0x8C6E94, 0.031f, 0.5f, 1.15f, 0.7f),
            Key(21f, 0xA6BEF0, 1.7f, 0x5672B0, 1.35f, 0x2A3A48, 0x1E3152, 0x40568A, 0x0A1430, 0x233A62, 0.030f, 0.42f, 1.25f, 1f),
        )
    }
}
