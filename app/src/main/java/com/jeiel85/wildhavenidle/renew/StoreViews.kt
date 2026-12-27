package com.jeiel85.wildhavenidle.renew

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.jeiel85.wildhavenidle.renew.ui.theme.Haven
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.shop.Offer
import com.jeiel85.wildhavenidle.shop.Why

private const val PRIVACY = "https://jeiel85.github.io/wild-haven-idle-android/privacy.html"

/** 원할 때만 고르는 덤. 지금 받을 수 없으면 아예 보이지 않는다. */
@Composable
fun ExtraButton(text: String, tag: String, onEarned: () -> Unit) {
    val extras = LocalStore.current?.extras ?: return
    if (!extras.ready) return
    HavenButton({ extras.earn(onEarned) }, Modifier.fillMaxWidth().testTag(tag), Tone.PLAIN) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text)
            Text(if (extras.free) "오늘 ${extras.left}번 남음" else "광고 보기 · 오늘 ${extras.left}번 남음", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** 설정 안의 광고 제거와 개인정보 항목. */
@Composable
fun StoreRows() {
    val store = LocalStore.current ?: return
    val activity = LocalActivity.current
    val links = LocalUriHandler.current
    val offer = store.shop.offer
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("store"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text("광고 제거", style = MaterialTheme.typography.titleMedium)
            Label(
                when (offer) {
                    Offer.Owned -> "구매했습니다. 광고를 보지 않고 하루 ${DailyCount.PER_DAY}번 보상을 받습니다"
                    Offer.Waiting -> "결제가 끝나면 적용됩니다"
                    Offer.Asking -> "Google Play에 확인하고 있습니다"
                    is Offer.Open -> "한 번 구매하면 광고를 보지 않고 하루 ${DailyCount.PER_DAY}번 보상을 받습니다"
                    is Offer.Closed -> when (offer.why) {
                        Why.NoPlay -> "이 기기에서는 Google Play 결제를 쓸 수 없습니다"
                        Why.NotOnSale -> "지금은 판매하지 않습니다"
                        Why.NoAnswer -> "Google Play에 연결하지 못했습니다"
                    }
                },
            )
        }
        when (offer) {
            is Offer.Open -> HavenButton({ activity?.let(store.shop::buy) }, Modifier.widthIn(min = 96.dp, max = 140.dp).testTag("buy"), Tone.GOLD) { Text(offer.price) }
            is Offer.Closed -> TextButton({ store.shop.ask() }, Modifier.testTag("restore")) { Text("다시 확인", color = Haven.MossDeep) }
            else -> Unit
        }
    }
    Row {
        TextButton({ links.openUri(PRIVACY) }) { Text("개인정보처리방침", color = Haven.MossDeep) }
        if (store.extras.consentCanChange) TextButton({ store.extras.changeConsent() }) { Text("광고 동의 바꾸기", color = Haven.MossDeep) }
    }
}
