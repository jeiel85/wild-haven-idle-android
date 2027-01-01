# 기술 설계 (1.0.0)

1.0.0 앞의 설계는 이 파일의 git 이력에 있다.

## 1. 스택

Kotlin 2.2 · Jetpack Compose(foundation) · OpenGL ES 3.0(직접 쓴 그리기) · Coroutines/Flow · DataStore Preferences · 수동 DI · Gradle Kotlin DSL · minSdk 26 / targetSdk 36 · JUnit, Robolectric

외부 게임 엔진이나 3D 라이브러리는 쓰지 않는다. 광고와 결제 라이브러리는 [MONETIZATION.md](MONETIZATION.md).

## 2. 구조와 책임

MVVM. 규칙은 안드로이드를 모르고, 그리는 쪽은 규칙을 모른다.

```text
app/src/main/java/com/jeiel85/wildhavenidle/
├── domain/        규칙. 생산·시설·탐사·쉼·소식·기록·목표. 안드로이드 의존 없음
├── data/          저장 모델, DataStore, GameRepository(모든 변경은 여기서 한 줄로 차례대로)
├── world/         골짜기. 땅·식물·물·빛·동물의 몸짓·카메라·연출과 셰이더. 안드로이드 의존 없음(Gl 인터페이스만)
├── view/          골짜기를 안드로이드 화면에 올리는 곳. DeviceGl(GLES30), Pace(기기 빠르기 재기), LiveWorld / StillWorld
├── renew/         Compose 화면, ViewModel, 소리
└── shop/          광고 제거 구매와 보상형 광고
tools/
├── desk/          같은 world 코드를 PC의 OpenGL로 돌려 그림과 영상으로 남긴다
├── world/         땅·식물·동물 모형을 굽는 파이썬, 진행을 재는 봇
├── audio/         소리를 합성하는 파이썬
└── device/        배포본 위에 새 빌드를 덮어 깔아 보는 점검
```

흐름: `GameRepository` → `HavenViewModel`(상태, 연출 차례 `Moment`, 짧은 알림 `Beat`) → `HavenApp` → `Outlooks.of(state)` → `World.sync(Outlook)`. 골짜기에서 일어난 일은 `Happening`(씨앗을 쓸었다, 동물을 눌렀다, 연출이 어디까지 갔다)으로 돌아온다.

## 3. 골짜기 그리기

- 에셋은 `assets/world/`에 있다: `land.bin`(높이·물·길), `flora.bin`(식물 모형과 심은 자리), `*.beast`(동물 모형과 뼈대), 잎·노이즈 결. 모두 `tools/world`가 만든다.
- 한 장의 순서: 그림자 → 물에 비친 모습 → 장면(HDR) → 물 → 빛 번짐 → 색과 노출. 식물은 거리마다 잎 수를 줄인다.
- `*.beast`의 삼각형은 털 있는 것이 앞, 눈·코·수염처럼 털 없는 것이 뒤에 모여 있다. 털을 겹쳐 그릴 때 뒤쪽은 한 번만 그린다(`Beast.furry`). 꼭짓점 색의 알파는 재질이다: 0.9 위는 눈알, 0.75는 젖은 코, 0.52~0.58은 눈꺼풀(감을 때 따라오는 정도), 0.3은 가까이서만 그리는 수염.
- 동물은 뼈대를 실시간으로 움직인다. 발은 땅에 붙고, 고개는 볼거리를 따라간다. 걸음·뛰기·물 마시기·풀 뜯기·앉기·눕기·자기·헤엄·날기를 섞는다.
- **느린 기기**: `Pace`가 가운데 단계에서 시작해, 바란 때에 맞춰 나오면 한 단계 올려 보고 밀리면 되돌아온다(다섯 단계, `settings/valley_detail`에 남김). 한 장에 드는 시간을 `glFinish`로 재지 않는다 — 한가한 그래픽 칩은 클럭을 낮춰 두어 좋은 기기도 벅차 보인다(Adreno 730에서 맨 아래 단계로 떨어진 것을 보고 바꿈). 뜨거워지면 1초에 30장으로 줄이고, 그래도 느려지면 한 단계 물러난다. 그래픽 칩이 없을 만큼 느리면 1초에 세 장만 그려 단추가 밀리지 않게 한다. 손을 25초 대지 않으면 초당 30장, 판이 덮고 있으면 15장.
- **그릴 수 없는 기기**(ES 3.0이 아니거나 오류·메모리 부족): `StillWorld`가 그림 한 장 위에서 같은 놀이를 이어 준다. 그리던 중에 막혀도 연출과 진행이 끊기지 않는다.

