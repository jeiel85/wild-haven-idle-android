package com.jeiel85.wildhavenidle.view

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceTest {
    private val asked = 16.7f

    /** [seconds] 동안 그린다. [cost]는 단계마다 한 장에 드는 시간이고, 단계를 바꾼 첫 장은 늘 느리다. 그린 장수를 돌려준다. */
    private fun run(p: Pace, seconds: Float, want: Float = asked, cost: (Int) -> Float): Int {
        var spent = 0f; var n = 0; var fresh = true
        while (spent < seconds * 1000) { val ms = if (fresh) 300f else maxOf(want, cost(p.tier)); fresh = p.passed(ms, want); spent += ms; n++; if (p.crawling) break }
        return n
    }

    @Test fun aStrongPhoneReachesTheTopWithinSeconds() { val p = Pace(); run(p, 5f) { 3f + it * 2 }; assertEquals(Pace.TIERS.lastIndex, p.tier); assertFalse(p.crawling) }

    /** 한가한 그래픽 칩은 느리게 돈다. 켜자마자 느린 것은 벅찬 것이 아니다. */
    @Test fun aSleepyGraphicsChipIsNotAWeakOne() {
        val p = Pace(); var n = 0; run(p, 8f) { if (n++ < 20) 34f else 12f }; assertEquals(Pace.TIERS.lastIndex, p.tier)
    }

    @Test fun aPhoneStaysWhereFramesFitAndTriesHigherOnlyOnce() {
        val p = Pace(); val seen = ArrayList<Int>(); run(p, 30f) { if (seen.lastOrNull() != it) seen += it; listOf(3f, 5f, 9f, 24f, 40f)[it] }
        assertEquals(2, p.tier); assertEquals(listOf(2, 3, 2), seen)
    }

    @Test fun whatWasLearnedIsKeptForNextTime() {
        val first = Pace(); run(first, 30f) { listOf(3f, 5f, 9f, 24f, 40f)[it] }
        val next = Pace(first.memo); assertEquals(2, next.tier); val seen = HashSet<Int>(); run(next, 30f) { seen += it; listOf(3f, 5f, 9f, 24f, 40f)[it] }; assertEquals(setOf(2), seen)
    }

    @Test fun aWeakPhoneGoesDownButKeepsMoving() { val p = Pace(); run(p, 20f) { listOf(12f, 22f, 36f, 60f, 90f)[it] }; assertEquals(0, p.tier); assertFalse(p.crawling) }

    /** 그래픽 칩이 없는 기기(CI 에뮬레이터)에서는 드물게 그려 단추가 늦어지지 않게 한다. */
    @Test fun withoutAGraphicsChipItCrawlsAtOnce() { val p = Pace(); val frames = run(p, 60f) { 400f + it * 900f }; assertEquals(0, p.tier); assertTrue(p.crawling); assertTrue("오래 재지 않는다: $frames", frames <= 6) }

    @Test fun aPhoneThatGetsHotStepsDownOnlyAfterAWhileAndRemembersItsBest() {
        val p = Pace(); run(p, 6f) { 5f }; val at = p.tier; val memo = p.memo
        repeat(60) { assertFalse(p.passed(40f, asked)) }; assertEquals(at, p.tier)
        var moved = false; repeat(120) { if (!moved) moved = p.passed(40f, asked) }; assertTrue(moved); assertEquals(at - 1, p.tier); assertEquals(memo, p.memo)
    }

    /** 가운데값은 맞아도 여덟 장에 한 장씩 밀리면 훑을 때 걸린다. */
    @Test fun aSteadyStutterStepsDownWithinSeconds() {
        val p = Pace(); run(p, 6f) { 5f }; val at = p.tier; val memo = p.memo; var n = 0
        while (p.tier == at && n < 400) { p.passed(if (n % 8 == 0) 33.3f else asked, asked); n++ }
        assertEquals(at - 1, p.tier); assertTrue("몇 초 안에: $n", n in 100..300); assertEquals(memo, p.memo)
    }

    @Test fun aRareHitchChangesNothing() { val p = Pace(); run(p, 6f) { 5f }; val at = p.tier; repeat(4000) { p.passed(if (it % 30 == 0) 33.3f else asked, asked) }; assertEquals(at, p.tier) }

    @Test fun aShortPauseIsNotSlowness() { val p = Pace(); run(p, 6f) { 5f }; val at = p.tier; repeat(600) { p.passed(if (it % 50 == 0) 4_000f else asked, asked) }; assertEquals(at, p.tier) }

    /** 판을 열어 두면 일부러 드물게 그린다. 그때는 더 올려도 되는지 알 수 없다. */
    @Test fun drawingRarelyOnPurposeProvesNothing() { val p = Pace(); run(p, 20f, want = 66.7f) { 5f }; assertEquals(Pace.START, p.tier); assertEquals(Pace.NEW, p.memo) }
}
