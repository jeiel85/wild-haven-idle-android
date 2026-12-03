package com.jeiel85.wildhavenidle.presentation.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.domain.usecase.BuildHomeUiStateUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

private const val TICK_MILLIS = 1_000L

class HomeViewModel(
    private val gameRepository: GameRepository,
    private val buildHomeUiState: BuildHomeUiStateUseCase = BuildHomeUiStateUseCase(),
) : ViewModel() {
    private val offlineReward = MutableStateFlow<Double?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        gameRepository.gameState,
        offlineReward,
    ) { gameState, reward ->
        buildHomeUiState(gameState, reward)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            val reward = runGameAction("offline reward") { gameRepository.applyOfflineRewardIfNeeded() } ?: 0.0
            if (reward > 0.0) {
                offlineReward.value = reward
            }

            while (true) {
                delay(TICK_MILLIS)
                runGameAction("passive tick") { gameRepository.addCarePoint(uiState.value.productionPerSecond) }
            }
        }
    }

    /** 저장 데이터 I/O 오류는 이번 동작만 건너뛴다(저장 데이터는 덮어쓰지 않음). */
    private suspend fun <T> runGameAction(name: String, action: suspend () -> T): T? =
        try {
            action()
        } catch (error: IOException) {
            Log.w("HomeViewModel", "Skipped $name: game state I/O failed", error)
            null
        }

    fun clearOfflineReward() {
        offlineReward.value = null
    }

    fun upgradeSanctuary() {
        viewModelScope.launch {
            runGameAction("upgradeSanctuary") { gameRepository.upgradeSanctuary() }
        }
    }

    fun supportRecovery(animalId: String) {
        viewModelScope.launch {
            runGameAction("supportAnimalRecovery") { gameRepository.supportAnimalRecovery(animalId) }
        }
    }

    fun tapSanctuary(): Double {
        val reward = uiState.value.tapReward
        viewModelScope.launch {
            runGameAction("tap") { gameRepository.addCarePoint(reward) }
        }
        return reward
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            runGameAction("markOnboardingCompleted") { gameRepository.markOnboardingCompleted() }
        }
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            runGameAction("claimDailyBonus") { gameRepository.claimDailyBonus() }
        }
    }
}
