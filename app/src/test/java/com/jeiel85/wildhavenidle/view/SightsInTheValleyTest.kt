package com.jeiel85.wildhavenidle.view

import com.jeiel85.wildhavenidle.data.model.GameState
import com.jeiel85.wildhavenidle.domain.haven.FieldNotes
import com.jeiel85.wildhavenidle.world.Act
import com.jeiel85.wildhavenidle.world.AllSpecies
import com.jeiel85.wildhavenidle.world.Beast
import com.jeiel85.wildhavenidle.world.Gl
import com.jeiel85.wildhavenidle.world.Outlook
import com.jeiel85.wildhavenidle.world.Reel
import com.jeiel85.wildhavenidle.world.Resident
import com.jeiel85.wildhavenidle.world.Source
import com.jeiel85.wildhavenidle.world.Valley
import com.jeiel85.wildhavenidle.world.wrapAngle
import java.io.File
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 도감의 순간 51개를 골짜기에서 정말 볼 수 있는지, 그리지 않는 골짜기를 흘려보내며 잰다. */
class SightsInTheValleyTest {
    private val mute = Proxy.newProxyInstance(Gl::class.java.classLoader, arrayOf(Gl::class.java)) { _, m, a ->
        when (m.returnType) {
            Int::class.java -> if (m.name == "error") 0 else 1; Boolean::class.java -> true; Float::class.java -> 1f; String::class.java -> ""
            ByteBuffer::class.java -> Gl.bytes(a.filterIsInstance<Int>().takeLast(2).fold(4) { x, y -> x * y })
            else -> null
        }
    } as Gl
    private val source = Source { name -> File("src/main/assets/world/$name").readBytes().let { b -> Gl.bytes(b.size).put(b).also { it.flip() } as ByteBuffer } }

    /** 곁에 앉아 기다린 사람이 [id]의 순간 셋을 모두 담기까지 걸린 초. 초대하는 차례는 곁 화면과 같다. */
    private fun sitWith(id: String, hour: Float, grown: Float, wild: Boolean): Map<String, Float> {
        val valley = Valley(mute, source, hour, Random(id.hashCode())); valley.resize(540, 1170)
        valley.sync(Outlook(FloatArray(12) { grown }, booleanArrayOf(true, true, true), AllSpecies.list.map { Resident(it.id, if (wild) 1f else 0.7f, wild, 0, false) }), true); valley.watch(id)
        var state = GameState.initial(0L); val found = LinkedHashMap<String, Float>(); var t = 0f; var next = 9f; var i = 0; var showing = ""; var since = 0f
        while (t < LIMIT && found.size < 3) {
            t += STEP; valley.update(STEP, false); valley.happenings.clear()
            val act = valley.glance().act?.name.orEmpty().lowercase(); if (act != showing) { showing = act; since = 0f } else since += STEP
            // 반 초는 이어져야 단추가 눈에 들어온다.
            if (since > 0.5f) FieldNotes.now(state, id, act)?.let { found[it.act] = t; state = state.copy(sights = state.sights + it.id); next = t + 9f; i = 0 }
            if (t > next) { val left = FieldNotes.of(id).filter { it.id !in state.sights }; valley.invite(id, Act.valueOf(left[i++ % left.size].act.uppercase())); next = t + 16f }
        }
        return found
    }

    @Test
    fun everySightCanBeSeen() {
        val missing = ArrayList<String>(); val times = ArrayList<Float>()
        // 아직 마른 골짜기의 낮과 밤, 되살아난 골짜기의 낮과 밤.
        for ((hour, grown, wild) in listOf(Triple(10f, 0f, false), Triple(21f, 0.4f, false), Triple(10f, 0.7f, true), Triple(21f, 1f, true))) for (s in AllSpecies.list) {
            val found = sitWith(s.id, hour, grown, wild); times += found.values
            FieldNotes.of(s.id).filter { it.act !in found }.forEach { missing += "${it.id}(${hour.toInt()}시, $grown)" }
        }
        println("순간을 담기까지: 가운데 ${times.sorted()[times.size / 2].toInt()}초, 가장 오래 ${times.max().toInt()}초")
        // 부엉이의 낮잠은 낮에만 있다. 밤에 앉아 있으면 해가 뜰 때까지 기다려야 한다.
        assertEquals("골짜기에서 볼 수 없는 순간", emptyList<String>(), missing.filterNot { it.startsWith("owl_001.sleep(21시") })
    }

    /** 모형을 다시 구웠을 때 눈꺼풀이 감기지 않거나, 털 없는 조각이 털 자리에 섞이는 일을 막는다. */
    @Test
    fun everyAnimalHasEyesThatClose() {
        for (mesh in AllSpecies.list.map { it.mesh }.distinct()) {
            val b = Beast(mesh, source.open("$mesh.beast")); val g = b.gaze; val e = b.eye
            assertEquals("$mesh 눈이 보는 쪽", 1f, g.x * g.x + g.y * g.y + g.z * g.z, 0.02f); assertTrue("$mesh 눈알", e[3] > 0.002f)
            val lids = IntArray(2)
            for (i in 0 until b.vertexCount) { val o = i * Beast.STRIDE; if ((b.vertices.get(o + 19).toInt() and 255) in 131..152) lids[if (b.vertices.getFloat(o) > 0) 0 else 1]++ }
            assertTrue("$mesh 눈꺼풀 ${lids.toList()}", lids[0] >= 60 && lids[0] == lids[1])
            assertTrue("$mesh 털 ${b.furry}/${b.indexCount}", b.furry % 3 == 0 && b.furry in b.indexCount / 3 until b.indexCount)
        }
    }

    /** 처음 켠 사람이 만나는 장면이다. 골짜기는 켤 때마다 다르게 시작하므로 여러 번 본다. */
    @Test
    fun theFirstRabbitAlwaysFacesYou() {
        for (seed in 1..12) {
            val valley = Valley(mute, source, 6f, Random(seed)); valley.resize(800, 1280)
            valley.sync(Outlook(FloatArray(12), booleanArrayOf(true, false, false), listOf(Resident("rabbit_001", 0f, false, 0, false))), true); valley.play(Reel.INTRO)
            repeat((9.4f / STEP).toInt()) { valley.update(STEP, false) }
            val rabbit = valley.herd.all.single { it.species.id == "rabbit_001" }; val eye = valley.scene.eye.at
            val off = wrapAngle(atan2(eye.x - rabbit.at.x, eye.z - rabbit.at.z) - rabbit.yaw)
            assertTrue("씨앗 $seed: 카메라에서 ${off}만큼 돌아앉았다", abs(off) < 1f); assertEquals("씨앗 $seed", Act.LIE, rabbit.act)
        }
    }

    private companion object { const val STEP = 1 / 20f; const val LIMIT = 240f }
}
