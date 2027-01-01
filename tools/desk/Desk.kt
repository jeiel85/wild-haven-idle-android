package desk

import com.jeiel85.wildhavenidle.world.*
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.cos
import kotlin.math.sin

private val out = File(System.getenv("DESK_OUT") ?: "build/desk")

fun main(args: Array<String>) {
    val gl = DeskGl(); val files = Folder(File("app/src/main/assets/world")); val stage = Stage(gl, files)
    // "and"로 여러 장면을 이어 적으면 한 번 켠 김에 모두 그린다.
    val jobs = ArrayList<ArrayList<String>>().apply { add(ArrayList()) }; for (x in args) if (x == "and") jobs.add(ArrayList()) else jobs.last().add(x)
    for (args in jobs) when (args[0]) { "beasts" -> beasts(gl, files, stage, args.drop(1)); "view" -> view(gl, stage, args.drop(1)); "act" -> acts(gl, files, stage, args.drop(1)); "live" -> live(gl, files, stage, args.drop(1)); "reel" -> reel(gl, files, stage, args[1], args.drop(2)); "film" -> film(gl, files, args.drop(1)); else -> error("모르는 장면: ${args[0]}") }
    check(gl.error() == 0) { "GL 오류" }
}

/** 동물을 세워 놓고 본다: beasts fox,bear [hour] */
private fun beasts(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = 560; val h = 460; stage.resize(w, h); stage.samples = 4; val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    for (n in a[0].split(',')) {
        val b = Beast(n, files.open("$n.beast")); val s = Scene(); s.light.set(a.getOrNull(1)?.toFloat() ?: 8f); val pose = Pose(b); val c = Cast(b, pose); s.cast += c
        val top = b.head.maxOf { it.y }; val front = b.head.maxOf { it.z }; val back = b.head.minOf { it.z }; val size = maxOf(top, front - back) * 1.25f; c.radius = size / 2
        for ((i, view) in listOf(1.45f, 0.75f, 0.1f).withIndex()) {
            pose.reset(); Quat.identity(pose.world, 0); pose.at[0].set(b.head[0]); pose.solve(); pose.bake(1f)
            s.eye.look.set(0f, top * 0.52f, (front + back) / 2); s.eye.at.set(sin(view) * size * 2.6f, top * 0.5f + size * 0.55f, (front + back) / 2 + cos(view) * size * 2.6f); s.eye.fov = 0.42f; s.eye.blur = 0f
            stage.render(s, frame, w, h); gl.save(frame, w, h, File(out, "$n-$i.png"))
        }
    }
}

/** 골짜기를 본다: view 이름 x z 거리 [시각] [되살아난 정도] [높이각] [너비x높이] */
private fun view(gl: DeskGl, stage: Stage, a: List<String>) {
    val (w, h) = (a.getOrNull(7) ?: "540x1170").split('x').map { it.toInt() }; stage.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    val s = Scene(); val land = stage.valley!!.land; val x = a[1].toFloat(); val z = a[2].toFloat(); val d = a[3].toFloat(); s.light.set(a.getOrNull(4)?.toFloat() ?: 8f); s.grow.fill(a.getOrNull(5)?.toFloat() ?: 1f); s.time = 12.3f
    val el = a.getOrNull(6)?.toFloat() ?: 0.34f; val y = land.height(x, z); s.eye.look.set(x, y + 0.5f, z); s.eye.at.set(x, y + 0.5f + sin(el) * d, z + cos(el) * d); s.eye.fov = 0.84f; s.eye.depth = d * 0.25f; s.eye.falloff = 30f
    s.mirrorLevel = if (x > 15) -Region.drought(s.grow, x) else land.level(x, -5.5f).let { if (it == Land.NONE) 1f else it } - Region.drought(s.grow, x)
    val t = System.nanoTime(); a.getOrNull(8)?.split(',')?.let { q -> stage.lush = q[0].toFloat(); stage.leaves = q[1].toFloat(); stage.shells = q[2].toInt(); stage.reflections = q[3] == "1" }; repeat(3) { stage.render(s, frame, w, h) }; stage.valley!!.tally = HashMap(); stage.render(s, frame, w, h); val top = stage.valley!!.tally!!.entries.sortedByDescending { it.value }.take(9).joinToString { it.key + " " + it.value / 1000 }; gl.finish(); println(top); println("${a[0]} ${(System.nanoTime() - t) / 3_000_000f} ms, 식물 삼각형 ${stage.valley!!.triangles / 1000}천"); gl.save(frame, w, h, File(out, "${a[0]}.png"))
}

