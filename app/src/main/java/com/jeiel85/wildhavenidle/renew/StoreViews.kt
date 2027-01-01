package com.jeiel85.wildhavenidle.renew

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.shop.Offer
import com.jeiel85.wildhavenidle.shop.Why

private const val PRIVACY = "https://jeiel85.github.io/wild-haven-idle-android/privacy.html"

/** 원할 때만 고르는 덤. 지금 받을 수 없으면 아예 보이지 않는다. */
@Composable
fun ExtraButton(text: String, tag: String, onEarned: () -> Unit) {
    val extras = LocalStore.current?.extras ?: return; val t = LocalTongue.current
    if (!extras.ready) return
    LeafButton({ extras.earn(onEarned) }, Modifier.fillMaxWidth().testTag(tag), Tone.PLAIN) { ink ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(text, color = ink, voice = Voice.BOLD, align = TextAlign.Center)
            Txt(if (extras.free) t("오늘 ${extras.left}번 남음", "${extras.left} left today") else t("광고 보기 · 오늘 ${extras.left}번 남음", "Watch an ad · ${extras.left} left today"), size = 14.sp, color = ink, align = TextAlign.Center)
        }
    }
}

/** 설정 안의 광고 제거와 개인정보 항목. */
@Composable
fun StoreRows() {
    val store = LocalStore.current ?: return; val t = LocalTongue.current
    val activity = LocalActivity.current; val links = LocalUriHandler.current; val offer = store.shop.offer; val n = DailyCount.PER_DAY
    Row(Modifier.fillMaxWidth().hair().padding(vertical = 14.dp).testTag("store"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt(t("광고 제거", "Remove ads"), size = 17.sp)
            Txt(
                when (offer) {
                    Offer.Owned -> t("구매했어요. 광고 없이 하루 ${n}번 덤을 받아요", "Bought. You get $n extras a day without ads")
                    Offer.Waiting -> t("결제가 끝나면 적용돼요", "Applies once the payment is complete")
                    Offer.Asking -> t("Google Play에 확인하고 있어요", "Checking with Google Play")
                    is Offer.Open -> t("한 번 구매하면 광고 없이 하루 ${n}번 덤을 받아요", "Buy once and get $n extras a day without ads")
                    is Offer.Closed -> when (offer.why) {
                        Why.NoPlay -> t("이 기기에서는 Google Play 결제를 쓸 수 없어요", "Google Play billing is not available on this device")
                        Why.NotOnSale -> t("지금은 판매하지 않아요", "Not on sale right now")
                        Why.NoAnswer -> t("Google Play에 연결하지 못했어요", "Could not reach Google Play")
                    }
                },
                size = 14.sp, color = Tint.Haze,
            )
        }
        when (offer) {
            is Offer.Open -> LeafButton({ activity?.let(store.shop::buy) }, Modifier.widthIn(min = 96.dp, max = 150.dp).testTag("buy"), Tone.SEED) { Txt(offer.price, color = it, voice = Voice.BOLD) }
            is Offer.Closed -> LeafButton({ store.shop.ask() }, Modifier.testTag("restore"), Tone.PLAIN) { Txt(t("다시 확인", "Check again"), size = 14.sp, color = it) }
            else -> Unit
        }
    }
    Link(t("개인정보처리방침", "Privacy policy"), "privacy") { links.openUri(PRIVACY) }
    if (store.extras.consentCanChange) Link(t("광고 동의 바꾸기", "Change ad consent"), "consent") { store.extras.changeConsent() }
}

@Composable
private fun Link(text: String, tag: String, onClick: () -> Unit) = Txt(text, Modifier.fillMaxWidth().hair().clickable(role = Role.Button, onClick = onClick).padding(vertical = 15.dp).testTag(tag), size = 17.sp, color = Tint.Leaf)
