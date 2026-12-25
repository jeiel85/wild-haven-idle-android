package com.jeiel85.wildhavenidle.renew

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.jeiel85.wildhavenidle.BuildConfig
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.core.time.SystemTimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateDataStore
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.balance.BalanceCalculator
import com.jeiel85.wildhavenidle.domain.dailybonus.DailyBonusRules
import com.jeiel85.wildhavenidle.domain.definitions.AnimalDefinitions
import com.jeiel85.wildhavenidle.presentation.components.AnimalIllustration
import com.jeiel85.wildhavenidle.renew.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.util.Log
import java.io.IOException
import java.util.Locale

// Data Models representing the "Observation & Sanctuary Restore" philosophy
data class WildlifeSubject(
    val id: String,
    val name: String,
    val englishName: String,
    val rescueStory: String,
    val currentRecovery: Int, // Out of 100
    val maxRecovery: Int = 100,
    /** 이 동물이 현재 회복 단계에서 더하는 초당 보호 포인트. `BalanceCalculator.calculateAnimalSupportBonus`. */
    val observationYield: Double,
    val currentStage: RecoveryStage,
    val discoverCost: Long,
    val isDiscovered: Boolean = false,
    /** 실제 도메인에서 계산된 다음 회복 지원 비용. `BalanceCalculator.calculateRecoverySupportCost`. */
    val supportCost: Long = 0L,
    /** 도감 번호(1부터). `AnimalDefinitions.mvpAnimals`에서의 위치. */
    val observationNumber: Int = 0,
    /** 미발견 동물의 자동 unlock 조건 안내 텍스트(한국어). 잠긴 카드에서만 사용. */
    val unlockHint: String = "",
)

enum class RecoveryStage(val label: String, val color: Color) {
    RESCUED("긴급 구조됨", Color(0xFFE57373)),
    REHABILITATING("보호소 회복 중", Color(0xFFC5A059)),
    READY_TO_RETURN("자연 복귀 대기", Color(0xFF6B8E23)),
    RETURNED_TO_WILD("야생 복귀 완료", Color(0xFF4A6B53))
}

data class ShelterRestoration(
    val id: String,
    val name: String,
    val currentLevel: Int,
    val baseCost: Long,
    val costMultiplier: Double = 1.35,
    val rateAddition: Double, // added points/sec per level
    val description: String,
    val icon: ImageVector
)

// Active Screen States in the cozy nature-inspired app dashboard
enum class Screen(val title: String, val icon: ImageVector) {
    SANCTUARY("보호구역", Icons.Default.Terrain),
    ANIMALS("관찰 기록", Icons.Default.Favorite),
    RESTORE("서식지 환경", Icons.Default.FilterHdr),
    EXPLORE("도감", Icons.Default.Book),
    SETTINGS("설정", Icons.Default.Settings)
}

