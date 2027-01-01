package com.jeiel85.wildhavenidle.view

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import com.jeiel85.wildhavenidle.world.Act
import com.jeiel85.wildhavenidle.world.Gl
import com.jeiel85.wildhavenidle.world.Glance
import com.jeiel85.wildhavenidle.world.Happening
import com.jeiel85.wildhavenidle.world.Outlook
import com.jeiel85.wildhavenidle.world.Reel
import com.jeiel85.wildhavenidle.world.Source
import com.jeiel85.wildhavenidle.world.Valley
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.thread
import kotlin.math.min

/**
 * 실제로 움직이는 골짜기. 셈과 그리기는 모두 그리는 스레드에서 하고, 화면 쪽에는 한 장마다 [glance]만 건넨다.
 * [broken]은 이 기기에서 그릴 수 없다는 것을 알게 됐을 때 주 스레드에서 한 번 부른다.
 */
class LiveWorld(private val app: Context, private val kept: SharedPreferences, private val broken: () -> Unit) : World, GLSurfaceView.Renderer, Choreographer.FrameCallback {
    override var ready by mutableStateOf(false); private set
    override var glance by mutableStateOf<Glance?>(null); private set
    override var tell: (Happening) -> Unit = {}
    @Volatile override var cover = 0f
    @Volatile override var aside = 0f
    @Volatile override var calm = false
    @Volatile override var resting = false

    private val main = Handler(Looper.getMainLooper())
    private val orders = ConcurrentLinkedQueue<(Valley) -> Unit>()
    private val told = ConcurrentLinkedQueue<Happening>(); @Volatile private var newest: Glance? = null; private val posted = AtomicBoolean(false)
    @Volatile private var outlook: Outlook? = null
    private var view: GLSurfaceView? = null; private var visible = false; private var asked = 0L
    /** 마지막으로 손을 댄 때. 한참 두면 천천히 그려 전지를 아낀다. */
    @Volatile private var touched = System.nanoTime()

    // 아래는 그리는 스레드에서만 만진다.
    private var gl: DeviceGl? = null; private var valley: Valley? = null; private val pace = Pace(kept.getInt(KEY, Pace.NEW))
    private var width = 0; private var height = 0; private var before = 0L; private var hour = -1f; private var dead = false
    /** 지금 도는 연출과 지켜보는 동물. 그림판을 잃고 골짜기를 새로 지으면 이것부터 되돌린다. 그러지 않으면 화면은 끝나지 않는 연출을 기다린다. */
    private var reel: Pair<Reel, String>? = null; private var watched: String? = null

    private val source = Source { name ->
        app.assets.open("world/$name").use { s -> val a = s.readBytes(); Gl.bytes(a.size).put(a).also { it.flip() } as ByteBuffer }
    }

    private fun order(o: (Valley) -> Unit) { orders += o; touched = System.nanoTime() }
    override fun sync(outlook: Outlook, sudden: Boolean) { this.outlook = outlook; orders += { it.sync(outlook, sudden) } }
    override fun drag(dx: Float, dy: Float, x: Float, y: Float) = order { it.drag(dx, dy, x, y) }
    override fun release(vx: Float, vy: Float) = order { it.lens.release(vx, vy) }
    override fun tap(x: Float, y: Float) = order { it.tap(x, y) }
    override fun pinch(factor: Float) = order { it.lens.pinch(factor) }
    override fun watch(id: String?) = order { watched = id; it.watch(id) }
    override fun invite(id: String, act: Act) = order { it.invite(id, act) }
    override fun glide(x: Float) = order { it.lens.glide(x) }
    override fun gust() = order { it.gust(it.lens.x, 0f, 1.5f) }
    override fun play(reel: Reel, id: String) = order { this.reel = reel to id; it.play(reel, id) }
    override fun skip() = order { it.skip() }

    override fun resume() { visible = true; view?.onResume(); Choreographer.getInstance().run { removeFrameCallback(this@LiveWorld); postFrameCallback(this@LiveWorld) } }
    override fun pause() { visible = false; Choreographer.getInstance().removeFrameCallback(this); view?.onPause() }

    /** 화면이 실제로 바뀌는 간격과, 기기가 뜨거운지. */
    @Volatile private var beat = 16_666_667L; private var last = 0L
    private val power = app.getSystemService(PowerManager::class.java); @Volatile private var hot = false; private var felt = 0L

    private fun interval(): Long {
        val quiet = hot || System.nanoTime() - touched > QUIET_AFTER
        return if (pace.crawling) 1_000_000_000L / Pace.CRAWL else if (resting) 1_000_000_000L / 15 else if (quiet) 1_000_000_000L / 30 else 1_000_000_000L / 60
    }
    override fun doFrame(now: Long) {
        if (!visible) return
        val d = now - last; last = now; if (d in 4_000_000L..40_000_000L) beat = min(d, beat + beat / 200)
        // 뜨거워지면 덜 자주 그려 식힌다.
        if (Build.VERSION.SDK_INT >= 29 && now - felt > 5_000_000_000L) { felt = now; hot = power.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE }
        if (now - asked > interval() - EARLY) { asked = now; view?.requestRender() }
        Choreographer.getInstance().postFrameCallback(this)
    }

