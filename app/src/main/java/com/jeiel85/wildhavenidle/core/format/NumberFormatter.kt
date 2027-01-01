package com.jeiel85.wildhavenidle.core.format

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** 보호 포인트 표기. 한국어는 만 단위, 영어는 천 단위로 끊어 어느 구간에서나 네 자리 안팎으로 읽힌다. */
object NumberFormatter {
    private val KOREAN = listOf("", "만", "억", "조", "경", "해", "자", "양", "구")
    private val ENGLISH = listOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc")

    fun points(value: Double, korean: Boolean = true): String {
        val units = if (korean) KOREAN else ENGLISH
        val step = if (korean) 10_000.0 else 1_000.0
        var v = value
        var unit = 0
        // 영어도 만 아래는 줄이지 않고 그대로 적는다.
        if (abs(v) >= 10_000) while (abs(v) >= step && unit < units.lastIndex) { v /= step; unit++ }
        // 내림으로 자른다. 모자란 값을 살 수 있는 것처럼 올려 보여 주지 않는다.
        return when {
            unit == 0 -> String.format(Locale.US, "%,d", v.toLong())
            v < 100 -> String.format(Locale.US, "%.2f", floor(v * 100) / 100) + units[unit]
            v < 1_000 -> String.format(Locale.US, "%.1f", floor(v * 10) / 10) + units[unit]
            else -> String.format(Locale.US, "%,d", v.toLong()) + units[unit]
        }
    }

    /** 값은 올림해서, 표시된 만큼 모으면 반드시 살 수 있게 한다. */
    fun cost(value: Double, korean: Boolean = true): String =
        if (value < 10_000) String.format(Locale.US, "%,d", ceil(value).toLong()) else points(value * 1.0001, korean)

    fun rate(value: Double, korean: Boolean = true): String =
        if (value < 100) String.format(Locale.US, "%.1f", value) else points(value, korean)
}