// Game State Management through MVVM ViewModel — v0.6.1부터 기존 도메인(GameRepository)과 연결
class WildHavenViewModel(
    private val gameRepository: GameRepository,
) : ViewModel() {

    val points: StateFlow<Double> = gameRepository.gameState
        .map { it.carePoint }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0.0)

    val pointsPerSec: StateFlow<Double> = gameRepository.gameState
        .map { state ->
            BalanceCalculator.calculateTotalProductionPerSecond(
                sanctuaryLevel = state.sanctuaryLevel,
                protectedAnimals = state.protectedAnimals,
                definitions = AnimalDefinitions.mvpAnimals,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0.0)

    val wildlifeList: StateFlow<List<WildlifeSubject>> = gameRepository.gameState
        .map { DomainMapping.buildWildlifeList(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val restorations: StateFlow<List<ShelterRestoration>> = gameRepository.gameState
        .map { DomainMapping.buildRestorations(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val dailyBonusEligible: StateFlow<Boolean> = gameRepository.gameState
        .map { state ->
            DailyBonusRules.isEligible(
                lastClaimedAtMillis = state.lastDailyBonusClaimedAtMillis,
                nowMillis = System.currentTimeMillis(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), false)

    val dailyBonusReward: StateFlow<Long> = pointsPerSec
        .map { DailyBonusRules.computeReward(it).toLong() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DailyBonusRules.MIN_BONUS_POINTS.toLong())

    /** 첫 실행 안내를 아직 끝내지 않았는지. 저장 데이터를 읽기 전에는 false라 안내가 깜빡이지 않는다. */
    val showFirstRunGuide: StateFlow<Boolean> = gameRepository.gameState
        .map { !it.onboardingCompleted }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), false)

    private val _offlineRewardPoints = MutableStateFlow(0L)
    val offlineRewardPoints: StateFlow<Long> = _offlineRewardPoints.asStateFlow()

    private val _showOfflineReward = MutableStateFlow(false)
    val showOfflineReward: StateFlow<Boolean> = _showOfflineReward.asStateFlow()

    /**
     * 저장 데이터 읽기·쓰기 I/O 오류는 이번 동작만 건너뛴다(저장 데이터는 덮어쓰지 않음).
     * 패시브 틱은 다음 초에 다시 시도되고, 사용자 동작은 다시 누르면 된다.
     */
    private suspend fun <T> runGameAction(name: String, action: suspend () -> T): T? =
        try {
            action()
        } catch (error: IOException) {
            Log.w("WildHavenViewModel", "Skipped $name: game state I/O failed", error)
            null
        }

    /**
     * 화면이 보이는 동안 도는 루프. `MainActivity`가 STARTED 상태에서만 실행하고, 화면이 가려지면 취소한다.
     * 다시 보일 때마다 떠나 있던 시간을 먼저 정산한 뒤 1초 틱을 잇는다. 백그라운드에서는 틱이 돌지 않으므로
     * 프로세스가 멈췄다 살아나도 그 사이 생산분은 정산으로 들어온다.
     */
    suspend fun runWhileVisible() {
        settleAwayTime()
        runPassiveTick()
    }

    private suspend fun settleAwayTime() {
        val settlement = runGameAction("offline reward") { gameRepository.settleOfflineReward() } ?: return
        if (!settlement.shouldAnnounce) return

        // 팝업을 닫지 않은 채 다시 떠났다 돌아오면 합쳐서 보여 준다.
        val pending = if (_showOfflineReward.value) _offlineRewardPoints.value else 0L
        _offlineRewardPoints.value = pending + settlement.reward.toLong()
        _showOfflineReward.value = true
    }

    /** 1초마다 도메인의 carePoint에 현재 생산량을 더하는 패시브 틱. */
    private suspend fun runPassiveTick() {
        while (true) {
            delay(1000)
            val rate = pointsPerSec.value
            if (rate > 0.0) {
                runGameAction("passive tick") { gameRepository.addCarePoint(rate) }
            }
        }
    }

    fun claimOfflineReward() {
        // 보상 자체는 화면이 보일 때의 정산(settleAwayTime)에서 이미 carePoint에 추가됨.
        // UI 입장에선 팝업만 닫으면 됨.
        _showOfflineReward.value = false
    }

    fun closeOfflineRewardOnly() {
        _showOfflineReward.value = false
    }

    fun supportRehabilitation(animalId: String) {
        viewModelScope.launch {
            runGameAction("supportAnimalRecovery") { gameRepository.supportAnimalRecovery(animalId) }
        }
    }

    fun returnToWild(animalId: String) {
        viewModelScope.launch {
            runGameAction("returnToWild") { gameRepository.returnToWild(animalId) }
        }
    }

    fun completeFirstRunGuide() {
        viewModelScope.launch {
            runGameAction("markOnboardingCompleted") { gameRepository.markOnboardingCompleted() }
        }
    }

    fun resetData() {
        viewModelScope.launch {
            runGameAction("resetData") { gameRepository.resetData() } ?: return@launch
            _showOfflineReward.value = false
        }
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            runGameAction("claimDailyBonus") { gameRepository.claimDailyBonus() }
        }
    }

    fun purchaseRestoration(upgradeId: String) {
        if (!DomainMapping.isRestorationEnabled(upgradeId)) return
        viewModelScope.launch {
            runGameAction("upgradeSanctuary") { gameRepository.upgradeSanctuary() }
        }
    }

    fun getRestorationCost(upgrade: ShelterRestoration): Long {
        return if (DomainMapping.isRestorationEnabled(upgrade.id)) {
            upgrade.baseCost
        } else {
            Long.MAX_VALUE
        }
    }
}

class WildHavenViewModelFactory(
    private val gameRepository: GameRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WildHavenViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return WildHavenViewModel(gameRepository) as T
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 화면 배색이 밝은 색 고정이라(ui/theme/Theme.kt) 시스템 다크 모드에서도 시스템 바 아이콘을 어둡게 둔다.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )

        val timeProvider = SystemTimeProvider
        val gameRepository = GameRepository(
            localDataStore = GameStateDataStore(
                context = this,
                defaultNowMillis = timeProvider::nowMillis,
            ),
            timeProvider = timeProvider,
        )
        val gameViewModel = ViewModelProvider(
            this,
            WildHavenViewModelFactory(gameRepository),
        )[WildHavenViewModel::class.java]

        // 화면이 보이는 동안에만 정산·틱 루프를 돌린다. 가려지면 취소되고, 다시 보이면 떠나 있던 시간부터 정산한다.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                gameViewModel.runWhileVisible()
            }
        }

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainGameLayout(viewModel = gameViewModel)
                }
            }
        }
    }
}

