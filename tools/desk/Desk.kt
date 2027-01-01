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
    for (args in jobs) when (args[0]) { "beasts" -> beasts(gl, files, stage, args.drop(1)); "busts" -> busts(gl, files, stage, args.drop(1)); "view" -> view(gl, stage, args.drop(1)); "act" -> acts(gl, files, stage, args.drop(1)); "live" -> live(gl, files, stage, args.drop(1)); "reel" -> reel(gl, files, stage, args[1], args.drop(2)); "film" -> film(gl, files, args.drop(1)); "head" -> head(gl, files, stage, args.drop(1)); "watch" -> watch(gl, files, args.drop(1)); "scene" -> scene(gl, files, stage, args.drop(1)); "faces" -> faces(gl, files, stage, args.drop(1)); "places" -> places(gl, files, stage, args.drop(1)); else -> error("모르는 장면: ${args[0]}") }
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
    val s = Scene(); val valley = stage.valley!!; val herd = Herd(valley, files, a.getOrNull(2)?.toInt() ?: 11); val lens = Lens(valley.land); lens.left = -41f; lens.right = 41f; s.grow.fill(1f); s.light.set(9f); AllSpecies.list.forEach { herd.add(it.id, true).vigor = 0.95f }; var n = 0; val dt = 1 / 30f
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

/** 곁에 앉아 기다린다: watch 이름 동물 몸짓 시각 되살아난정도 야생(0/1). 그 몸짓이 나오고 1초 뒤를 찍는다. */
private fun watch(gl: DeskGl, files: Source, a: List<String>) {
    val v = Valley(gl, files, a[3].toFloat(), kotlin.random.Random(a[1].hashCode())); val w = 540; val h = 1170; v.resize(w, h); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false)
    val wild = a.getOrNull(5) == "1"; v.cover = 0.4f; v.sync(Outlook(FloatArray(12) { a[4].toFloat() }, booleanArrayOf(true, true, true), AllSpecies.list.map { Resident(it.id, 1f, wild, 0) }), true); v.watch(a[1]); val act = Act.valueOf(a[2]); var t = 0f; var held = 0f
    while (t < 90f && held < 1f) { if (t % 12f < 1 / 30f) v.invite(a[1], act); v.update(1 / 30f); t += 1 / 30f; held = if (v.glance().act == act) held + 1 / 30f else 0f }
    v.stage.render(v.scene, frame, w, h); gl.save(frame, w, h, File(out, "${a[0]}.png")); println("${a[1]} ${a[2]} %.0f초".format(t))
}

/** 머리를 가까이서 앞, 비스듬히, 옆: busts fox,bear [시각] [감은 정도]. 모형을 다듬을 때 본다. */
private fun busts(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = 480; stage.resize(w * 2, w * 2); stage.samples = 4; val to = gl.texture(w, w, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, w, to, 0, false)
    for (n in a[0].split(',')) {
        val b = Beast(n, files.open("$n.beast")); val s = Scene(); s.light.set(a.getOrNull(1)?.toFloat() ?: 9f); val pose = Pose(b); val c = Cast(b, pose); s.cast += c; c.radius = b.head.maxOf { it.y } * 0.75f; c.lid = a.getOrNull(2)?.toFloat() ?: 0f
        val eye = b.eye; val jaw = b.head[b.bone("jaw")]; val h = b.head[b.bone("head")]; val size = maxOf(eye[0] * 2f, kotlin.math.abs(jaw.z - b.head[b.bone("neck2")].z)) * (if (b.bone("earL") >= 0) 4.3f else 3.2f); val sun = kotlin.math.atan2(s.light.sun.x, s.light.sun.z)
        for ((i, view) in listOf(0.12f, 0.75f, 1.45f).withIndex()) {
            pose.reset(); Quat.identity(pose.world, 0); pose.at[0].set(b.head[0]); pose.solve(); pose.bake(1f); val v = if (sun > 0) view else -view
            s.eye.look.set(0f, eye[1], (eye[2] + h.z) / 2); s.eye.at.set(sin(v) * size * 3f, eye[1] + size * .35f, s.eye.look.z + cos(v) * size * 3f); s.eye.fov = 0.34f; s.eye.blur = 0f
            stage.render(s, frame, w, w); gl.save(frame, w, w, File(out, "bust/$n-$i.png"))
        }
    }
}

