package com.jeiel85.wildhavenidle.view

import kotlin.math.max

/** 얼마나 곱게 그리는지. [lines]는 안쪽에서 그리는 세로 줄 수다. */
data class Detail(val lines: Int, val samples: Int, val shells: Int, val lush: Float, val leaves: Float, val reflections: Boolean)

/**
 * 기기에 맞는 [Detail]을 고른다. 가운데에서 시작해, 바란 때에 맞춰 나오면 한 단계 올려 보고 밀리면 되돌아온다.
 * 한 장을 그리는 데 걸린 시간은 재지 않는다. 휴대기기의 그래픽 칩은 한가하면 느리게 돌아서, 켜자마자 재면 좋은 기기도 벅차 보인다.
 * 그려서는 안 되는 기기(그래픽 칩이 없는 경우)에서는 1초에 [CRAWL]장만 그려 단추와 글이 늦어지지 않게 한다.
 */
class Pace(memo: Int = NEW) {
    var tier = START; private set
    var crawling = false; private set
    val detail get() = TIERS[tier]
    /** 다음에 켤 때를 위해 적어 둘 값. 잠깐 뜨거워져 물러난 것은 넣지 않는다. */
    val memo get() = if (known < 0) NEW else known + 10 * ceiling

    private var known = -1; private var ceiling = TIERS.lastIndex
    /** 방금 올라와 아직 견딜지 모르는 참. */
    private var trying = false; private var top = TIERS.lastIndex; private var late = 0
    private var warm = true; private var n = 0; private var spent = 0f; private var wanted = 0f; private val times = FloatArray(WINDOW)

    init { if (memo != NEW) { ceiling = (memo / 10).coerceIn(0, TIERS.lastIndex); known = (memo % 10).coerceIn(0, ceiling); tier = known; top = ceiling } }

    /** 앞 장이 나온 지 [ms] 만에 이번 장이 나왔다. [asked]는 바란 간격. 단계가 바뀌면 true. */
    fun passed(ms: Float, asked: Float): Boolean {
        if (crawling || ms > PAUSE) return false
        if (asked > wanted * 1.2f || asked < wanted * 0.8f) { wanted = asked; n = 0; spent = 0f }
        // 단계를 바꾼 뒤 몇 장은 그림판을 새로 짓고 그래픽 칩이 깨어나는 때라 세지 않는다.
        if (warm) { n++; spent += ms; if (n >= WARM || n >= 2 && spent > 900f) { warm = false; n = 0; spent = 0f }; return false }
        times[n++] = ms; spent += ms
        if (n < WINDOW && (n < 2 || spent < 1_600f)) return false
        times.sort(0, n); val middle = times[n / 2]; var slow = 0; for (i in 0 until n) if (times[i] > asked * 1.5f) slow++
        val fine = middle <= asked * 1.12f && slow <= n * 0.1f; val bad = middle >= asked * 1.35f || slow >= n * 0.4f; val fast = asked < 24f; n = 0; spent = 0f
        if (fast && !fine && (trying || known < 0 && bad)) {
            ceiling = max(0, tier - 1); top = ceiling; trying = false
            if (middle > HOPELESS * 4 || tier == 0 && middle > HOPELESS) { crawling = true; tier = 0; return true }
            return move(if (middle > asked * 4) 0 else if (middle > asked * 2) tier - 2 else tier - 1)
        }
        if (fast && fine) { late = max(0, late - 1); trying = false; known = max(known, tier); return tier < top && move(tier + 1).also { trying = it } }
        // 몇 장씩만 밀려도 화면을 훑을 때 눈에 띈다. 이어지면 한 단계 물러난다.
        late = if (bad) late + 3 else if (!fine) late + 2 else max(0, late - 1)
        if (late < 8 || tier == 0) return false
        late = 0; top = tier - 1; return move(tier - 1)
    }

    private fun move(to: Int): Boolean { val t = to.coerceIn(0, TIERS.lastIndex); if (t == tier) return false; tier = t; warm = true; n = 0; spent = 0f; late = 0; return true }

    companion object {
        val TIERS = listOf(
            Detail(540, 1, 4, 0.30f, 0.35f, false),
            Detail(760, 1, 6, 0.50f, 0.50f, false),
            Detail(960, 2, 9, 0.70f, 0.70f, true),
            Detail(1200, 4, 12, 0.85f, 0.85f, true),
            Detail(1480, 4, 14, 1f, 1f, true),
        )
        const val NEW = -1; const val START = 2; const val CRAWL = 3
        private const val WARM = 24; private const val WINDOW = 40; private const val HOPELESS = 70f; private const val PAUSE = 6_000f
    }
}
