package com.jeiel85.wildhavenidle.data.local

import com.jeiel85.wildhavenidle.data.model.GameState
import kotlinx.coroutines.flow.Flow

/**
 * 게임 상태 저장소. 실제 구현은 [GameStateDataStore]이고, 단위 테스트에서는 메모리 구현으로 바꿔 끼운다.
 */
interface GameStateStore {
    /** 화면 표시용 스트림. 일시적인 읽기 오류는 기본 상태로 대체될 수 있다. */
    val gameState: Flow<GameState>

    /**
     * 읽고-고치고-쓰기(read-modify-write)용 단건 읽기. 읽기 오류를 기본 상태로 바꾸지 않고 그대로 던진다.
     * 그래야 일시적인 I/O 오류로 받은 초기 상태가 실제 저장 데이터를 덮어쓰지 않는다.
     */
    suspend fun load(): GameState

    suspend fun save(gameState: GameState)
}