    @Composable override fun Picture(modifier: Modifier) {
        AndroidView({ c ->
            GLSurfaceView(c).also { v ->
                v.setEGLContextClientVersion(3); v.setEGLConfigChooser(8, 8, 8, 0, 0, 0); v.preserveEGLContextOnPause = true
                v.setRenderer(this); v.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY; view = v; if (!visible) v.onPause()
                // 90Hz 화면에서 60장은 고르게 나오지 않는다. 기기가 고를 수 있게 바라는 빠르기를 알린다.
                if (Build.VERSION.SDK_INT >= 30) v.holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(h: SurfaceHolder) { h.surface.setFrameRate(60f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT) }
                    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, t: Int) = Unit
                    override fun surfaceDestroyed(h: SurfaceHolder) = Unit
                })
            }
        }, modifier, onRelease = { if (view === it) view = null })
    }

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) = safely {
        before = 0L; val g = DeviceGl(); gl = g
        val v = Valley(g, source, if (hour < 0) hourNow() else hour); valley = v; outlook?.let { v.sync(it, true) }; width = 0
        watched?.let(v::watch); reel?.let { (r, id) -> v.play(r, id) }
    }
    override fun onSurfaceChanged(unused: GL10?, w: Int, h: Int) = safely { width = w; height = h; fit() }

    private fun fit() {
        val v = valley ?: return; val d = pace.detail; val long = maxOf(width, height); val k = min(1f, d.lines / long.toFloat())
        v.stage.samples = d.samples; v.stage.shells = d.shells; v.stage.lush = d.lush; v.stage.leaves = d.leaves; v.stage.reflections = d.reflections
        v.resize((width * k).toInt().coerceAtLeast(2), (height * k).toInt().coerceAtLeast(2))
    }

    override fun onDrawFrame(unused: GL10?) = safely {
        val v = valley ?: return@safely; if (width == 0) return@safely
        val now = System.nanoTime(); val dt = if (before == 0L) 1 / 60f else (now - before) / 1e9f; before = now
        while (true) (orders.poll() ?: break)(v)
        v.cover = cover; v.aside = aside; v.update(dt, calm); hour = v.hour
        v.stage.render(v.scene, 0, width, height)
        // 화면이 바뀌는 때에 맞춰 그리므로, 바란 간격은 그 간격의 배수가 된다.
        val one = beat; val due = ((interval() - EARLY + one - 1) / one).coerceAtLeast(1) * one; val memo = pace.memo
        if (pace.passed(dt * 1000, due / 1e6f)) { fit(); Log.i(TAG, "detail ${pace.tier}${if (pace.crawling) ", slow" else ""}") }
        if (pace.memo != memo) kept.edit { putInt(KEY, pace.memo) }
        while (true) { val h = v.happenings.removeFirstOrNull() ?: break; if (h is Happening.Ended) reel = null; told += h }
        newest = v.glance(); if (posted.compareAndSet(false, true)) main.post(::hand)
    }

    /** 주 스레드에서 받아 간다. */
    private fun hand() { posted.set(false); newest?.let { glance = it }; ready = true; while (true) tell(told.poll() ?: break) }

    /** 그리다 멈춘 기기에서는 그림 한 장으로 바꾼다. 놀이와 저장은 그대로다. */
    private inline fun safely(body: () -> Unit) {
        if (dead) return
        try { body() } catch (e: RuntimeException) { dead = true; Log.e(TAG, "cannot draw the valley", e); main.post(broken) } catch (e: OutOfMemoryError) { dead = true; Log.e(TAG, "no memory for the valley", e); main.post(broken) }
    }

    override fun snap(to: File, done: (Boolean) -> Unit) = order { v ->
        val g = gl ?: return@order; val w = 540; val h = w * height / width.coerceAtLeast(1); val t = g.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val f = g.frame(w, h, t, 0, false)
        v.stage.render(v.scene, f, w, h); val pixels = g.read(f, w, h); g.deleteFrame(f); g.deleteTexture(t)
        val mark = v.glance().marks.find { it.id == v.lens.follow?.key }; val cy = ((mark?.y ?: 0.4f) + 0.06f) * h
        thread(name = "photo") { val fine = runCatching { develop(pixels, w, h, cy, to) }.onFailure { Log.w(TAG, "photo not kept", it) }.isSuccess; main.post { done(fine) } }
    }

    /** 읽어 온 줄을 바로 세우고 동물이 든 자리를 네모로 오려 적는다. */
    private fun develop(pixels: ByteBuffer, w: Int, h: Int, cy: Float, to: File) {
        val side = min(w, h); val top = (cy - side / 2f).toInt().coerceIn(0, h - side); val out = IntArray(side * side)
        for (y in 0 until side) for (x in 0 until side) { val i = ((h - 1 - y - top) * w + x + (w - side) / 2) * 4; out[y * side + x] = (255 shl 24) or ((pixels.get(i).toInt() and 255) shl 16) or ((pixels.get(i + 1).toInt() and 255) shl 8) or (pixels.get(i + 2).toInt() and 255) }
        val b = Bitmap.createBitmap(out, side, side, Bitmap.Config.ARGB_8888); to.parentFile?.mkdirs(); val half = File(to.path + ".part")
        half.outputStream().use { check(b.compress(Bitmap.CompressFormat.JPEG, 86, it)) }; b.recycle(); check(half.renameTo(to))
    }

    companion object {
        private const val TAG = "Valley"; private const val KEY = "valley_detail"; private const val EARLY = 4_000_000L; private const val QUIET_AFTER = 25_000_000_000L
        /** 이 기기가 골짜기를 그릴 수 있는지(OpenGL ES 3.0). */
        fun fits(context: Context) = context.getSystemService(ActivityManager::class.java).deviceConfigurationInfo.reqGlEsVersion >= 0x30000
    }
}
