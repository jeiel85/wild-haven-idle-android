package com.jeiel85.wildhavenidle.view

/** 얼마나 곱게 그리는지. [lines]는 안쪽에서 그리는 세로 줄 수다. */
data class Detail(val lines: Int, val samples: Int, val shells: Int, val lush: Float, val leaves: Float, val reflections: Boolean)

/**
 * 기기에 맞는 [Detail]을 고른다. 처음 몇 장은 그래픽 칩이 다 그릴 때까지 기다려 재고, 넉넉하면 올리고 벅차면 내린다.
 * 그 뒤로는 화면이 밀리는지만 본다. 가장 낮은 단계로도 벅찬 기기(그래픽 칩이 없는 경우)에서는 1초에 [CRAWL]장만 그려
 * 단추와 글이 늦어지지 않게 한다.
 */
class Pace(start: Int = START) {
    var tier = start.coerceIn(0, TIERS.lastIndex); private set
    var crawling = false; private set
    val detail get() = TIERS[tier]
    private var looked = 0; private var best = Float.MAX_VALUE; private var ceiling = TIERS.lastIndex
    private var sum = 0f; private var counted = 0; private var late = 0

    /** 다음 장은 그래픽 칩이 다 그릴 때까지 기다려 잰다. */
    val looking get() = looked < LOOK

    /** 기다려 잰 한 장이 [ms] 걸렸다. 단계가 바뀌면 true. */
    fun took(ms: Float): Boolean {
        if (!looking) return false
        // 첫 장은 셰이더와 그림을 올리느라 늘 느리다.
        looked++; if (looked > 1) best = minOf(best, ms)
        // 견줄 것도 없이 느리면 더 재지 않는다.
        if (looked in 2 until LOOK && best > HOPELESS * 2) looked = LOOK
        if (looked < LOOK) return false
        return when {
            best > TOO_LONG && tier == 0 -> { crawling = best > HOPELESS; crawling }
            best > TOO_LONG -> { ceiling = tier - 1; move(if (best > TOO_LONG * 2.5f) maxOf(0, tier - 2) else tier - 1) }
            best < ROOMY && tier < ceiling -> move(tier + 1)
            else -> false
        }
    }

    /** 앞 장이 나온 지 [ms] 만에 이번 장이 나왔다. [asked]는 바란 간격. 단계가 바뀌면 true. */
    fun passed(ms: Float, asked: Float): Boolean {
        if (looking || crawling) return false
        // 잠깐 멈춘 것(화면을 옮겨 다닌 때)은 세지 않는다.
        if (ms < asked * 12) { sum += ms; counted++ }
        if (counted < WINDOW) return false
        val mean = sum / counted; sum = 0f; counted = 0
        late = if (mean > asked * 1.45f) late + 1 else 0
        if (late < 2 || tier == 0) return false
        late = 0; ceiling = tier - 1; return move(tier - 1)
    }

    private fun move(to: Int): Boolean { if (to == tier) return false; tier = to; looked = 0; best = Float.MAX_VALUE; return true }

    companion object {
        val TIERS = listOf(
            Detail(540, 1, 4, 0.30f, 0.35f, false),
            Detail(760, 1, 6, 0.50f, 0.50f, false),
            Detail(960, 2, 9, 0.70f, 0.70f, true),
            Detail(1200, 4, 12, 0.85f, 0.85f, true),
            Detail(1480, 4, 14, 1f, 1f, true),
        )
        const val START = 2; const val LOOK = 7; const val CRAWL = 3
        private const val TOO_LONG = 14.5f; private const val ROOMY = 6.5f; private const val HOPELESS = 70f; private const val WINDOW = 90
    }
}