/** 몸짓 보기: act 이름 종(메시) 할일 [걷는 빠르기 0/1/2] — 0.12초 간격 여섯 장을 옆으로 붙인다. */
private fun acts(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = 300; val h = 300; val n = 6; val sp = AllSpecies.list.first { it.mesh == a[1] }; val land = stage.valley!!.land; stage.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    val s = Scene(); s.light.set(9f); s.grow.fill(0f); s.grow[9] = 0f; val c = Creature(sp, Beast(sp.mesh, files.open("${sp.mesh}.beast")), land, 5); s.cast += c.cast; val act = Act.valueOf(a[2]); val fast = a.getOrNull(3)?.toInt() ?: 0
    c.put(-2f, 2.6f); c.yaw = 1.5f; val sheet = java.awt.image.BufferedImage(w * n, h, java.awt.image.BufferedImage.TYPE_INT_RGB); val g = sheet.createGraphics()
    if (fast > 0) c.go(9f, 2.6f, fast == 2, Act.STAND) else if (act == Act.FLY) c.fly(4f, land.height(4f, 2f), 2f, Act.STAND) else c.begin(act, 99f)
    val dt = 1 / 60f; repeat(if (act == Act.FLY) 20 else 130) { c.update(dt, -5f, it * dt) }
    for (i in 0 until n) {
        repeat(if (fast == 2) 5 else 9) { c.update(dt, -5f, it * dt) }; val size = c.cast.radius * 2.1f
        s.eye.look.set(c.at.x, c.at.y + size * 0.30f, c.at.z); s.eye.at.set(c.at.x + size * 0.9f, c.at.y + size * 0.75f, c.at.z + size * 2.3f); s.eye.fov = 0.5f; s.eye.blur = 0f
        stage.render(s, frame, w, h); val f = File(out, "tmp.png"); gl.save(frame, w, h, f); g.drawImage(ImageIO.read(f), i * w, 0, null)
    }
    ImageIO.write(sheet, "png", File(out, "${a[0]}.png"))
}

/** 동물이 사는 골짜기: live 이름 x z 거리 시각 되살아난정도 몇초뒤 [높이각] [너비x높이] [영상 초] */
private fun live(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val (w, h) = (a.getOrNull(8) ?: "540x1170").split('x').map { it.toInt() }; stage.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    val s = Scene(); val valley = stage.valley!!; val land = valley.land; val x = a[1].toFloat(); val z = a[2].toFloat(); val d = a[3].toFloat(); s.light.set(a[4].toFloat()); s.grow.fill(a[5].toFloat())
    val el = a.getOrNull(7)?.toFloat() ?: 0.28f; val y = land.height(x, z); s.eye.look.set(x, y + 0.5f, z); s.eye.at.set(x, y + 0.5f + sin(el) * d, z + cos(el) * d); s.eye.fov = 0.84f; s.eye.depth = d * 0.25f; s.eye.falloff = 52f
    s.mirrorLevel = (if (x > 15) 0f else land.level(x, -5.5f).let { if (it == Land.NONE) 1f else it }) - Region.drought(s.grow, x)
    for (i in 0 until 9) { val k = i * 4; val u = i * 2.4f; s.motes.lights[k] = x + sin(u) * (1f + i * 0.32f); s.motes.lights[k + 1] = y + 1.1f + (i * 37 % 10) * 0.16f; s.motes.lights[k + 2] = z + cos(u) * 2.4f; s.motes.lights[k + 3] = 1f }; s.motes.lightCount = 9; for (i in 0 until 3) { val k = i * 4; s.motes.wings[k] = x - 1.6f + i * 1.7f; s.motes.wings[k + 1] = y + 1.5f + i * 0.3f; s.motes.wings[k + 2] = z + 1f - i; s.motes.wings[k + 3] = i * 2f + 0.7f }; s.motes.wingCount = 3
    val herd = Herd(valley, files); for (q in AllSpecies.list) { herd.add(q.id, true).vigor = 0.9f }; val dt = 1 / 30f; repeat((a[6].toFloat() * 30).toInt()) { s.time += dt; herd.update(s, dt) }
    val film = a.getOrNull(9)?.toFloat() ?: 0f
    if (film <= 0f) { stage.render(s, frame, w, h); gl.save(frame, w, h, File(out, "${a[0]}.png")); herd.all.filter { kotlin.math.abs(it.at.x - x) < 9 }.forEach { println("${it.species.mesh} ${it.act} ${it.at}") } }
    else { val dir = File(out, a[0]); dir.mkdirs(); dir.listFiles()?.forEach { it.delete() }; val pan = a.getOrNull(10)?.toFloat() ?: 0f; repeat((film * 30).toInt()) { i -> s.time += dt; herd.update(s, dt); val k = smooth(0f, 1f, i / (film * 30)); val px = x + pan * k; val py = land.height(px, z); s.eye.look.set(px, py + 0.5f, z); s.eye.at.set(px, py + 0.5f + sin(el) * d, z + cos(el) * d); stage.render(s, frame, w, h); gl.save(frame, w, h, File(dir, "%04d.jpg".format(i))) } }
}

