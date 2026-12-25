package com.jeiel85.wildhavenidle.domain.offline

/**
 * 화면을 떠나 있던 시간에 대한 정산 결과.
 *
 * @param reward 이번 정산으로 더해진 보호 포인트.
 * @param awayMillis 마지막 저장 시각부터 지금까지의 경과 시간(보상 상한과 무관한 실제 경과).
 */
data class OfflineSettlement(
    val reward: Double,
    val awayMillis: Long,
) {
    /**
     * 복귀 안내 팝업을 띄울 만한 정산인지. 화면 회전이나 잠깐 다른 앱을 다녀온 정도는
     * 포인트만 조용히 더하고 알리지 않는다.
     */
    val shouldAnnounce: Boolean
        get() = awayMillis >= MIN_AWAY_MILLIS_TO_ANNOUNCE && reward >= 1.0

    companion object {
        const val MIN_AWAY_MILLIS_TO_ANNOUNCE = 60_000L
    }
}
