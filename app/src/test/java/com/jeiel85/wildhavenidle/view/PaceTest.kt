package com.jeiel85.wildhavenidle.view

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceTest {
    /** [cost]는 단계마다 한 장을 그리는 데 걸리는 시간. 첫 장은 셰이더를 올리느라 늘 느리다. */
    private fun settle(pace: Pace, cost: (Int) -> Float): Int { var n = 0; while (pace.looking && n < 200) { pace.took(if (n == 0) 900f else cost(pace.tier)); n++ }; return n }

    @Test fun aStrongPhoneGoesAllTheWayUp() { val p = Pace(); settle(p) { 1.2f + it }; assertEquals(Pace.TIERS.lastIndex, p.tier); assertFalse(p.crawling) }

    @Test fun aPhoneStaysWhereFramesFit() { val p = Pace(); settle(p) { listOf(3f, 5f, 8f, 17f, 30f)[it] }; assertEquals(2, p.tier) }

    @Test fun climbingTooHighComesBackOnceAndStays() {
        val p = Pace(1); settle(p) { listOf(2f, 4f, 6f, 16f, 30f)[it] }; assertEquals(2, p.tier); assertFalse(p.looking)
    }

    @Test fun aWeakPhoneGoesDownButKeepsMoving() { val p = Pace(); settle(p) { listOf(12f, 20f, 34f, 60f, 90f)[it] }; assertEquals(0, p.tier); assertFalse(p.crawling) }

    /** 그래픽 칩이 없는 기기(CI 에뮬레이터)에서는 드물게 그려 단추가 늦어지지 않게 한다. */
    @Test fun withoutAGraphicsChipItCrawls() { val p = Pace(); val frames = settle(p) { 400f + it * 900f }; assertEquals(0, p.tier); assertTrue(p.crawling); assertTrue("오래 재지 않는다: $frames", frames <= 6) }

    @Test fun aPhoneThatGetsHotStepsDownOnlyAfterAWhile() {
        val p = Pace(); settle(p) { 9f }; val at = p.tier
        repeat(89) { assertFalse(p.passed(40f, 16.7f)) }; assertEquals(at, p.tier)
        var moved = false; repeat(120) { moved = p.passed(40f, 16.7f) || moved }; assertTrue(moved); assertEquals(at - 1, p.tier)
    }

    @Test fun aShortPauseIsNotSlowness() { val p = Pace(); settle(p) { 9f }; val at = p.tier; repeat(400) { p.passed(if (it % 50 == 0) 4_000f else 16.7f, 16.7f) }; assertEquals(at, p.tier) }
}