@Composable
fun MainGameLayout(viewModel: WildHavenViewModel) {
    val points by viewModel.points.collectAsStateWithLifecycle()
    val pointsPerSec by viewModel.pointsPerSec.collectAsStateWithLifecycle()
    val showOfflineReward by viewModel.showOfflineReward.collectAsStateWithLifecycle()
    val offlineRewardPoints by viewModel.offlineRewardPoints.collectAsStateWithLifecycle()
    val showFirstRunGuide by viewModel.showFirstRunGuide.collectAsStateWithLifecycle()

    // 화면 회전 등으로 Activity가 다시 만들어져도 보던 탭을 유지한다.
    var currentScreen by rememberSaveable { mutableStateOf(Screen.SANCTUARY) }

    Scaffold(
        topBar = {
            HeaderDashboard(
                points = points,
                pointsPerSec = pointsPerSec
            )
        },
        bottomBar = {
            BottomNavigationTabBar(
                currentScreen = currentScreen,
                onScreenSelected = { currentScreen = it }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    )
                )
        ) {
            // Screen transition animation container
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                },
                label = "ScreenTransition"
            ) { targetScreen ->
                when (targetScreen) {
                    Screen.SANCTUARY -> SanctuaryDashboardScreen(viewModel)
                    Screen.ANIMALS -> AnimalRecoveryScreen(viewModel)
                    Screen.RESTORE -> HabitatRestorationScreen(viewModel)
                    Screen.EXPLORE -> JournalEncyclopediaScreen(viewModel)
                    Screen.SETTINGS -> SanctuarySettingsScreen(viewModel)
                }
            }

            if (showFirstRunGuide) {
                FirstRunGuide(onComplete = { viewModel.completeFirstRunGuide() })
            } else if (showOfflineReward) {
                OfflineRewardPopup(
                    rewardPoints = offlineRewardPoints,
                    onClaim = { viewModel.claimOfflineReward() },
                    onDismiss = { viewModel.closeOfflineRewardOnly() }
                )
            }
        }
    }
}

// Global visual header highlighting Sanctuary details and observation metrics
@Composable
fun HeaderDashboard(
    points: Double,
    pointsPerSec: Double
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp), clip = false),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.85f)
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "보호구역 현황",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ArtisticSage,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Wild Haven",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = ArtisticOlive,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.testTag("protection_points_dashboard")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "🍃",
                        style = TextStyle(fontSize = 18.sp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.US, "%,.0f", points),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = ArtisticOlive
                        )
                    )
                }
                Text(
                    text = String.format(Locale.getDefault(), "+%.1f / 초당", pointsPerSec),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = ArtisticSage,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

// Navigation Tab Bar complying strictly with bottom margins and notch/bars
@Composable
fun BottomNavigationTabBar(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit
) {
    NavigationBar(
        modifier = Modifier.navigationBarsPadding(),
        containerColor = Color.White.copy(alpha = 0.9f),
        tonalElevation = 8.dp
    ) {
        Screen.values().forEach { screen ->
            val isSelected = currentScreen == screen
            NavigationBarItem(
                selected = isSelected,
                onClick = { onScreenSelected(screen) },
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = if (isSelected) ArtisticOlive else ArtisticCharcoal.copy(alpha = 0.5f)
                    )
                },
                label = {
                    Text(
                        text = screen.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) ArtisticOlive else ArtisticCharcoal.copy(alpha = 0.6f)
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = ArtisticSage.copy(alpha = 0.2f)
                ),
                modifier = Modifier.testTag("nav_tab_${screen.name.lowercase(Locale.US)}")
            )
        }
    }
}