## 4. 시각과 정산

- 화면이 보일 때마다 자리 비운 동안을 정산하고, 보이는 동안에만 1초 틱이 돈다.
- 정산은 마지막 저장 시각부터 지금까지, 8~12시간까지. 시계를 되돌려 같은 구간을 다시 받을 수 없다. 앞선 시계로 남긴 쉼·탐사·돌아간 날은 정산할 때 지금으로 당겨, 시계를 바로잡은 뒤 동물이 멈춰 있지 않게 한다.
- 쉬는 시간과 소식, 탐사는 시각으로만 셈하므로 앱이 꺼져 있어도 흐른다. 알림은 보내지 않는다.

## 5. 저장

DataStore `game_state`와 SharedPreferences `settings`·`store`. 서버와 계정이 없다. 이름과 형식, 0.8.0에서 이어받는 방법은 [MIGRATION.md](MIGRATION.md) §5.

순간 기록의 사진은 앱 폴더(`files/sights/*.jpg`)에만 둔다. 사진첩에 넣지 않으므로 저장소 권한이 필요 없다.

## 6. 권한

| 권한 | 왜 |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE`, 광고 관련 | 고를 수 있는 보상형 광고 |
| `com.android.vending.BILLING` | 광고 제거 구매 |
| `VIBRATE`는 쓰지 않는다 | 진동은 화면의 햅틱으로 낸다 |

1.0.0에서 더한 권한은 없다.

## 7. 시험

| 무엇 | 어디서 |
|---|---|
| 규칙, 진행 속도, 생산이 줄지 않는지 | `HavenTest`, `GameRepositoryTest` |
| 0.8.0 저장·구매 이어받기 | `SaveInheritanceTest` |
| 느린 기기에서 물러나기 | `PaceTest` |
| 모든 화면을 열어 그리고, 보이는 글마다 뒤의 빛깔과 대비를 재기(작은 글씨 4.5, 큰 글씨 3.0 이상) | `ScreenGalleryTest` → CI 산출물 `screens` |
| 도감의 순간 51개를 골짜기에서 실제로 볼 수 있는지(마른 골짜기와 되살아난 골짜기, 낮과 밤, 회복 중과 야생) | `SightsInTheValleyTest` |
| R8 빌드를 배포된 0.8.0 위에 덮어 깔고 써 보기 | `.github/workflows/upgrade.yml`, `tools/device/upgrade_check.py` |
| 셰이더가 엄격한 ES 3.0 규칙에 맞는지 | `GLSL_DUMP=build/glsl bash tools/desk/desk.sh run …` 뒤에 `python tools/desk/strict.py build/glsl` |

Robolectric은 GL을 그리지 못하므로 화면 시험의 배경에는 `tools/desk`가 실제 코드로 그려 둔 그림(`app/src/test/resources/valley/`)을 깐다.

## 8. 릴리스 서명

릴리스 APK/AAB는 환경 변수로 넘긴 keystore로 서명한다: `ANDROID_RELEASE_KEYSTORE_PATH`, `ANDROID_RELEASE_KEYSTORE_PASSWORD`, `ANDROID_RELEASE_KEY_ALIAS`, `ANDROID_RELEASE_KEY_PASSWORD`. GitHub Actions는 Secrets의 `ANDROID_RELEASE_KEYSTORE_BASE64`를 임시 파일로 풀어 쓴다. 저장소에는 키도 비밀번호도 넣지 않는다.
