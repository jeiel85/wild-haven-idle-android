"""배포된 0.8.0 위에 R8 릴리스 빌드를 덮어 깔고 써 본다. 앱이 이미 깔린 기기에서는 멈춘다(누군가의 기록이다).

    python tools/device/upgrade_check.py old.apk new.apk 결과폴더 [adb 일련번호]

두 APK는 같은 임시 키로 서명돼 있어야 하고, 기기는 `adb root`가 되는 에뮬레이터여야 한다(저장 파일을 직접 들여다본다).
단위 시험이 보여 주지 못하는 것을 본다: R8 빌드가 켜지는지, 0.8.0이 직접 읽고 다시 적은 저장이 새 판에서 이어지는지,
골짜기가 진짜 GL 드라이버에서 그려지는지, 돌봄·연출·기록이 기기에서 끝까지 되는지.
"""
import pathlib, re, struct, subprocess, sys, time
import xml.etree.ElementTree as ET
from PIL import Image, ImageStat

OLD, NEW, OUT = sys.argv[1], sys.argv[2], pathlib.Path(sys.argv[3]); ADB = ["adb"] + (["-s", sys.argv[4]] if len(sys.argv) > 4 else [])
PKG = "com.jeiel85.wildhavenidle"; HOME = f"/data/data/{PKG}"; SAVE = f"{HOME}/files/datastore/game_state.preferences_pb"; NOT_READY = re.compile(r"Broken pipe|Can't find service|device offline|DeadSystemException|unable to connect for root|error: closed")
OUT.mkdir(parents=True, exist_ok=True)


def adb(*a, check=True, raw=False):
    for left in range(5, -1, -1):
        r = subprocess.run(ADB + list(a), capture_output=True, timeout=180)
        if not (check and r.returncode and left and NOT_READY.search((r.stderr + r.stdout).decode("utf8", "replace"))): break
        time.sleep(6)
    if check and r.returncode: raise SystemExit(f"adb {' '.join(a)}: {(r.stderr + r.stdout).decode('utf8', 'replace')}")
    return r.stdout if raw else r.stdout.decode("utf8", "replace")