// SCREEN 1: THE HOME SANCTUARY OBSERVATION SCREEN
@Composable
fun SanctuaryDashboardScreen(viewModel: WildHavenViewModel) {
    val wildlifeList by viewModel.wildlifeList.collectAsStateWithLifecycle()
    val dailyBonusEligible by viewModel.dailyBonusEligible.collectAsStateWithLifecycle()
    val dailyBonusReward by viewModel.dailyBonusReward.collectAsStateWithLifecycle()
    val activeUnderCareCount = wildlifeList.count { it.isDiscovered && it.currentStage != RecoveryStage.RETURNED_TO_WILD }
    val returnedCount = wildlifeList.count { it.currentStage == RecoveryStage.RETURNED_TO_WILD }

    val heroAnimal = DomainMapping.showcaseAnimal(wildlifeList)

    if (heroAnimal == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ArtisticOlive)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // High Artistic Showcase Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 12.dp, shape = RoundedCornerShape(32.dp), clip = false)
                .background(Color.White, shape = RoundedCornerShape(32.dp))
                .border(2.dp, Color.White, shape = RoundedCornerShape(32.dp))
                .padding(24.dp)
        ) {
            // 도감 번호 배지
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(100.dp))
                    .background(ArtisticIvory)
                    .border(1.dp, ArtisticSage.copy(alpha = 0.3f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (heroAnimal.isDiscovered) {
                        "관찰 기록 %03d".format(heroAnimal.observationNumber)
                    } else {
                        "관찰 기록 🔒"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ArtisticSage,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 16.0.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Outer circle container
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .clip(CircleShape)
                        .background(ArtisticEarthySand)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8E4DC)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimalIllustration(
                            animalId = heroAnimal.id,
                            size = 136.dp,
                        )
                    }

                    // Absolute badge on bottom curve
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (4).dp)
                            .shadow(2.dp, RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, ArtisticSage.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = heroAnimal.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = ArtisticOlive,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Recovery percentage bar using warm gradients
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "회복 여정",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                    Text(
                        text = "${heroAnimal.currentRecovery}%",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = ArtisticOlive
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Smooth Gradient matching from sage to olive
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF0F0F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(heroAnimal.currentRecovery / 100f)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ArtisticSage, ArtisticOlive)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "\"${heroAnimal.rescueStory}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = ArtisticCharcoal.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily protection bonus card — 자격 있을 때만 노출. 1일 1회 로컬 자정 경계 기준.
        if (dailyBonusEligible) {
            DailyBonusCard(
                rewardPoints = dailyBonusReward,
                onClaim = { viewModel.claimDailyBonus() },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // State summary dashboards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatusSimpleCard(
                title = "구조 지원 야생동물",
                stat = "${activeUnderCareCount}마리",
                supportingText = "따뜻한 치유 연구 중",
                color = ArtisticEarthySand,
                modifier = Modifier.weight(1f)
            )

            StatusSimpleCard(
                title = "자연 복귀 완료",
                stat = "${returnedCount}마리",
                supportingText = "숲의 수호자로 회귀",
                color = ArtisticSage.copy(alpha = 0.15f),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Guided Advice Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🍃", style = TextStyle(fontSize = 18.sp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "오늘의 자연 수호 일지",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticOlive
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "동물이 위협을 느끼지 않도록 관찰거리를 차분히 유지하며 서식지 환경 복원에 보호 포인트를 집중해 보세요. 맑은 여울터와 밀집 덤불숲이 갖춰질수록 야생동물들의 자립 성향이 한층 솟아납니다.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = ArtisticCharcoal.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                )
            }
        }
    }
}

