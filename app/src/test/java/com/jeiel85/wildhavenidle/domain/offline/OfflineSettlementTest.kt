package com.jeiel85.wildhavenidle.domain.offline

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSettlementTest {

    @Test
    fun announcesOnceAwayForAMinute() {
        assertFalse(OfflineSettlement(reward = 100.0, awayMillis = 59_999L).shouldAnnounce)
        assertTrue(OfflineSettlement(reward = 100.0, awayMillis = 60_000L).shouldAnnounce)
    }

    @Test
    fun doesNotAnnounceRewardThatWouldShowAsZero() {
        assertFalse(OfflineSettlement(reward = 0.0, awayMillis = 3_600_000L).shouldAnnounce)
        assertFalse(OfflineSettlement(reward = 0.9, awayMillis = 3_600_000L).shouldAnnounce)
        assertTrue(OfflineSettlement(reward = 1.0, awayMillis = 3_600_000L).shouldAnnounce)
    }
}
