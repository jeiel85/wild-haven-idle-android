# Decisions

## 2026-12-27: Optional rewarded ads and one purchase

Decision:
고를 수 있는 보상형 광고(두 곳)와 광고 제거 1회 구매만 둔다. 구매자는 같은 덤을 광고 없이 받고, 하루 10번은 모두에게 같다.

Reason:
사용자 승인(2026-12-27 "수익화는 네 제안대로 진행해줘"). 강제 광고와 구조를 조건으로 거는 결제는 이 게임의 윤리 규칙과 맞지 않는다.

Impact:
`ads-mobile-sdk`, `billing` 의존성과 인터넷·광고 ID 권한이 생겼다. 배포 전 할 일은 `docs/MONETIZATION.md`.

---

## 2026-12-27: Living habitat overhaul

Decision:
첫 화면을 카드 목록에서 살아 있는 풍경으로 바꾸고, 규칙을 `domain/haven/Haven.kt` 한 곳에 모은다. 시설 이정표 ×2, 흔적 탐사, 야생 복귀 ×1.12를 성장의 뼈대로 쓴다. 광고·결제는 넣지 않았다(사용자의 결정을 기다림).

Reason:
사용자 지시(2026-12-27): 게임 스튜디오 수준의 그림과 훨씬 큰 재미. 이전 구조는 동물 5종을 모으고 나면 할 일이 없었다.

Impact:
저장 항목은 더하기만 했으므로 이전 저장 데이터가 이어진다. 진행 속도는 `HavenTest`의 가상 플레이 시험이 지킨다.

---

## 2026-05-13: Project identity

Decision:
Wild Haven Idle is defined as a wildlife sanctuary restoration idle simulation, not a virtual pet game.

Reason:
Reduce IP risk and establish an ethical, original theme.

Impact:
Avoid terminology such as Tamagotchi, egg, hatch, feed, evolution, and pet in user-facing text.

---

## 2026-05-13: MVP technical policy

Decision:
The MVP will be local-first and will not include login, cloud sync, ads, analytics, billing, external API, or network permission.

Reason:
Reduce implementation complexity, privacy risk, policy risk, and release friction for a solo developer.

Impact:
Use DataStore for local persistence. Do not add `android.permission.INTERNET` during MVP.

---

## 2026-05-13: Agent workflow

Decision:
Use an Automation First workflow with strict stop conditions.

Reason:
The project will be developed with AI coding agents, so explicit rules are required to avoid destructive commands, policy violations, secret leakage, and scope creep.

Impact:
AGENTS.md is the single source of truth for agent workflow rules.

---

## 2026-05-13: Android scaffold tooling

Decision:
Use Android Gradle Plugin 9.2.0 with Gradle Wrapper 9.4.1, JDK 17, and the stable Compose BOM 2026.04.01.

Reason:
These versions match the current official Android and Gradle compatibility guidance for a new Compose-based Android project.

Impact:
AGP 9 uses built-in Kotlin support, so the app module does not apply the deprecated `org.jetbrains.kotlin.android` plugin.

---

## 2026-05-13: MVP persistence implementation

Decision:
Use AndroidX Preferences DataStore 1.2.1 for the first MVP save/load implementation.

Reason:
The MVP state is small, local-only, and does not require schema migration before public release.

Impact:
GameState is persisted locally without network permission, login, cloud sync, or external API integration.

---

## 2026-05-13: Release signing storage

Decision:
Store the Android release keystore outside the repository and inject signing material through GitHub Actions Secrets.

Reason:
Release keys are sensitive and must not be committed to Git, while local and CI builds must use the same signing identity.

Impact:
Local backup path is `D:\Project\wild-haven-idle-release-backup\20260513-132122`. Repository secrets are `ANDROID_RELEASE_KEYSTORE_BASE64`, `ANDROID_RELEASE_KEYSTORE_PASSWORD`, `ANDROID_RELEASE_KEY_ALIAS`, and `ANDROID_RELEASE_KEY_PASSWORD`.