// 일일 보호 활동 보상 카드 — DailyBonusRules.isEligible == true일 때만 노출.
@Composable
fun DailyBonusCard(
    rewardPoints: Long,
    onClaim: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_bonus_card")
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), clip = false),
        colors = CardDefaults.cardColors(containerColor = ArtisticEarthySand),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ArtisticSage.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🌱", style = TextStyle(fontSize = 20.sp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "오늘의 보호 활동 보상",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticOlive,
                        ),
                    )
                    Text(
                        text = "🐾 +$rewardPoints",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = ArtisticSage,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }

            Button(
                onClick = onClaim,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArtisticOlive,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .testTag("daily_bonus_claim_button")
                    .height(40.dp),
            ) {
                Text(
                    text = "받기",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.5.sp,
                    ),
                )
            }
        }
    }
}

// SCREEN 2: ANIMAL RECOVERY (OBSERVATION CARDS) SCREEN
@Composable
fun AnimalRecoveryScreen(viewModel: WildHavenViewModel) {
    val wildlifeList by viewModel.wildlifeList.collectAsStateWithLifecycle()
    val points by viewModel.points.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "치유 및 복귀 관리 일지",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "구조된 동물들의 회복은 순수한 돌봄과 조용한 시간을 통해 성취됩니다.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Display active and unlocked animals
        val discoveredAnimals = wildlifeList.filter { it.isDiscovered }
        items(discoveredAnimals, key = { it.id }) { animal ->
            AnimalRehabCard(
                animal = animal,
                canAffordCare = points >= animal.supportCost,
                onSupportClick = { viewModel.supportRehabilitation(animal.id) },
                onReturnClick = { viewModel.returnToWild(animal.id) },
            )
        }

        // Locked animals section showing targets gracefully
        val lockedAnimals = wildlifeList.filter { !it.isDiscovered }
        if (lockedAnimals.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "주변 숲에서 발견된 흔적",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            items(lockedAnimals, key = { it.id }) { animal ->
                LockedAnimalDiscoveryCard(animal = animal)
            }
        }
    }
}

@Composable
fun AnimalRehabCard(
    animal: WildlifeSubject,
    canAffordCare: Boolean,
    onSupportClick: () -> Unit,
    onReturnClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("animal_card_${animal.id}")
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(28.dp), clip = false),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header: Name / Stage tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimalIllustration(
                        animalId = animal.id,
                        modifier = Modifier.clip(CircleShape),
                        size = 44.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = animal.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ArtisticCharcoal
                            )
                        )
                        Text(
                            text = animal.englishName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ArtisticSage,
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                // Stage Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(animal.currentStage.color.copy(alpha = 0.12f))
                        .border(1.dp, animal.currentStage.color.copy(alpha = 0.25f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = animal.currentStage.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = animal.currentStage.color,
                            fontSize = 9.sp,
                            letterSpacing = 0.2.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Short Narrative
            Text(
                text = animal.rescueStory,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = ArtisticCharcoal.copy(alpha = 0.85f),
                    lineHeight = 20.sp
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Progress Bar representing calm recovery rather than leveling
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "치유 및 자생 적응도",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )
                    Text(
                        text = "${animal.currentRecovery}%",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticOlive
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animal.currentRecovery / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = ArtisticOlive,
                    trackColor = ArtisticSage.copy(alpha = 0.2f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            val yieldText = String.format(Locale.getDefault(), "초당 +%.1f 보호 수치 회복", animal.observationYield)
            val yieldStyle = MaterialTheme.typography.labelSmall.copy(
                color = ArtisticSage,
                fontWeight = FontWeight.Medium
            )

            if (animal.currentStage != RecoveryStage.RETURNED_TO_WILD) {
                // 회복을 마치면 같은 자리의 버튼이 야생 복귀로 바뀐다. 복귀에는 비용이 없다.
                val readyToReturn = animal.currentStage == RecoveryStage.READY_TO_RETURN
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = yieldText, style = yieldStyle)

                    Button(
                        onClick = if (readyToReturn) onReturnClick else onSupportClick,
                        enabled = readyToReturn || canAffordCare,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (readyToReturn) ArtisticOlive else ArtisticTerraCotta,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .testTag("support_button_${animal.id}")
                            .height(44.dp)
                    ) {
                        // 글자색은 버튼의 내용색을 따른다(포인트가 모자라 꺼진 상태에서는 흐리게 보임).
                        Text(
                            text = if (readyToReturn) {
                                "야생 복귀 동행 🍃"
                            } else {
                                "조용한 안식 제공 (🐾 ${animal.supportCost})"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            } else {
                Text(text = yieldText, style = yieldStyle)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ArtisticSage.copy(alpha = 0.15f))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Done,
                        contentDescription = null,
                        tint = ArtisticOlive,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "숲으로 완벽히 돌아갔지만, 여전히 보호구역을 따뜻하게 지켜줍니다.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticOlive,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun LockedAnimalDiscoveryCard(
    animal: WildlifeSubject,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ArtisticSage.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "미발견 동물",
                        tint = ArtisticSage,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "희미한 발자국과 온기",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticCharcoal.copy(alpha = 0.7f)
                        )
                    )
                    Text(
                        text = animal.unlockHint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 14.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArtisticEarthySand)
                    .border(1.dp, ArtisticSage.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "관찰 중",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtisticSage,
                        letterSpacing = 0.5.sp
                    )
                )
            }
        }
    }
}