/**
 * 짧은 영상: reel 폴더 너비x높이 장면 장면 …
 * 장면은 `초,시각,시각2,정도,정도2,x,z,거리,x2,거리2` 또는 `초,시각,시각2,정도,정도2,종(메시)`(그 동물을 따라간다).
 */
private fun reel(gl: DeskGl, files: Source, stage: Stage, name: String, a: List<String>) {
    val (w, h) = a[0].split('x').map { it.toInt() }; stage.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false); val dir = File(out, name); dir.mkdirs(); dir.listFiles()?.forEach { it.delete() }
    val s = Scene(); val valley = stage.valley!!; val herd = Herd(valley, files, 11); val lens = Lens(valley.land); lens.left = -41f; lens.right = 41f; s.grow.fill(1f); s.light.set(9f); AllSpecies.list.forEach { herd.add(it.id, true).vigor = 0.95f }; var n = 0; val dt = 1 / 30f
    repeat(600) { s.time += dt; herd.update(s, dt) }
    for (line in a.drop(1)) {
        val q = line.split(','); val sec = q[0].toFloat(); val v = { i: Int -> q[i].toFloat() }; val who = if (q.size == 6) herd.all.first { it.species.mesh == q[5] } else null
        if (who != null) { lens.watch(who); lens.cut(s) } else { lens.watch(null); lens.x = v(5); lens.z = v(6); lens.span = v(7); lens.cut(s) }
        val count = (sec * 30).toInt()
        for (i in 0 until count) {
            val k = i / count.toFloat(); val e = smooth(0f, 1f, k); s.light.set(mix(v(1), v(2), k)); s.grow.fill(mix(v(3), v(4), e)); if (who == null) { lens.x = mix(v(5), v(8), e); lens.span = mix(v(7), v(9), e) }
            s.time += dt; herd.update(s, dt); lens.update(s, dt); stage.render(s, frame, w, h); gl.save(frame, w, h, File(dir, "%04d.jpg".format(n++)))
        }
    }
    println("$n 장")
}

/** 연출 보기: film 이름 REEL 대상 되살아난정도 장수 [너비x높이] [초당 장수: 적으면 모두 저장해 영상으로] — 고르게 나눈 장면을 옆으로 붙인다. */
private fun film(gl: DeskGl, files: Source, a: List<String>) {
    val v = Valley(gl, files, 9f, kotlin.random.Random(4)); val (w, h) = (a.getOrNull(5) ?: "270x585").split('x').map { it.toInt() }; v.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    val g = a[3].toFloat(); val kind = Reel.valueOf(a[1]); val id = a[2]; v.sync(Outlook(FloatArray(12) { g }, booleanArrayOf(true, kind != Reel.INTRO && id != "wetland_001", kind != Reel.INTRO && id != "mountain_001"), AllSpecies.list.filter { kind != Reel.INTRO || it.id == "rabbit_001" }.map { Resident(it.id, if (it.id == id || kind == Reel.INTRO) 0f else 0.9f, it.id == "fox_001", 3) }), true)
    val dt = 1 / 30f; repeat(240) { v.update(dt) }; val n = a[4].toInt(); v.play(kind, id); val frames = ArrayList<java.awt.image.BufferedImage>(); var t = 0; val every = a.getOrNull(6)?.toInt() ?: 0; if (every > 0) File(out, a[0]).apply { mkdirs(); listFiles()?.forEach { it.delete() } }
    val seconds = mapOf(Reel.INTRO to 9.5f, Reel.WELCOME to 11f, Reel.RESCUE to 6.2f, Reel.RELEASE to 13f, Reel.OPEN to 8f, Reel.FINALE to 14f).getOrDefault(kind, 5f); val total = (seconds * 30).toInt(); var next = 3
    while (t < total) { v.update(dt); t++; val snap = t >= next; if (snap || every > 0) { v.stage.render(v.scene, frame, w, h); val f = if (every > 0) File(out, "${a[0]}/%04d.jpg".format(t - 1)) else File(out, "tmp-${a[0]}.png"); gl.save(frame, w, h, f); if (snap) { frames += ImageIO.read(f); next += total / n } } }
    val sheet = java.awt.image.BufferedImage(w * frames.size, h, java.awt.image.BufferedImage.TYPE_INT_RGB); val gr = sheet.createGraphics(); frames.forEachIndexed { i, f -> gr.drawImage(f, i * w, 0, null) }; ImageIO.write(sheet, "png", File(out, "${a[0]}.png")); println("${a[0]} ${frames.size}장, 일어난 일 ${v.happenings.size}")
}
