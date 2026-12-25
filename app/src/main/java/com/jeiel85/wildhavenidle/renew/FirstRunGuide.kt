package com.jeiel85.wildhavenidle.renew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeiel85.wildhavenidle.renew.ui.theme.ArtisticSage
import com.jeiel85.wildhavenidle.renew.ui.theme.CharcoalText
import com.jeiel85.wildhavenidle.renew.ui.theme.ForestGreen
import com.jeiel85.wildhavenidle.renew.ui.theme.WarmIvory

private data class GuideStep(
    val emoji: String,
    val title: String,
    val body: String,
)

// 탭 이름은 MainActivity.kt의 Screen.title과 맞춘다.
private val guideSteps = listOf(
    GuideStep(
        emoji = "🌿",
        title = "보호구역에 오신 것을 환영합니다",
        body = "이곳은 다친 야생동물이 머무는 작은 보호구역입니다. 보호 포인트는 시간이 지나면 저절로 모이고, 앱을 닫아 두어도 최대 8시간까지 쌓입니다.",
    ),
    GuideStep(
        emoji = "🐾",
        title = "관찰 기록에서 회복을 돕습니다",
        body = "‘관찰 기록’ 탭에서 보호 포인트를 써서 동물의 회복 단계를 올립니다. 회복을 마친 동물은 야생으로 돌려보낼 수 있습니다.",
    ),
    GuideStep(
        emoji = "🌲",
        title = "서식지를 정비하면 더 빨리 모입니다",
        body = "‘서식지 환경’ 탭에서 보호구역 환경을 정비하면 초당 모이는 보호 포인트가 늘어납니다. 새 동물이 합류하는 조건은 ‘관찰 기록’ 탭 아래쪽에 나옵니다.",
    ),
)

/**
 * 첫 실행 안내. 끝까지 넘기거나 건너뛰면 [onComplete]가 불리고, 다시 나오지 않는다.
 * 바깥을 누르거나 뒤로 가기로는 닫히지 않는다.
 */
@Composable
fun FirstRunGuide(onComplete: () -> Unit) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val step = guideSteps[stepIndex]
    val isLast = stepIndex == guideSteps.lastIndex

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("first_run_guide"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = WarmIvory),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 화면이 낮거나(가로 모드) 글자가 클 때도 아래 버튼이 밀려나지 않게 안내 글만 스크롤한다.
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                Text(text = step.emoji, style = TextStyle(fontSize = 40.sp))

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = step.body,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = CharcoalText,
                        lineHeight = 22.sp,
                    ),
                    textAlign = TextAlign.Center,
                )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "${stepIndex + 1} / ${guideSteps.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ArtisticSage,
                        fontWeight = FontWeight.Bold,
                    ),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("first_run_guide_skip_button"),
                    ) {
                        Text(text = "건너뛰기", color = ArtisticSage)
                    }
                    Button(
                        onClick = {
                            if (isLast) {
                                onComplete()
                            } else {
                                stepIndex++
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("first_run_guide_next_button"),
                    ) {
                        Text(
                            text = if (isLast) "시작하기" else "다음",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
