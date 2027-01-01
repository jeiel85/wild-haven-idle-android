package com.jeiel85.wildhavenidle.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.haven.Expedition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val GAME_STATE_STORE_NAME = "game_state"
private const val LIST_SEPARATOR = "|"

private val Context.gameStatePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = GAME_STATE_STORE_NAME,
)

class GameStateDataStore(
    context: Context,
    private val defaultNowMillis: () -> Long,
) : GameStateStore {
    private val dataStore = context.applicationContext.gameStatePreferencesDataStore

    // 화면 표시용: 읽기 실패 시 기본 상태를 보여 주되, 이 값으로 저장하지는 않는다(저장 경로는 [load] 사용).
    override val gameState: Flow<GameState> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences ->
            preferences.toGameState(defaultNowMillis())
        }

    override suspend fun load(): GameState =
        dataStore.data.first().toGameState(defaultNowMillis())

    override suspend fun save(gameState: GameState) {
        dataStore.edit { preferences ->
            preferences[Keys.carePoint] = gameState.carePoint
            preferences[Keys.sanctuaryLevel] = gameState.sanctuaryLevel
            preferences[Keys.lastSavedAt] = gameState.lastSavedAt
            preferences[Keys.protectedAnimals] = ProtectedAnimalCodec.encode(gameState.protectedAnimals)
            preferences[Keys.discoveredAnimalIds] = gameState.discoveredAnimalIds.joinToString(LIST_SEPARATOR)
            preferences[Keys.unlockedHabitatIds] = gameState.unlockedHabitatIds.joinToString(LIST_SEPARATOR)
            preferences[Keys.onboardingCompleted] = gameState.onboardingCompleted
            preferences[Keys.facilities] = encodeCounts(gameState.facilities)
            preferences[Keys.traces] = encodeCounts(gameState.traces)
            preferences[Keys.expeditions] = encodeExpeditions(gameState.expeditions)
            // 0.8.0이 읽던 자리에는 첫 탐사를 남긴다.
            preferences[Keys.expedition] = encodeExpeditions(gameState.expeditions.take(1))
            preferences[Keys.sights] = gameState.sights.joinToString(LIST_SEPARATOR)
            preferences[Keys.families] = encodeCounts(gameState.families)
            preferences[Keys.valleySeen] = gameState.valleySeen
            preferences[Keys.goalIndex] = gameState.goalIndex
            preferences[Keys.lightsCollected] = gameState.lightsCollected
            val claimedAt = gameState.lastDailyBonusClaimedAtMillis
            if (claimedAt != null) {
                preferences[Keys.lastDailyBonusClaimedAt] = claimedAt
            } else {
                preferences.remove(Keys.lastDailyBonusClaimedAt)
            }
        }
    }

    private fun Preferences.toGameState(now: Long): GameState {
        if (!contains(Keys.lastSavedAt)) {
            return GameState.initial(now)
        }

        // 기존 사용자(저장 데이터는 있지만 온보딩 키가 없음)는 이미 게임에 익숙하므로
        // 온보딩을 다시 띄우지 않는다. 신규 키 도입 시 마이그레이션 기본값.
        val onboardingCompleted = this[Keys.onboardingCompleted] ?: true

        // 일일 보너스 키가 없는 기존 사용자는 한 번도 받은 적 없는 것으로 간주
        // → 다음 진입 시 자동으로 자격 부여. 사용자에게 혜택만 늘어나므로 안전.
        val lastDailyBonus = this[Keys.lastDailyBonusClaimedAt]

        return GameState(
            carePoint = this[Keys.carePoint] ?: 0.0,
            sanctuaryLevel = this[Keys.sanctuaryLevel] ?: 1,
            lastSavedAt = this[Keys.lastSavedAt] ?: now,
            protectedAnimals = ProtectedAnimalCodec.decode(this[Keys.protectedAnimals].orEmpty())
                .ifEmpty { GameState.initial(now).protectedAnimals },
            discoveredAnimalIds = decodeStringSet(this[Keys.discoveredAnimalIds]).ifEmpty { setOf("rabbit_001") },
            unlockedHabitatIds = decodeStringSet(this[Keys.unlockedHabitatIds]).ifEmpty { setOf("forest_001") },
            onboardingCompleted = onboardingCompleted,
            lastDailyBonusClaimedAtMillis = lastDailyBonus,
            facilities = decodeCounts(this[Keys.facilities]),
            traces = decodeCounts(this[Keys.traces]),
            // 0.8.0까지는 탐사가 하나뿐이었다. 새 자리가 없으면 그 하나를 이어받는다.
            expeditions = decodeExpeditions(this[Keys.expeditions] ?: this[Keys.expedition]),
            goalIndex = this[Keys.goalIndex] ?: 0,
            lightsCollected = this[Keys.lightsCollected] ?: 0L,
            sights = decodeStringSet(this[Keys.sights]),
            families = decodeCounts(this[Keys.families]),
            valleySeen = this[Keys.valleySeen] ?: false,
        )
    }

    private fun decodeStringSet(value: String?): Set<String> =
        value.orEmpty()
            .split(LIST_SEPARATOR)
            .filter { it.isNotBlank() }
            .toSet()

    private object Keys {
        val facilities = stringPreferencesKey("facilities")
        val traces = stringPreferencesKey("traces")
        val expedition = stringPreferencesKey("expedition")
        val expeditions = stringPreferencesKey("expeditions")
        val sights = stringPreferencesKey("sights")
        val families = stringPreferencesKey("families")
        val valleySeen = booleanPreferencesKey("valley_seen")
        val goalIndex = intPreferencesKey("goal_index")
        val lightsCollected = longPreferencesKey("lights_collected")
        val carePoint = doublePreferencesKey("care_point")
        val sanctuaryLevel = intPreferencesKey("sanctuary_level")
        val lastSavedAt = longPreferencesKey("last_saved_at")
        val protectedAnimals = stringPreferencesKey("protected_animals")
        val discoveredAnimalIds = stringPreferencesKey("discovered_animal_ids")
        val unlockedHabitatIds = stringPreferencesKey("unlocked_habitat_ids")
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val lastDailyBonusClaimedAt = longPreferencesKey("last_daily_bonus_claimed_at")
    }
}

/** `id:수` 를 `|` 로 이은 형식. 읽을 수 없는 항목은 건너뛴다. */
internal fun encodeCounts(counts: Map<String, Int>): String =
    counts.entries.joinToString(LIST_SEPARATOR) { "${it.key}:${it.value}" }

internal fun decodeCounts(value: String?): Map<String, Int> =
    value.orEmpty().split(LIST_SEPARATOR).mapNotNull { entry ->
        val count = entry.substringAfter(':', "").toIntOrNull() ?: return@mapNotNull null
        entry.substringBefore(':').takeIf { it.isNotBlank() && count > 0 }?.let { it to count }
    }.toMap()

internal fun encodeExpeditions(all: List<Expedition>): String =
    all.joinToString(LIST_SEPARATOR) { "${it.animalId}:${it.careful}:${it.endsAt}" }

internal fun decodeExpeditions(value: String?): List<Expedition> =
    value.orEmpty().split(LIST_SEPARATOR).mapNotNull(::decodeExpedition).distinctBy { it.animalId }

internal fun decodeExpedition(value: String?): Expedition? {
    val parts = value.orEmpty().split(':')
    val endsAt = parts.getOrNull(2)?.toLongOrNull() ?: return null
    return Expedition(parts[0], parts[1] == "true", endsAt)
}