// SCREEN 3: SANCTUARY RESTORATION / HABITAT SCREEN
@Composable
fun HabitatRestorationScreen(viewModel: WildHavenViewModel) {
    val restorations by viewModel.restorations.collectAsStateWithLifecycle()
    val points by viewModel.points.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.wh_habitat_forest_001),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "서식지 보호구역 환경 복원",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = ArtisticOlive
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "보호구역 전반의 환경을 회복하여, 기틀이 되는 생물 다양성을 안전하게 넓힙니다.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = ArtisticSage
                ),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // 실제로 정비할 수 있는 항목과 아직 준비 중인 항목을 나눠 그린다.
        val (available, planned) = restorations.partition { DomainMapping.isRestorationEnabled(it.id) }

        items(available, key = { it.id }) { restoration ->
            val cost = viewModel.getRestorationCost(restoration)
            val canAfford = points >= cost

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restore_card_${restoration.id}")
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(28.dp), clip = false),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ArtisticEarthySand),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = restoration.icon,
                                    contentDescription = null,
                                    tint = ArtisticOlive,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = restoration.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ArtisticCharcoal
                                    )
                                )
                                Text(
                                    text = "복원 진척도: 레벨 ${restoration.currentLevel}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = ArtisticSage,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.purchaseRestoration(restoration.id) },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArtisticOlive,
                                contentColor = Color.White,
                                disabledContainerColor = ArtisticCharcoal.copy(alpha = 0.08f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .testTag("upgrade_button_${restoration.id}")
                                .height(40.dp)
                        ) {
                            Text(
                                text = "🐾 $cost",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (canAfford) Color.White else ArtisticCharcoal.copy(alpha = 0.3f),
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = restoration.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = ArtisticCharcoal.copy(alpha = 0.8f),
                            lineHeight = 18.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArtisticIvory)
                            .border(1.dp, ArtisticSage.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "현재 추가 회복 기여",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ArtisticSage,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "초당 +%.1f 보호 수치", restoration.currentLevel * restoration.rateAddition),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = ArtisticOlive
                            )
                        )
                    }
                }
            }
        }

        items(planned, key = { it.id }) { restoration ->
            PlannedRestorationCard(restoration)
        }
    }
}

/**
 * 아직 구현되지 않은 복원 항목. 누를 수 있는 것처럼 보이지 않게 버튼·레벨·기여량 없이
 * 이름과 "준비 중" 글자만 흐리게 보여 준다.
 */
@Composable
fun PlannedRestorationCard(restoration: ShelterRestoration) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("restore_card_${restoration.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ArtisticCharcoal.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = restoration.icon,
                    contentDescription = null,
                    tint = ArtisticCharcoal.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = restoration.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtisticCharcoal.copy(alpha = 0.45f)
                    )
                )
                Text(
                    text = restoration.description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ArtisticSage.copy(alpha = 0.8f)
                    )
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "준비 중",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = ArtisticCharcoal.copy(alpha = 0.4f)
                )
            )
        }
    }
}