---

## 2026-05-13: App icon identity

Decision:
Use a forest sanctuary shield with leaf and rescued wildlife silhouettes as the first launcher icon.

Reason:
The icon communicates sanctuary restoration and wildlife protection without referencing electronic pet devices or third-party IP.

Impact:
The generated source image is tracked under `docs/assets/wild-haven-icon-source.png`, with launcher PNGs derived into `mipmap-*` resources.

---

## 2026-05-23: Simplified launcher icon

Decision:
Replace the detailed photo-like launcher icon with a simpler geometric sanctuary shield and single large leaf mark.

Reason:
The previous icon carried the right identity but had too many background and animal details for small Android launcher sizes. The simplified mark keeps the sanctuary/leaf identity while improving readability.

Impact:
`docs/assets/wild-haven-icon-source.png` and all `mipmap-*` launcher PNGs are regenerated from the simplified source. Animal silhouettes are no longer part of the launcher icon and remain represented inside the app UI instead.

---

## 2026-12-25: Launcher icon redrawn as a resting fox, shipped as an adaptive icon

Decision:
Replace the geometric shield-and-leaf launcher icon with a red fox cub asleep on a large leaf beside a sprout, on a flat forest-green ground, and ship it as an adaptive icon (`mipmap-anydpi-v26`).

Reason:
In the 2026-12-25 Play audit the owner had the icons of 11 apps redrawn to one standard: a full-bleed square in one flat colour, no text, one subject in the centre. This app also had only PNG mipmaps and no adaptive icon although `minSdk` is 26.

Impact:
The picture as drawn is kept in `art/icon-1024.png`. The launcher uses `drawable-nodpi/ic_launcher_art.webp` over `@color/ic_launcher_art_bg`; the density PNGs and the GitHub Pages copies (`docs/assets/wild-haven-icon-source.png`, `docs/favicon.png`) are redrawn from it. `docs/ART_DIRECTION.md` §7 no longer requires the shield motif, and the app icon is managed apart from the in-game illustration series lock in §8.1. The Play listing graphics under `store-graphics/` still show the previous shield mark until the listing is updated.

---

## 2026-12-26: Return to the wild (v0.7.0)

Decision:
An animal at recovery stage 20 can be returned to the wild once. It costs nothing, cannot be undone, and has no confirmation dialog. The animal stays in `protectedAnimals` with `returnedToWildAt` set, so its production bonus and the unlock rules that count protected animals are unchanged.

Reason:
The screens already said a returned animal "still watches over the sanctuary" and counted "자연 복귀 완료", but no code path produced that state. Removing the animal's production would punish the player for finishing an animal and change the balance, which was out of scope.

Impact:
`GameRepository.returnToWild`, `RecoveryStage.RETURNED_TO_WILD` mapping in `renew/DomainMapping.kt`.

Data migration record (AGENTS.md §11):

```text
변경 전 구조: protected_animals = "animalId:recoveryStage:protectedAt" 를 "|" 로 이은 문자열
변경 후 구조: 야생으로 돌아간 동물만 네 번째 필드 추가 "animalId:recoveryStage:protectedAt:returnedToWildAt"
마이그레이션 방법: 없음. 네 번째 필드는 선택이며 없으면 회복 중으로 읽는다. 돌아가지 않은 동물은 기존 세 필드 그대로 저장한다.
실패 시 동작: 네 번째 필드가 숫자가 아니면 회복 중으로 읽는다(동물과 회복 단계는 유지).
롤백 가능 여부: 가능. v0.6.5 이하는 앞의 세 필드만 읽으므로 새 저장 데이터를 그대로 읽는다(복귀 표시만 사라짐).
검증 방법: ProtectedAnimalCodecTest (이전 형식 읽기, 왕복, 손상된 네 번째 필드)
```

---

## 2026-12-26: Light colour scheme only (v0.7.0)

Decision:
The app always uses the light colour scheme and light system bar style, regardless of the system dark mode.

