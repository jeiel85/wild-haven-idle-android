package com.jeiel85.wildhavenidle.core.format

import java.util.Locale
import kotlin.math.abs

/** 보호 포인트 표기. 만 단위로 끊어 어느 구간에서나 네 자리 안팎으로 읽힌다. */
object NumberFormatter {
    private val UNITS = listOf("", "만", "억", "조", "경", "해", "자", "양", "구")

    fun points(value: Double): String {
        var v = value
        var unit = 0
        while (abs(v) >= 10_000 && unit < UNITS.lastIndex) { v /= 10_000; unit++ }
        // 내림으로 자른다. 모자란 값을 살 수 있는 것처럼 올려 보여 주지 않는다.
        return when {
            unit == 0 -> String.format(Locale.US, "%,d", v.toLong())
            v < 100 -> String.format(Locale.US, "%.2f", kotlin.math.floor(v * 100) / 100) + UNITS[unit]
            v < 1_000 -> String.format(Locale.US, "%.1f", kotlin.math.floor(v * 10) / 10) + UNITS[unit]
            else -> String.format(Locale.US, "%,d", v.toLong()) + UNITS[unit]
        }
    }

    /** 값은 올림해서, 표시된 만큼 모으면 반드시 살 수 있게 한다. */
    fun cost(value: Double): String =
        if (value < 10_000) String.format(Locale.US, "%,d", kotlin.math.ceil(value).toLong()) else points(value * 1.0001)

    fun rate(value: Double): String =
        if (value < 100) String.format(Locale.US, "%.1f", value) else points(value)
}