/** 도감에 넣는 얼굴: faces 크기 [id,id…]. 되살아난 골짜기의 제자리에서 찍는다. 종마다 몸을 얼마나 돌려 어디까지 담을지만 다르다. */
private fun faces(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = a[0].toInt(); stage.resize(w * 2, w * 2); val to = gl.texture(w, w, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, w, to, 0, false); val only = a.getOrNull(1)?.split(',')
    // 돌려 보는 각, 머리 쪽으로 당기는 정도, 담는 크기(키의 배수), 몸짓
    val how = mapOf("rabbit_001" to listOf(.7f, .45f, 1.6f), "fox_001" to listOf(.6f, .7f, 1.15f), "deer_001" to listOf(.6f, .9f, .98f), "owl_001" to listOf(.25f, .5f, 1.5f), "hedgehog_001" to listOf(.75f, .35f, 2.9f), "squirrel_001" to listOf(.7f, .4f, 1.5f), "raccoondog_001" to listOf(.5f, .7f, 1.15f), "mandarin_001" to listOf(1.1f, .5f, 1.6f), "otter_001" to listOf(.6f, .75f, 1.45f), "kingfisher_001" to listOf(1.0f, .5f, 1.6f), "heron_001" to listOf(1.15f, .88f, .50f), "waterdeer_001" to listOf(.6f, .85f, .8f), "crane_001" to listOf(1.15f, .88f, .50f), "marten_001" to listOf(.6f, .75f, 1.45f), "lynx_001" to listOf(.5f, .75f, 1.0f), "goral_001" to listOf(.6f, .8f, .95f), "bear_001" to listOf(.5f, .75f, 1.0f))
    val valley = stage.valley!!
    for (sp in AllSpecies.list) { if (only != null && sp.id !in only) continue
        val s = Scene(); s.light.set(8.4f); s.grow.fill(.85f); s.time = 4f; val herd = Herd(valley, files, a.getOrNull(2)?.toInt() ?: when (sp.mesh) { "otter" -> 5; "rabbit" -> 9; else -> 11 }); val c = herd.add(sp.id, true); c.vigor = 1f; val h = how.getValue(sp.id)
        c.scripted = true; c.hold(); c.begin(if (sp.perches) Act.PERCH else if (sp.floats) Act.STAND else if (sp.id == "squirrel_001") Act.SIT else Act.STAND, 99f); val sunny = kotlin.math.atan2(s.light.sun.x, s.light.sun.z); val cam = 0f; c.yaw = cam + h[0] * (if (sunny > 0) 1f else -1f)
        repeat(150) { c.update(1 / 30f, herd.waterAt(c.at.x, c.at.z), it / 30f); val aim = if (sp.mesh in setOf("heron", "crane", "kingfisher", "mandarin")) c.yaw * .92f else cam + .25f; c.look.set(c.at.x + sin(aim) * 6f, c.at.y + c.tall, c.at.z + cos(aim) * 6f); c.lookFor = 1f }; herd.update(s, 0.001f)
        val head = Vec().set(c.headAt()); val size = c.tall * h[2] / 2; val look = Vec(mix(c.at.x, head.x, h[1]), mix(c.at.y + c.tall * .45f, head.y, h[1]), mix(c.at.z, head.z, h[1])); val d = size / kotlin.math.tan(.17f)
        s.eye.look.set(look); s.eye.at.set(look.x + sin(cam) * d, look.y + size * .55f, look.z + cos(cam) * d); s.eye.fov = .34f; s.eye.depth = c.cast.radius * 1.1f; s.eye.falloff = 7f; s.eye.blur = 1f; s.clear[0] = c.at.x; s.clear[1] = c.at.z; s.clear[2] = c.cast.radius; s.clear[3] = 1f
        if (sp.mesh == "bear") s.light.exposure *= 1.7f // 검은 털은 밝게 찍어야 얼굴이 보인다.
        s.mirrorLevel = (if (c.at.x > 15) 0f else 1f); stage.render(s, frame, w, w); gl.save(frame, w, w, File(out, "face/${sp.mesh}.png"))
    }
}