// SCREEN 4: JOURNAL & ENCYCLOPEDIA SCREEN (RECORD OF OBSERVATION)
@Composable
fun JournalEncyclopediaScreen(viewModel: WildHavenViewModel) {
    val wildlifeList by viewModel.wildlifeList.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "야생 관찰 연구 노트",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = ArtisticOlive
            ),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "도감은 동물을 가두는 감옥이 아니라, 우리 숲을 채운 따뜻한 인연들의 목격 기록입니다.",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = ArtisticSage
            ),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(wildlifeList, key = { it.id }) { animal ->
                JournalRecordCard(animal)
            }
        }
    }
}

@Composable
fun JournalRecordCard(animal: WildlifeSubject) {
    val isRevealed = animal.isDiscovered || animal.currentStage == RecoveryStage.RETURNED_TO_WILD

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
        colors = CardDefaults.cardColors(
            containerColor = if (isRevealed) Color.White else Color.White.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, ArtisticSage.copy(alpha = if (isRevealed) 0.25f else 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRevealed) {
                AnimalIllustration(
                    animalId = animal.id,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)),
                    size = 54.dp,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ArtisticCharcoal.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = ArtisticCharcoal.copy(alpha = 0.3f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (isRevealed) {
                    Text(
                        text = animal.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticCharcoal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = animal.englishName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontSize = 10.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (animal.currentStage == RecoveryStage.RETURNED_TO_WILD) "완전히 자립하여 건강하게 자연 복귀 완료 🍃" else "현재 보호소 안에서 기력 치유 진행 중",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (animal.currentStage == RecoveryStage.RETURNED_TO_WILD) ArtisticOlive else ArtisticTerraCotta,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    )
                } else {
                    Text(
                        text = "고요한 미발견 숲의 수호자",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticCharcoal.copy(alpha = 0.4f)
                        )
                    )
                    Text(
                        text = "보호구역을 더 정돈하면 흔적을 마주할 기회가 늘어납니다.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage.copy(alpha = 0.7f),
                            fontSize = 9.sp
                        )
                    )
                }
            }
        }
    }
}

// SCREEN 5: SOOTHING & CALM SETTINGS SCREEN
@Composable
fun SanctuarySettingsScreen(viewModel: WildHavenViewModel) {
    val scrollState = rememberScrollState()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("데이터를 초기화할까요?") },
            text = {
                Text("보호 포인트, 동물의 회복 단계, 보호구역 레벨이 모두 처음 상태로 돌아갑니다. 기록은 이 기기에만 저장되어 있어 지우면 되돌릴 수 없습니다.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetData()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("reset_data_confirm_button")
                ) {
                    Text("초기화", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("취소")
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "보호 환경 설정",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = ArtisticOlive
            ),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "평화로운 관리 방침",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = ArtisticOlive
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "이 게임은 야생동물들을 감금하고 지배하는 것이 아닙니다. 우리는 다친 자연의 일부를 안식하고, 그들이 원초적인 활력을 되찾아 무사히 그들의 본래 터전인 야생으로 귀환할 수 있도록 거드는 평화로운 동반자입니다.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = ArtisticCharcoal.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "보호 지침서 버전 정보",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticCharcoal
                        )
                    )
                    Text(
                        text = "와일드 헤이븐 아이들 v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), clip = false),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ArtisticSage.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "데이터 초기화",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ArtisticCharcoal
                        )
                    )
                    Text(
                        text = "모든 진행 상황을 지우고 처음부터 다시 시작합니다.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ArtisticSage,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("reset_data_button")
                ) {
                    Text(
                        text = "초기화",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

// COZY RECOVERY POPUP OVERLAY ON RETURN
@Composable
fun OfflineRewardPopup(
    rewardPoints: Long,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("offline_reward_popup"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = WarmIvory),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Radiant Soothing Icon
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SoftSageGreen.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "조용한 숲의 소식",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "당신이 없는 동안에도\n보호구역은 조용히 회복되고 있었습니다.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = CharcoalText,
                        lineHeight = 22.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Accumulation details box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WarmSand)
                        .padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "야생 보호 지지 세력 축적 포인트",
                            style = MaterialTheme.typography.labelSmall.copy(color = EarthBrown)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "🐾 +$rewardPoints",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = ForestGreen
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("claim_offline_reward_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "보호 활동 이어가기",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

// Minimal Simple Card helper inside screens
@Composable
fun StatusSimpleCard(
    title: String,
    stat: String,
    supportingText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stat,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            )
        }
    }
}