def shot(name): (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", raw=True)); print("그림", name, flush=True); return Image.open(OUT / f"{name}.png").convert("RGB")


heard = ("", "")  # 마지막으로 화면을 읽을 때 도구가 한 말과 받은 것. 막혔을 때 남긴다.


def nodes():
    """화면에 보이는 글과 그 자리. 너무 바빠 읽을 수 없으면 비어 있다."""
    global heard; said = adb("shell", "rm -f /sdcard/w.xml; uiautomator dump /sdcard/w.xml 2>&1", check=False); text = adb("exec-out", "cat", "/sdcard/w.xml", check=False); heard = (said.strip(), text)
    if "<hierarchy" not in text: return []
    found = []
    for n in ET.fromstring(text[text.index("<hierarchy"):text.rindex(">") + 1]).iter("node"):
        x0, y0, x1, y1 = map(int, re.findall(r"-?\d+", n.get("bounds"))); label = n.get("text") or n.get("content-desc")
        if label and x1 > x0 and y1 > y0: found.append((label, (x0 + x1) // 2, (y0 + y1) // 2))
    return found


def wait(pattern, seconds=60):
    """[pattern]이 읽힐 때까지 기다린다. [seconds]가 지났고 화면을 세 번 이상 제대로 읽었는데도 없으면 실패다.
    uiautomator는 창 목록을 1초만 기다리는데, 그림을 CPU로 그리는 에뮬레이터에서는 그보다 늦게 와서 열에 아홉은 빈손이다(끝까지 통과한 실행에서 잰 값).
    그래서 못 읽은 것은 실패로 세지 않고, 다섯 분이 지나도록 세 번을 못 채우면 그때 멈춘다."""
    begin = time.time(); seen = []; good = 0
    while time.time() - begin < (seconds if good >= 3 else max(seconds, 300)):
        got = nodes(); good += bool(got); seen = got or seen; hit = [n for n in got if re.search(pattern, n[0])]
        if hit: return hit
        time.sleep(1)
    (OUT / "stuck.txt").write_text("\n\n".join((*heard, adb("shell", "dumpsys", "accessibility", check=False), adb("shell", "dumpsys window | grep -E 'mCurrentFocus|mFocusedApp|mObscuring'", check=False), adb("shell", "top -b -n 1 -m 12", check=False), adb("logcat", "-d", "-v", "time", "-t", "1500", check=False))), encoding="utf8")
    print("읽기:", heard[0], len(heard[1]), flush=True); shot("stuck"); logs(); raise SystemExit(f'{time.time() - begin:.0f}초 동안 화면을 {good}번 읽었지만 "{pattern}"이 없었다. 화면의 글: {[n[0] for n in seen]}')


def words():
    """지금 읽히는 글. 못 읽었으면 다시 읽는다."""
    for _ in range(80):
        got = [n[0] for n in nodes()]
        if got: return got
        time.sleep(1)
    shot("stuck"); raise SystemExit(f"화면의 글을 읽지 못했다: {heard[0]}")


def tap(pattern, seconds=60, pick=-1): label, x, y = wait(pattern, seconds)[pick]; adb("shell", "input", "tap", str(x), str(y)); print("눌렀다:", label.replace("\n", " "), flush=True)


def front(): return adb("shell", "dumpsys window | grep mCurrentFocus", check=False)


def start():
    """앱을 켜고 앞에 머무는지 본다. 갓 켠 에뮬레이터는 홈 화면이 뒤늦게 떠서 앱을 덮기도 한다."""
    for _ in range(6):
        adb("shell", "am", "start", "-W", "-n", f"{PKG}/.renew.MainActivity")
        time.sleep(5)
        if PKG in front(): return
        if "Not Responding" in front():  # 막기 전에 이미 떠 있던 홈 화면의 창
            for _, x, y in [n for n in nodes() if n[0] == "Wait"]: adb("shell", "input", "tap", str(x), str(y))
        print("앱이 앞에 없어 다시 부른다:", front().strip()[-90:], flush=True)


def logs():
    log = adb("logcat", "-d", "-v", "time"); (OUT / "logcat.txt").write_text("\n".join(l for l in log.splitlines() if re.search(r"wildhaven|AndroidRuntime|libEGL|Haven|emuglGLESv2", l)), encoding="utf8")
    bad = [l for l in log.splitlines() if re.search(r"ANR in " + PKG, l) or "FATAL EXCEPTION" in l and PKG in log[log.index(l):][:600]]
    if bad: raise SystemExit("기록에 오류가 있다:\n" + log[log.index(bad[0]):][:3500])


# ─── 0.8.0의 저장 형식(DataStore Preferences, 프로토콜 버퍼)을 그대로 읽고 쓴다 ───
def varint(v):
    v &= (1 << 64) - 1; out = b""
    while True:
        b = v & 127; v >>= 7; out += bytes([b | (128 if v else 0)])
        if not v: return out
def field(n, kind, data): return varint(n << 3 | kind) + (varint(len(data)) + data if kind == 2 else data)
def encode(save):
    out = b""
    for k, (kind, v) in save.items():
        value = {"bool": lambda: field(1, 0, varint(int(v))), "int": lambda: field(3, 0, varint(v)), "long": lambda: field(4, 0, varint(v)), "str": lambda: field(5, 2, v.encode()), "double": lambda: field(7, 1, struct.pack("<d", v))}[kind]()
        out += field(1, 2, field(1, 2, k.encode()) + field(2, 2, value))
    return out
def decode(data):
    """필드 번호, 종류, 값의 줄. 담긴 메시지는 그대로 돌려준다."""
    i = 0; out = []
    def number():
        nonlocal i; v = shift = 0
        while True:
            b = data[i]; i += 1; v |= (b & 127) << shift; shift += 7
            if b < 128: return v
    while i < len(data):
        key = number(); kind = key & 7
        if kind == 0: v = number()
        elif kind == 1: v = data[i:i + 8]; i += 8
        elif kind == 5: v = data[i:i + 4]; i += 4
        else: n = number(); v = data[i:i + n]; i += n
        out.append((key >> 3, v))
    return out
def read_save():
    got = {}
    for _, entry in decode(adb("exec-out", "cat", SAVE, raw=True)):
        name, value = dict(decode(entry)).values(); (which, v), = decode(value)
        got[name.decode()] = bool(v) if which == 1 else v.decode() if which == 5 else struct.unpack("<d", v)[0] if which == 7 else v
    return got
def counts(text): return {e.split(":")[0]: int(e.split(":")[1]) for e in text.split("|") if e}
def animals(text): return {e.split(":")[0]: e.split(":")[1:] for e in text.split("|") if e}
def place(path, data):
    """0.8.0이 만들어 둔 파일의 내용만 바꾼다. 임자와 권한은 그대로 남는다."""
    (OUT / "push.bin").write_bytes(data); adb("push", str(OUT / "push.bin"), "/data/local/tmp/push.bin"); adb("shell", f"cat /data/local/tmp/push.bin > {path} && rm /data/local/tmp/push.bin"); (OUT / "push.bin").unlink()
def at_home():
    """골짜기가 다시 불러오지 않고 그대로 있는지. 창이 바뀌는 동안에는 시스템 창이 먼저 읽히기도 해서 몇 번 본다."""
    for _ in range(4):
        got = words(); print("읽은 글:", got[:14], flush=True)
        if [w for w in got if "물이 돌아오는 골짜기" in w or "골짜기가 살아났어요" in w]: return False
        if [w for w in got if re.search("^돌봄$|만에 돌아왔어요", w)]: return True
        time.sleep(2)
    return False
def wide(): i = shot("turning"); return i.width > i.height
def lie_down():
    """정말 눕혀졌는지 본다. 화소를 줄여 둔 에뮬레이터는 돌리라는 말을 듣지 않기도 해서, 그때는 화면을 넓적하게 바꾼다."""
    if not wide(): print("돌리기가 듣지 않아 화면 크기를 바꾼다", flush=True); adb("shell", "wm", "size", "1600x720"); time.sleep(15)
    need(wide(), "화면이 누웠다")
def need(ok, text):
    if not ok: shot("stuck"); raise SystemExit("어긋났다: " + text)
    print("맞다:", text, flush=True)


if f"package:{PKG}" in adb("shell", "pm", "list", "packages", PKG).split(): raise SystemExit("앱이 이미 깔려 있어 멈춘다")
adb("root"); time.sleep(4); adb("wait-for-device"); adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
# 에뮬레이터는 그림을 CPU로 그려 제 해상도에서는 한 장에 1초쯤 걸리고, 그러면 uiautomator가 기다리는 1초 안에 창 목록이 차지 않아 빈손으로 돌아온다.
# 화면의 dp 크기(411 x 914)는 그대로 두고 화소만 줄인다.
adb("shell", "wm", "size", "720x1600"); adb("shell", "wm", "density", "280"); time.sleep(3)
for _ in range(40):  # 홈 화면이 자리 잡을 때까지
    if "auncher" in front(): break
    time.sleep(3)
time.sleep(10)
try:
    adb("logcat", "-c")
    # 배포된 0.8.0: 켜서 저장을 만들게 하고, 한참 가꾼 저장을 그 자리에 넣어 0.8.0이 직접 읽고 다시 적게 한다.
    adb("install", "-g", OLD); print("옛 판", re.search(r"versionName=\S+", adb("shell", "dumpsys", "package", PKG))[0], flush=True)
    start(); wait("설정", 120); time.sleep(6); shot("1-old-fresh"); adb("shell", "am", "force-stop", PKG)
    # 탐사는 0.8.0에서 실제로 나올 수 있는 값이어야 한다: 수달을 꼼꼼히 찾으면 6분(150초 x 2.4). 더 먼 때는 앞선 시계로 보고 1.0.0이 당긴다.
    now = int(adb("shell", "date", "+%s")) * 1000; hour = 3_600_000
    place(SAVE, encode({
        "care_point": ("double", 2_345_678.0), "sanctuary_level": ("int", 9), "last_saved_at": ("long", now - 2 * hour),
        "protected_animals": ("str", f"rabbit_001:20:{now - 90 * hour}:{now - 60 * hour}|fox_001:20:{now - 80 * hour}|deer_001:7:{now - 70 * hour}|hedgehog_001:5:{now - 40 * hour}|mandarin_001:3:{now - 9 * hour}"),
        "discovered_animal_ids": ("str", "rabbit_001|fox_001|deer_001|hedgehog_001|mandarin_001"), "unlocked_habitat_ids": ("str", "forest_001|wetland_001"), "onboarding_completed": ("bool", True), "last_daily_bonus_claimed_at": ("long", now - hour),
        "facilities": ("str", "shrub:60|path:40|clinic:26|reed:12"), "traces": ("str", "otter_001:2|squirrel_001:2"), "expedition": ("str", f"otter_001:true:{now + 360_000}"), "goal_index": ("int", 15), "lights_collected": ("long", 812),
    }))
    prefs = f"{HOME}/shared_prefs"; owner = adb("shell", f"stat -c %u:%g {HOME}").strip(); day = now // 86_400_000
    adb("shell", f"mkdir -p {prefs}")
    place(f"{prefs}/store.xml", f'<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="noads" value="true" /><long name="extras_day" value="{day}" /><int name="extras_used" value="4" /></map>'.encode())
    place(f"{prefs}/settings.xml", b'<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="music" value="false" /></map>')
    adb("shell", f"chown {owner} {prefs} {prefs}/*.xml; chmod 771 {prefs}; chmod 660 {prefs}/*.xml; restorecon -R {prefs}")
    start(); wait("만에 돌아왔습니다", 90); time.sleep(2); shot("2-old-returns"); adb("shell", "input", "keyevent", "4"); time.sleep(6); shot("3-old-home"); adb("shell", "am", "force-stop", PKG); before = read_save()
    need(before["last_saved_at"] > now, "0.8.0이 이 저장을 읽고 스스로 다시 적었다"); print(before, flush=True)

    # 기록은 그대로 둔 채 그 위에.
    adb("install", "-r", "-g", NEW); print("새 판", re.search(r"versionName=\S+", adb("shell", "dumpsys", "package", PKG))[0], flush=True)
    start(); shot("4-new-waking"); wait("The valley has come alive", 240); time.sleep(2); view = shot("5-new-welcome"); logs()
    need(ImageStat.Stat(view.crop((0, 0, view.width, view.height // 2))).stddev[1] > 12, "골짜기가 기기에서 그려졌다")
    time.sleep(3); after = read_save()
    need(after["care_point"] >= before["care_point"], f"보호 포인트 {before['care_point']:.0f} → {after['care_point']:.0f}")
    for k in ("sanctuary_level", "facilities", "traces", "goal_index", "discovered_animal_ids", "unlocked_habitat_ids", "expedition"): need(after[k] == before[k], f"{k} 그대로")
    need(after["lights_collected"] >= before["lights_collected"], "모은 빛의 수"); a, b = animals(before["protected_animals"]), animals(after["protected_animals"])
    need(list(a) == list(b) and all(a[k][:2] == b[k][:2] for k in a) and a["rabbit_001"][2] == b["rabbit_001"][2], "동물, 회복 단계, 돌아간 때")
    tap("^Continue$"); wait("^Care$", 60); time.sleep(3); shot("6-new-home")

    # 쓰던 대로 된다: 돌보고, 돌려보내고, 가꾸고, 다시 켜도 남는다.
    tap("^Care$"); wait("^Return$"); time.sleep(1); shot("7-care"); tap("^Care · \\d+$", pick=0); time.sleep(3); tap("^Return$"); wait("is home", 120); time.sleep(1); shot("8-returned"); tap("^Continue$")
    wait("^Restore$", 60); time.sleep(1); tap("^Restore$"); wait("Shrubs|restored"); time.sleep(1); shot("9-restore"); tap("^Close$"); time.sleep(1)
    # 탐사가 끝나는 순간 판이 짧아져 단추가 내려간다. 읽고 누르는 사이에 겹치지 않도록 끝난 것을 보고 닫는다(심어 둔 탐사는 6분이면 끝난다).
    tap("^Tracks$"); wait("^See what was found", 400); time.sleep(1); shot("10-tracks"); tap("^Close$"); time.sleep(1); tap("^Field guide$"); wait("^Met 7 / 17"); time.sleep(1); shot("11-guide"); need("Restore" not in words(), "도감 아래에 가려진 단추는 읽히지 않는다"); tap("^Close$"); time.sleep(1)
    tap("^Settings$"); wait("^Remove ads$"); wait("Bought"); need(True, "광고 제거 구매가 남아 있다"); shot("12-settings"); tap("^Close$"); time.sleep(4)
    adb("shell", "input", "keyevent", "3"); time.sleep(3); adb("shell", "am", "force-stop", PKG); last = read_save(); c = animals(last["protected_animals"])
    need(len(c["fox_001"]) > 2 and c["fox_001"][2].isdigit(), "여우가 야생으로 돌아갔다"); need(int(c["deer_001"][0]) > 7, "돌본 꽃사슴의 단계가 올랐다"); need(last["valley_seen"], "둘러보기는 한 번만")
    adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "ko-KR"); start(); wait("^돌봄$|만에 돌아왔어요", 240); time.sleep(3); shot("13-korean")
    need(not [w for w in words() if "골짜기가 살아났어요" in w or "물이 돌아오는 골짜기" in w], "다시 켜면 바로 골짜기다")
    adb("shell", "settings", "put", "system", "font_scale", "2.0"); time.sleep(8); need(at_home(), "글꼴을 키워도 골짜기를 다시 불러오지 않는다"); shot("14-korean-200"); adb("shell", "settings", "put", "system", "font_scale", "1.0")
    adb("shell", "settings", "put", "system", "accelerometer_rotation", "0"); adb("shell", "settings", "put", "system", "user_rotation", "1"); time.sleep(10); lie_down(); need(at_home(), "눕혀도 골짜기를 다시 불러오지 않는다"); shot("15-landscape"); adb("shell", "settings", "put", "system", "user_rotation", "0")
    print("\n".join(l for l in adb("shell", "dumpsys", "gfxinfo", PKG).splitlines() if re.search("Total frames|Janky frames:|percentile", l)), flush=True); logs(); print("덮어 깐 릴리스 빌드가 기록을 이어받아 끝까지 됐다", flush=True)
finally:
    adb("uninstall", PKG, check=False)