/** 아이콘처럼 가까이: head 이름 크기 종 몸을_돌린_각 고개를_돌린_각 머리_쪽으로(0~1) 담는_크기(키의 배수) 시각 눈높이 [x z] */
private fun head(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = a[1].toInt(); stage.resize(w * 2, w * 2); val to = gl.texture(w, w, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, w, to, 0, false); val v = { i: Int -> a[i].toFloat() }
    val s = Scene(); s.light.set(v(7)); s.grow.fill(1f); s.time = 4f; val herd = Herd(stage.valley!!, files, 11); val c = herd.add(a[2], true); c.vigor = 1f; if (a.size > 10) c.put(v(9), v(10))
    c.scripted = true; c.hold(); c.begin(Act.STAND, 99f); c.yaw = v(3)
    repeat(150) { c.update(1 / 30f, herd.waterAt(c.at.x, c.at.z), it / 30f); c.look.set(c.at.x + sin(v(4)) * 6f, c.at.y + c.tall * .9f, c.at.z + cos(v(4)) * 6f); c.lookFor = 1f }; herd.update(s, 0.001f)
    val h = Vec().set(c.headAt()); val size = c.tall * v(6) / 2; val look = Vec(mix(c.at.x, h.x, v(5)), mix(c.at.y + c.tall * .45f, h.y, v(5)), mix(c.at.z, h.z, v(5))); val d = size / kotlin.math.tan(.17f)
    s.eye.look.set(look); s.eye.at.set(look.x, look.y + size * v(8), look.z + d); s.eye.fov = .34f; s.eye.depth = c.cast.radius * 1.1f; s.eye.falloff = 7f; s.eye.blur = 1f; s.clear[0] = c.at.x; s.clear[1] = c.at.z; s.clear[2] = c.cast.radius; s.clear[3] = 1f
    s.mirrorLevel = (if (c.at.x > 15) 0f else 1f); stage.render(s, frame, w, w); gl.save(frame, w, w, File(out, "${a[0]}.png"))
}

/**
 * 꾸민 장면: scene 이름 너비x높이 시각 되살아난_정도 눈x,높이,z 볼곳x,높이,z 화각 초점깊이 동물:x:z:몸을_돌린_각:몸짓[:고개를_돌린_각],… [영상 초] [씨앗 수]
 * 높이는 그 자리 땅에서 잰다. 영상이면 0001.jpg…로 남긴다.
 */
