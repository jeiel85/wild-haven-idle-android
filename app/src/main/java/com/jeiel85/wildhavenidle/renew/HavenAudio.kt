package com.jeiel85.wildhavenidle.renew

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.jeiel85.wildhavenidle.R
import kotlin.random.Random

enum class Sfx(val res: Int) {
    LIGHT(R.raw.wh_light), GOLD(R.raw.wh_gold), FLUTTER(R.raw.wh_flutter), BUILD(R.raw.wh_build),
    MILESTONE(R.raw.wh_milestone), TAP(R.raw.wh_tap), SUPPORT(R.raw.wh_support), JOIN(R.raw.wh_join),
    RELEASE(R.raw.wh_release), TRACE(R.raw.wh_trace), AWAY(R.raw.wh_away),
    BREEZE(R.raw.wh_breeze), SHUTTER(R.raw.wh_shutter),
}

/** 효과음·음악·진동과 그 스위치. 미리보기와 시험에서는 null. */
val LocalAudio = staticCompositionLocalOf<HavenAudio?> { null }

class HavenAudio(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(14).setAudioAttributes(attributes).build()
    private val ids = Sfx.entries.associateWith { pool.load(context, it.res, 1) }
    private val lastPlayed = HashMap<Sfx, Long>()

    private var player: MediaPlayer? = null
    /** 골짜기에서 늘 들리는 셋: 물소리, 낮의 새, 밤의 풀벌레. 눈이 머무는 곳과 때에 따라 크기가 달라진다. */
    private val nature = arrayOfNulls<MediaPlayer>(3)
    private val loud = FloatArray(3)
    private var foreground = false

    private var soundState by mutableStateOf(prefs.getBoolean("sound", true))
    private var musicState by mutableStateOf(prefs.getBoolean("music", true))
    private var hapticState by mutableStateOf(prefs.getBoolean("haptics", true))
    private var natureState by mutableStateOf(prefs.getBoolean("nature", true))

    var soundOn: Boolean
        get() = soundState
        set(value) { soundState = value; prefs.edit().putBoolean("sound", value).apply() }
    var musicOn: Boolean
        get() = musicState
        set(value) { musicState = value; prefs.edit().putBoolean("music", value).apply(); refreshMusic() }
    var natureOn: Boolean
        get() = natureState
        set(value) { natureState = value; prefs.edit().putBoolean("nature", value).apply(); refreshNature() }
    var hapticsOn: Boolean
        get() = hapticState
        set(value) { hapticState = value; prefs.edit().putBoolean("haptics", value).apply() }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 0.96f + Random.nextFloat() * 0.08f) {
        if (!soundOn || !foreground) return
        // 같은 소리가 몇 프레임 안에 겹치면 크고 거칠기만 하다.
        val now = System.currentTimeMillis()
        if (now - (lastPlayed[sfx] ?: 0L) < 45L) return
        lastPlayed[sfx] = now
        pool.play(ids.getValue(sfx), volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun buzz(view: View, strong: Boolean = false) {
        if (hapticsOn) view.performHapticFeedback(if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun setForeground(value: Boolean) {
        foreground = value
        if (!value) pool.autoPause() else pool.autoResume()
        refreshMusic()
        refreshNature()
    }

    /** 물가에 얼마나 가까운지[water], 밤이 얼마나 깊은지[night], 땅이 얼마나 살아났는지[life]에 맞춘다. 자주 불러도 된다. */
    fun listen(water: Float, night: Float, life: Float) {
        val want = floatArrayOf(0.55f * water, 0.75f * (1 - night) * life, 0.8f * night * (0.4f + 0.6f * life))
        for (i in want.indices) { loud[i] += (want[i] - loud[i]) * 0.12f; nature[i]?.setVolume(loud[i], loud[i]) }
    }

    private fun refreshNature() {
        for (i in nature.indices) {
            if (!natureOn || !foreground) { nature[i]?.takeIf { it.isPlaying }?.pause(); continue }
            val p = nature[i] ?: MediaPlayer.create(context, NATURE[i], attributes, 0)?.apply { isLooping = true; setVolume(loud[i], loud[i]) } ?: continue
            nature[i] = p; p.start()
        }
    }

    private fun refreshMusic() {
        if (!musicOn || !foreground) {
            player?.takeIf { it.isPlaying }?.pause()
            return
        }
        val p = player ?: MediaPlayer.create(context, R.raw.wh_music, attributes, 0)?.apply {
            isLooping = true
            setVolume(0.34f, 0.34f)
        } ?: return
        player = p
        p.start()
    }

    private fun stopPlayer() {
        player?.release()
        player = null
        for (i in nature.indices) { nature[i]?.release(); nature[i] = null }
    }

    fun release() {
        stopPlayer()
        pool.release()
    }

    private companion object { val NATURE = intArrayOf(R.raw.wh_water, R.raw.wh_day, R.raw.wh_night) }
}
