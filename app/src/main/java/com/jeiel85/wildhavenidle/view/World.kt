package com.jeiel85.wildhavenidle.view

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.jeiel85.wildhavenidle.R
import com.jeiel85.wildhavenidle.world.Act
import com.jeiel85.wildhavenidle.world.Glance
import com.jeiel85.wildhavenidle.world.Happening
import com.jeiel85.wildhavenidle.world.Outlook
import com.jeiel85.wildhavenidle.world.Reel
import java.io.File
import java.util.Calendar

/** 화면이 골짜기와 주고받는 것. 그리는 쪽은 [LiveWorld], 그릴 수 없는 기기와 시험에서는 [StillWorld]가 맡는다. */
interface World {
    /** 첫 장면이 나왔다. */
    val ready: Boolean
    /** 지금 보이는 것의 요약. 첫 장면 전에는 null. */
    val glance: Glance?
    /** 일어난 일을 받는 곳. 늘 주 스레드에서 부른다. */
    var tell: (Happening) -> Unit
    /** 화면 아래를 판이 덮은 정도(0~1). */
    var cover: Float
    /** 화면 오른쪽을 판이 덮은 몫. 가로로 눕힌 화면에서 쓴다. */
    var aside: Float
    /** 빛과 나비를 잠시 띄우지 않는다. */
    var calm: Boolean
    /** 판이 거의 다 덮어 천천히 그려도 되는 때. */
    var resting: Boolean

    fun sync(outlook: Outlook, sudden: Boolean)
    fun drag(dx: Float, dy: Float, x: Float, y: Float)
    fun release(vx: Float, vy: Float)
    fun tap(x: Float, y: Float)
    fun pinch(factor: Float)
    fun watch(id: String?)
    fun invite(id: String, act: Act)
    /** 골짜기의 [x]를 가운데로 옮긴다. */
    fun glide(x: Float)
    fun gust()
    fun play(reel: Reel, id: String = "")
    fun skip()
    /** 지금 장면을 사진으로 남긴다. 다 적으면 주 스레드에서 알린다. */
    fun snap(to: File, done: (Boolean) -> Unit)
    fun resume() {}
    fun pause() {}

    @Composable fun Picture(modifier: Modifier)
}

internal fun hourNow(): Float = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }

/**
 * 골짜기를 그릴 수 없는 기기에서 쓰는 한 장의 그림. 놀이는 모두 되고, 화면을 누르면 빛이 모인다.
 * 연출은 글만 잠깐 보여 준다.
 */
open class StillWorld(private val picture: Int = R.drawable.valley_still) : World {
    override var ready by mutableStateOf(true)
    override var glance by mutableStateOf<Glance?>(Glance(emptyList(), 0f, 9f, 0, null, 0f, null, null, 0f))
    override var tell: (Happening) -> Unit = {}
    override var cover = 0f; override var aside = 0f; override var calm = false; override var resting = false
    private var watched: String? = null; private var chain = 0; private var last = 0L; private var held = ""; private var doing = Act.STAND

    private fun show(reel: Reel?) { glance = Glance(emptyList(), 0f, 9f, 0, reel, 0f, watched, if (watched != null) doing else null, 0f) }
    override fun sync(outlook: Outlook, sudden: Boolean) {}
    override fun drag(dx: Float, dy: Float, x: Float, y: Float) {}
    override fun release(vx: Float, vy: Float) {}
    override fun tap(x: Float, y: Float) {
        val now = System.nanoTime(); if (now - last < 120_000_000L) return
        chain = if (now - last < 1_800_000_000L) chain + 1 else 1; last = now; tell(Happening.Swept(chain, false, x, y))
    }
    override fun pinch(factor: Float) {}
    override fun watch(id: String?) { watched = id; doing = Act.STAND; show(glance?.reel) }
    /** 움직임은 보여 주지 못해도 순간은 기록할 수 있게 한다. */
    override fun invite(id: String, act: Act) { if (id == watched) { doing = act; show(glance?.reel) } }
    override fun glide(x: Float) {}
    override fun gust() {}
    override fun play(reel: Reel, id: String) { held = id; show(reel); tell(Happening.Cue(reel, id, 20)) }
    override fun skip() { val r = glance?.reel ?: return; show(null); tell(Happening.Ended(r, held)) }
    override fun snap(to: File, done: (Boolean) -> Unit) = done(false)

    @Composable override fun Picture(modifier: Modifier) { Image(painterResource(picture), null, modifier, contentScale = ContentScale.Crop) }
}