private fun scene(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val (w, h) = a[1].split('x').map { it.toInt() }; stage.resize(w * 3 / 2, h * 3 / 2); val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false); val land = stage.valley!!.land
    val s = Scene(); s.light.set(a[2].toFloat()); s.grow.fill(a[3].toFloat()); s.time = 20f; val herd = Herd(stage.valley!!, files, 11)
    fun spot(t: String) = t.split(',').map { it.toFloat() }.let { (x, y, z) -> Vec(x, land.height(x, z) + y, z) }
    val eye = spot(a[4]); val look = spot(a[5]); s.eye.at.set(eye); s.eye.look.set(look); s.eye.fov = a[6].toFloat(); s.eye.depth = eye.distance(look) * .3f; s.eye.falloff = a[7].toFloat(); s.eye.blur = 1f
    val cast = a[8].split(',').filter { it.isNotEmpty() }.map { q -> val t = q.split(':'); val c = herd.add(t[0] + "_001", true); c.vigor = 1f; c.put(t[1].toFloat(), t[2].toFloat()); c.scripted = true; c.hold(); c.begin(Act.valueOf(t[4]), 999f); c.yaw = t[3].toFloat(); c to (t.getOrNull(5)?.toFloat() ?: c.yaw) }
    s.mirrorLevel = (if (look.x > 15) 0f else land.level(look.x, -5.5f).let { if (it == Land.NONE) 1f else it }) - Region.drought(s.grow, look.x); val dt = 1 / 30f
    fun tick() { s.time += dt; for ((c, head) in cast) { c.look.set(c.at.x + sin(head) * 6f, c.at.y + c.tall * .9f, c.at.z + cos(head) * 6f); c.lookFor = 1f; c.update(dt, herd.waterAt(c.at.x, c.at.z), s.time) } }
    repeat(200) { tick() }; herd.update(s, 0.001f); val film = a.getOrNull(9)?.toFloat() ?: 0f
    // 마지막에 적은 수만큼 씨앗을 띄운다.
    val seeds = a.getOrNull(10)?.toInt() ?: 0; for (i in 0 until seeds) { val u = i * 2.4f; val x = look.x + sin(u) * (.8f + i * .28f); val z = look.z + 1.5f + cos(u) * 1.8f; s.motes.lights[i * 4] = x; s.motes.lights[i * 4 + 1] = land.height(x, z) + .9f + (i * 37 % 10) * .14f; s.motes.lights[i * 4 + 2] = z; s.motes.lights[i * 4 + 3] = 1f }; s.motes.lightCount = seeds
    if (film <= 0f) { stage.render(s, frame, w, h); gl.save(frame, w, h, File(out, "${a[0]}.png")); return }
    val dir = File(out, a[0]); dir.mkdirs(); dir.listFiles()?.forEach { it.delete() }; repeat((film * 30).toInt()) { i -> tick(); herd.update(s, 0.0001f); stage.render(s, frame, w, h); gl.save(frame, w, h, File(dir, "%04d.jpg".format(i))) }
}

/** 시설마다의 작은 풍경: places 크기 */
private fun places(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val w = a[0].toInt(); stage.resize(w * 2, w * 2); val to = gl.texture(w, w, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, w, to, 0, false); val land = stage.valley!!.land
    val spots = listOf("shrub" to floatArrayOf(-2.2f, 4.0f, 4.4f, .35f, .28f), "path" to floatArrayOf(3f, 1.6f, 6.5f, .9f, .42f), "clinic" to floatArrayOf(-5.2f, 3.9f, 6.4f, 1.0f, .24f), "reed" to floatArrayOf(20.5f, -1.5f, 6f, .7f, .2f), "waterway" to floatArrayOf(22.5f, -4.5f, 9f, .2f, .5f), "hide" to floatArrayOf(26.5f, -8.6f, 9f, 1.3f, .2f), "azalea" to floatArrayOf(-31.9f, 1.3f, 4.6f, .35f, .3f), "cascade" to floatArrayOf(-32f, -17f, 13f, 2.2f, .12f), "ridge" to floatArrayOf(-39.3f, -6.4f, 8f, 1.0f, .25f))
    for ((n, v) in spots) {
        val s = Scene(); s.light.set(8.6f); s.grow.fill(.9f); s.time = 9f; val x = v[0]; val z = v[1]; val y = land.height(x, z); val d = v[2]; s.eye.look.set(x, y + v[3], z); s.eye.at.set(x + d * .18f, y + v[3] + sin(v[4]) * d, z + cos(v[4]) * d); s.eye.fov = .62f; s.eye.depth = d * .5f; s.eye.falloff = 40f
        s.mirrorLevel = if (x > 15) 0f else land.level(x, -5.5f).let { if (it == Land.NONE) 1f else it }; repeat(2) { stage.render(s, frame, w, w) }; gl.save(frame, w, w, File(out, "place/$n.png"))
    }
}