Reason:
Most cards, backgrounds and text colours in `renew/MainActivity.kt` are fixed light-scheme values. Following the system dark mode put light text on white cards. Moving every fixed colour to `colorScheme` roles is a redesign, not a defect fix.

Impact:
`renew/ui/theme/Theme.kt` no longer has a dark scheme or dynamic colour. A real dark theme needs the fixed colours moved to scheme roles first.

---

## 2026-12-26: Offline settlement on every return to the screen (v0.7.0)

Decision:
Away time is settled every time the activity reaches STARTED, and the 1-second tick runs only while STARTED. The reward popup is shown only when the absence is at least 60 seconds and the reward at least 1 point.

Reason:
Settlement ran once per ViewModel, so a process frozen in the background and resumed lost that time. Without a threshold, a rotation or a quick app switch would show a popup for a fraction of a point.

Impact:
`WildHavenViewModel.runWhileVisible`, `GameRepository.settleOfflineReward`, `OfflineSettlement`.

---

## 2027-01-02: 골짜기를 직접 그린다 (v1.0.0)

결정:
첫 화면의 그림 석 장을 OpenGL ES 3.0으로 실시간으로 그리는 3D 골짜기로 바꾼다. 게임 엔진이나 3D 라이브러리는 넣지 않는다. 땅·식물·동물은 `tools/world`의 파이썬이 수식으로 빚어 굽는다.

대안:
- Unity·Godot: 앱이 40~60MB 커지고, Compose 화면·구매·저장을 다시 써야 한다.
- libGDX: 화면 밖 그리기와 그림자, 물 비침을 어차피 직접 써야 해서 얻는 것이 적다.
- 그림을 여러 겹 움직이기: 동물이 스스로 걷고 시각이 바뀌는 것을 만들 수 없다.

영향:
- `world/`는 안드로이드를 모른다. 그래서 같은 코드를 PC에서 돌려(`tools/desk`) 아이콘, 초상화, 스토어 그림, 시험의 배경을 찍는다.
- 느린 기기는 `Pace`가 재서 단계를 낮추고, 그릴 수 없는 기기는 `StillWorld`로 같은 놀이를 한다.

---

## 2027-01-02: 돌본 동물은 쉬어야 한다 (v1.0.0)

결정:
돌봄 사이에 쉬는 시간을 둔다. 다섯 번까지 쌓이고, 곁에 있으면 열 배 빨리 간다. 광고나 구매로는 줄일 수 없다.

이유:
0.8.0을 봇으로 재 보니 6일이면 모든 것이 끝나고, 돌봄은 포인트로 사는 일이었다([BALANCE.md](../docs/BALANCE.md) §0.1). 회복을 돈으로 당기게 하면 동물의 회복을 볼모로 삼는 구조가 된다.

영향:
저장의 동물 항목에 `restFrom`이 생긴다. 0.8.0에서 이어받은 동물은 다 쉰 상태로 시작한다.

---

## 2027-01-02: 의존성에서 Material 3와 Roborazzi를 뺀다 (v1.0.0)

결정:
화면은 Compose foundation만으로 그린다. 화면 시험은 Roborazzi 대신 Robolectric의 PixelCopy로 찍는다.

이유:
- 잎 모양 판과 단추, 나뭇가지 진행 표시에 Material 부품을 쓰지 않는다. 앱 크기도 준다.
- 글의 대비를 재려면 같은 화면을 글이 있을 때와 없을 때 두 번 찍어 견줘야 한다. 그림 비교 도구는 필요 없다.

---

## 2027-01-02: 아이콘은 게임 속 여우 (v1.0.0)

결정:
잎 위에 잠든 여우 그림을 게임의 그리기 코드로 찍은 붉은여우로 바꾼다(`store-graphics/icons.py`). 여우라는 정체성은 잇는다. 안드로이드 13의 테마 아이콘용 한 빛깔 그림도 넣는다.

영향:
Play Console의 스토어 아이콘도 새 버전을 낼 때 함께 바꿔야 한다.
