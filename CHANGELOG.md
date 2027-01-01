# CHANGELOG.md

## v1.0.0 - 2027-01-02

처음부터 다시 만든 판. 저장 데이터와 구매는 이어집니다.

### Added
- 첫 화면이 살아 있는 골짜기가 됩니다. 숲과 습지와 산이 한 땅으로 이어지고, 손가락으로 밀어 걸어 다닙니다. 시각은 기기의 시계를 따라 새벽·낮·저녁·밤으로 바뀝니다.
- 열일곱 동물이 제 걸음으로 걷고, 뛰고, 물을 마시고, 쉬고, 잡니다. 나을수록 걸음이 가벼워지고 다니는 곳이 넓어집니다.
- 곁에 있기: 동물을 눌러 지켜봅니다. 곁에 있으면 열 배 빨리 쉽니다.
- 순간 기록 51개: 동물마다 정해진 세 가지 모습을 사진으로 남깁니다.
- 야생에서 온 소식 51개: 돌아간 동물이 짝을 만나고 새끼를 낳아 골짜기에 나타납니다.
- 구조, 돌려보내기, 서식지 열기, 마무리의 연출. 지금의 골짜기에서 지금의 빛으로 나오고, 건너뛸 수 있습니다.
- 물소리, 낮과 밤의 소리. 설정에서 따로 끌 수 있습니다.
- 눕힌 화면에서는 판이 옆에서 들어와 동물을 가리지 않습니다.

### Changed
- 돌본 동물은 쉬어야 다음 돌봄을 받습니다. 다섯 번까지 쌓이므로 하루에 몇 번 들러도 됩니다.
- 흔적 탐사를 서식지마다 한 곳씩, 모두 세 곳까지 함께 보냅니다.
- 처음 30분에 새 일이 고르게 오도록 차례와 값을 다시 정했습니다.
- 목표 33개, 시설·동물의 값과 도감 글을 다시 썼습니다.
- 글꼴을 Paperlogy와 Pretendard로 바꾸고, 모든 화면의 글씨 대비를 시험으로 지킵니다.
- 앱 아이콘이 새 골짜기의 붉은여우로 바뀝니다.
- 기기에 보이는 앱 이름이 `와일드 헤이븐`이 됩니다. 한국어가 아닌 기기에서는 `Wild Haven`입니다.

### Fixed
- 광고를 보는 동안 탐사가 먼저 끝나면 시간을 줄이지 못하던 문제. 곧 돌아올 탐사에는 광고를 권하지 않고, 줄이는 몫은 단추를 누른 때를 기준으로 셈합니다.
- 기기 시계를 앞당겼다가 바로잡으면 나가 있던 탐사가 오래 돌아오지 않던 문제.
- 나중에 승인되는 결제가 앱을 완전히 껐다 켜야 적용되던 문제. 이제 앱으로 돌아올 때마다 확인합니다.

### Removed
- 이전의 동물·풍경 그림과 네모난 카드 화면.

### Performance
- 기기의 빠르기를 재서 그림을 다섯 단계 가운데 하나로 맞춥니다. 그릴 수 없는 기기에서는 그림 한 장 위에서 같은 놀이를 이어 갑니다.

## v0.8.0 - 2026-12-27

전면 개편. 저장 데이터는 이어집니다.

### Added
- 서식지 습지와 산. 동물을 모으고 보호 포인트를 써서 엽니다.
- 시설 9종. 10·25·50레벨처럼 정해진 레벨마다 생산이 두 배가 됩니다.
- 구조 신호: 탐사를 보내 흔적을 모으면 새 동물을 만납니다. 고슴도치부터 반달가슴곰까지 12종 추가, 모두 17종.
- 떠다니는 빛: 손가락으로 훑어 모으고, 이어 모을수록 값이 커집니다. 가끔 나비 떼가 지나가면 30초 동안 다섯 배.
- 목표 29개와 보상.
- 고를 수 있는 보상형 광고 두 곳(자리를 비운 동안의 포인트 한 번 더, 남은 탐사 시간 절반)과 광고 제거 구매. 띠 광고와 전면 광고는 없습니다.
- 효과음 12개와 배경 음악, 진동. 설정에서 따로 끌 수 있습니다.

### Changed
- 첫 화면이 동물이 사는 풍경으로 바뀌었습니다. 가꿀수록 메마른 땅이 풍성해집니다.
- 모든 동물·풍경·아이콘 그림을 새로 그렸습니다.
- 야생으로 돌려보낸 동물 한 마리마다 전체 생산이 1.12배가 됩니다.
- 회복 지원 값이 단계마다 1.42배로 오릅니다(이전: 단계^1.45).
- 큰 수를 만·억·조로 표시합니다.
- 가로 화면과 태블릿에 맞춘 배치.

### Removed
- 첫 실행 안내 3단계. 화면 안의 짧은 안내로 대신합니다.

## v0.7.0 - 2026-12-26

2026-12-25 완성도 점검에서 확인된 새 화면(`renew.MainActivity`)의 미완성 동작을 고친 버전. 새 콘텐츠·밸런스 변경·의존성 변경 없음.

### Added
- 야생 복귀: 회복 20단계를 마친 동물의 "야생 복귀 동행" 버튼이 실제로 동작함. 돌아간 동물은 "야생 복귀 완료"로 표시되고 홈의 "자연 복귀 완료" 수에 잡히며, 초당 보호 포인트 기여와 해금 조건 계산에는 그대로 포함됨. 비용 없음, 되돌릴 수 없음.
- 설정 화면에 데이터 초기화(확인 대화상자 포함).
- 첫 실행 안내 3단계. 저장 데이터의 `onboardingCompleted`로 한 번만 표시하며, 데이터 초기화 뒤에는 다시 나옴.
- 동물 일러스트 5종과 서식지 그림(`drawable-nodpi/wh_*`)을 홈·관찰 기록·도감·서식지 화면에 사용.

### Changed
- 오프라인 정산을 앱 시작 때 한 번이 아니라 화면이 다시 보일 때마다 실행. 1초 틱은 화면이 보이는 동안에만 돎. 자리 비움이 1분 미만이거나 보상이 1 미만이면 팝업 없이 포인트만 더함.
- 홈 가운데 동물을 숲토끼 고정에서 "아직 회복 중인 동물 가운데 먼저 합류한 동물"로 변경.
- 배색을 밝은 색 하나로 고정하고 시스템 바 아이콘도 어둡게 고정.
- "준비 중" 서식지 카드 3개를 버튼·레벨·기여량 없는 흐린 안내 카드로 변경.
- `SANCTUARY STATUS`, `RECOVERY JOURNEY`, `OBSERVATION` 표기를 한국어로 변경.

### Fixed
- "야생 복귀 동행" 버튼을 눌러도 아무 일도 일어나지 않던 문제.
- 백그라운드에서 프로세스가 멈췄다가 다시 살아나면 그 사이 생산분이 사라지던 문제.
- 회복 지원 버튼이 실제 비용이 아니라 25포인트 고정 기준으로 켜져, 눌러도 반응이 없거나 살 수 있는데 꺼져 있던 문제.
- 동물 카드의 "초당 +x"가 회복 단계와 무관하게 기본값으로 표시되던 문제.
- 화면을 회전하면 첫 탭으로 돌아가던 문제.
- 시스템 다크 모드에서 흰 카드 위 글자가 밝은 색이 되어 읽을 수 없던 문제.
- 해금 안내가 "누적"이라고 적었지만 실제 규칙은 현재 보유량 기준이던 문구, "동伴자" 오타.

### Removed
- 동작하지 않던 배경음·진동·알림 설정 스위치.
- 누를 수 있는 것처럼 보이던 Fresh Water / Forest Bed / Native Diet 칩.
- 버전을 확인하지 않고 "최신"이라 표시하던 설정 화면 배지.

### Build / CI
- `versionCode` 12 → 13, `versionName` 0.6.5 → 0.7.0
- 한국어/영어 출시 노트: `store-release-notes/v0.7.0.txt`
- 단위 테스트 추가: `ProtectedAnimalCodecTest`, `OfflineSettlementTest`, `DomainMappingTest`, `GameRepositoryTest`(야생 복귀·복귀 시 정산).

### Documentation
- 저장 형식 변경 기록과 야생 복귀·밝은 배색 고정 결정을 `.agent/decisions.md`에 추가.
- README, `docs/GAME_DESIGN.md`, `docs/TECH_SPEC.md`를 야생 복귀·정산 시점·저장 항목 기준으로 갱신.

### Verification
- PR #9의 GitHub Actions `Android CI` 성공(run 51840361532, 코드 커밋 `b06f7ba`): `./gradlew test`, `assembleDebug`, 서명된 `assembleRelease bundleRelease`.
- 로컬 Gradle 빌드와 기기/에뮬레이터 확인은 하지 않음(작업 PC 램 부족). 화면 표시와 동작은 기기에서 확인되지 않음.

## v0.6.5 - 2026-12-25

### Changed
- 앱 런처 아이콘을 큰 잎 위에서 잠든 붉은여우와 새싹 그림으로 교체. 적응형 아이콘(`mipmap-anydpi-v26`)을 처음 넣어, Android 8 이상 런처가 원형·둥근 사각형 등 자기 모양으로 잘라 표시함. 밀도별 PNG(`mipmap-*`)도 같은 그림으로 다시 만듦.
- GitHub Pages와 README에 보이는 아이콘(`docs/assets/wild-haven-icon-source.png`, `docs/favicon.png`)을 같은 그림으로 교체. Pages 파비콘은 첫 버전의 사진풍 아이콘으로 남아 있었음.

### Fixed
- 1초 패시브 틱과 보호구역 업그레이드·회복 지원·일일 보너스가 동시에 저장될 때 늦게 끝난 쪽이 옛 상태로 덮어써 레벨·차감·수령 기록이 사라지거나 중복되던 경쟁 상태를 저장소 단위 잠금으로 막음.
- 저장 데이터 읽기 중 일시적인 I/O 오류가 나면 초기 상태를 읽은 것으로 보고 그 값으로 저장해 진행 상황을 덮어쓸 수 있던 경로를 막음. 오류가 난 동작만 건너뛰고 앱은 계속 실행되며, 1초 패시브 틱은 다음 초에 다시 시도함.
- 기기 시계를 앞당겨 오프라인 보상을 받은 뒤 되돌리고 다시 앞당겨 8시간 보상을 반복해서 받을 수 있던 문제를, 마지막 저장 시각을 뒤로 돌리지 않는 방식으로 막음.
- 손상된 저장 시각으로 경과 시간 계산이 Long 오버플로되면 오프라인 보상이 음수로 계산되던 경계 조건을 수정.

### Build / CI
- `v*` 태그(또는 수동 실행)로 Play용 AAB를 빌드해 Play `alpha`(비공개 테스트) 트랙에 올리는 `Play release` 워크플로 추가. GitHub 환경 `play`에서 실행되며, 이 환경은 `main` 브랜치와 `v*` 태그에서만 쓸 수 있음.
- `Android Release`와 `Android CI`가 AAB를 GitHub Release와 artifact에 올리지 않고 APK만 올리도록 변경.
- `versionCode` 11 → 12, `versionName` 0.6.4 → 0.6.5
- 한국어/영어 출시 노트: `store-release-notes/v0.6.5.txt`

### Documentation
- 앱 아이콘 방향과 에셋 출처 기록을 새 아이콘 기준으로 갱신(`docs/ART_DIRECTION.md` §7·§9·§11, `docs/ASSET_LICENSES.md`). 생성 프롬프트는 `docs/assets/prompts/wh_app_icon.txt`에 보관.
- Play 등록정보용 `store-graphics/`의 아이콘과 기능 그래픽은 이번에 바꾸지 않아 이전 방패 아이콘 그대로임.
- README 현재 버전을 `0.6.5`로 갱신하고, GitHub Release에는 APK만 올라가므로 Release 배지 문구를 `APK`로 정정.

### Verification
- PR #7의 GitHub Actions `Android CI` 성공(run 51730118537): `./gradlew test`, `assembleDebug`, 서명된 `assembleRelease bundleRelease`.
- 로컬 Gradle 빌드와 기기/에뮬레이터에서의 런처 아이콘 표시 확인은 하지 않음.

## v0.6.4 - 2026-05-27

### Documentation
- GitHub Pages와 README의 저장소/Release 링크를 실제 공개 저장소 `wild-haven-idle-android` 기준으로 정정.
- README 상단에 Pages, 개인정보처리방침, 최신 Release, 스토어 그래픽 자료 링크를 모아 최신 공개 표면을 한눈에 확인할 수 있도록 정리.
- GitHub Pages 랜딩 페이지에 개인정보처리방침 링크와 절대 Open Graph URL을 추가하고, 최신 단순화 아이콘 설명과 맞지 않던 대체 텍스트를 갱신.
- 아직 공개되지 않은 Google Play URL은 404로 확인되어 다운로드 CTA에서 제거하고, 스토어 준비 자료 링크로 대체.
- GitHub 저장소 토픽을 Android, Kotlin, Jetpack Compose, Material 3, idle game, local-first, DataStore, GitHub Pages, Play Store 등 현재 앱 성격에 맞게 채움.

### Changed
- 앱 런처 아이콘을 한 단계 더 단순화. 배경 글로우, 내부 선, 보조 곡선 요소를 제거하고 단색 배경 + 방패 외곽 + 큰 잎 심볼만 남겨 48dp 수준에서도 형태가 덜 뭉치도록 조정.
- Play Console용 512px 앱 아이콘과 기능 그래픽을 최신 경량 아이콘 원본에서 재생성해 업로드 파일 크기를 줄임.

### Build / CI
- GitHub Pages가 `/docs` 정적 페이지를 Jekyll로 처리하다 `jekyll-github-metadata`의 GitHub API 인증 오류로 실패할 수 있어, `docs/.nojekyll`을 추가해 정적 파일 그대로 배포하도록 조정.

### Documentation
- Play Console에 바로 올릴 현재 그래픽 묶음을 `store-graphics/play-console-current/`에 정리하고 README에 업로드 경로를 추가.

### Build / CI
- `versionCode` 10 → 11, `versionName` 0.6.3 → 0.6.4
- 한국어/영어 확인용 출시 노트: `store-release-notes/v0.6.4.txt`

### Verification
- 최신 릴리즈 AAB와 로컬 재빌드 AAB의 manifest에서 launcher Activity가 `com.jeiel85.wildhavenidle.renew.MainActivity`임을 확인.
- `./gradlew :app:test assembleDebug bundleRelease` 성공.
- 로컬 AAB manifest에서 `versionCode` 11, `versionName` 0.6.4 확인.
- 로컬 AAB는 release signing 환경변수 없이 생성되어 unsigned이며, 배포용 signed AAB는 GitHub Actions `Android Release`에서 생성 예정.

## v0.6.3 - 2026-05-23

### Changed
- 앱 런처 아이콘을 더 단순한 보호구역 방패 + 큰 잎 실루엣 중심 그래픽으로 교체. 기존 사진풍 배경, 동물 실루엣, 세부 풍경을 제거해 작은 홈 화면 아이콘 크기에서도 형태가 더 또렷하게 보이도록 조정.
- `docs/assets/wild-haven-icon-source.png` 원본과 `mipmap-*`의 `ic_launcher.png` / `ic_launcher_round.png`를 동일한 새 원본에서 재생성.

### Documentation
- 앱 아이콘 에셋 출처와 분류를 새 직접 생성 그래픽 기준으로 갱신.
- README 현재 버전을 `0.6.3`으로 갱신.

### Build / CI
- `versionCode` 9 → 10, `versionName` 0.6.2 → 0.6.3
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.6.3.txt`

### Verification
- `./gradlew :app:test` 성공
- `./gradlew :app:assembleDebug` 성공
- `./gradlew :app:bundleRelease` 성공
- `jarsigner -verify app-release.aab` 성공 (`-strict`는 self-signed release 인증서 경고로 실패하므로 일반 검증 결과를 기록)
- GitHub Actions `Android CI` / `Android Release` 성공, GitHub Release `v0.6.3`에 APK/AAB 업로드 확인

## v0.6.2 - 2026-05-23

### Changed
- 관찰 기록 카드의 "조용한 안식 제공" 버튼 라벨이 *실제 도메인 비용*(`BalanceCalculator.calculateRecoverySupportCost`)으로 표시. 이전엔 mock의 "🐾 25"가 고정되어 있어 실제 비용과 어긋났음.
- 잠긴 동물 카드(`LockedAnimalDiscoveryCard`)의 mock "비용 + 흔적 발견" 버튼을 *자동 unlock 조건 안내 텍스트* + "관찰 중" 배지로 교체. `UnlockCondition`별 한국어 매핑(보호 포인트 누적 / 특정 동물 회복 단계 도달 / 초당 생산량 도달 / 보호 동물 누적 수). 도메인은 원래 조건 자동 unlock이라 사용자 혼동(누를 수 없는 버튼)을 제거.
- Sanctuary 화면의 "OBSERVATION 042" 고정 mock 배지가 *동물의 도감 번호*(`AnimalDefinitions.mvpAnimals`에서의 인덱스 + 1)로 동적 표시.

### Added
- 일일 보호 활동 보상 카드(`DailyBonusCard`)를 sanctuary 화면 첫 행에 추가. 자격 있는 날(`DailyBonusRules.isEligible`, 로컬 자정 경계 기준)에만 노출되며, 보상량은 현재 초당 생산량 × 3시간(최소 50pt). 받기 시 `gameRepository.claimDailyBonus`로 도메인에 적용.

### Build / CI
- `versionCode` 8 → 9, `versionName` 0.6.1 → 0.6.2
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.6.2.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공
- `./gradlew :app:assembleDebug` 성공
- `./gradlew :app:assembleRelease` / `:app:bundleRelease` 성공
- 실기기 검증 (Samsung 1080×2340, 480dpi, 6장 — `store-graphics/v0.6.2-device-shots/`):
  - OfflineRewardPopup +880, Sanctuary 헤더 carePoint 2,193~2,289로 1초마다 +1.8 누적
  - DailyBonusCard "🐾 +19094" 노출 (1.8 × 3 × 3600 = 19,440 근사)
  - OBSERVATION 001 표시 (rabbit_001)
  - 관찰 기록: 숲토끼 비용 🐾 50, 붉은여우 자동 unlock 발동 확인
  - 설정 버전 v0.6.2

### Known Limitations (v0.7+ 예정)
- Settings 화면의 토글 3개(배경음/진동/알림)는 여전히 인메모리. DataStore 영속화는 도메인 확장이 커서 보류.
- 환경 정비 4개 카테고리 중 첫 번째만 실제 sanctuary upgrade와 연결. 나머지 3개 "준비 중" 비활성 상태 유지.

## v0.6.1 - 2026-05-23

### Changed
- 새 디자인 5개 화면(보호구역/관찰 기록/서식지 환경/도감/설정)을 기존 도메인(`GameRepository`/`GameStateDataStore`/`BalanceCalculator`/`AnimalDefinitions`)에 연결. v0.6.0에서 셸 형태로만 도입했던 디자인이 실제 게임 진행 상태를 읽고 변경한다.
  - 보호 포인트·초당 생산량: `GameState.carePoint` + `BalanceCalculator.calculateTotalProductionPerSecond`
  - 동물 5종(rabbit_001/fox_001/deer_001/owl_001/lynx_001): `protectedAnimals` + `AnimalDefinitions.mvpAnimals`, recoveryStage 1~20을 0~100% 진척도로 환산
  - 회복 단계 배지: stage 1 = 긴급 구조됨, 1<stage<max = 보호소 회복 중, stage == max = 자연 복귀 대기
  - "조용한 안식 제공" 버튼: 실제 `supportAnimalRecovery` 호출 (도메인 비용 계산은 그대로)
  - 패시브 틱(1초마다): `addCarePoint(pointsPerSecond)`로 DataStore에 누적 저장 — 앱 종료 후에도 보존
  - 진입 시 오프라인 보상: `applyOfflineRewardIfNeeded` 결과를 새 디자인의 OfflineRewardPopup으로 표시
- 보호구역 환경 정비 카드(`HabitatRestorationScreen`) 첫 번째 항목을 실제 `upgradeSanctuary`에 매핑. `sanctuaryLevel`과 `BalanceCalculator.calculateSanctuaryUpgradeCost`를 사용.
- 나머지 3개 환경 정비 카드(숲길/덤불숲/치유 지원소)는 "준비 중" 배지로 비활성화 — 4개 카테고리 도메인 확장은 v0.7+ 예정.
- 설정 화면 버전 표기를 mock `v2.1.0` → `BuildConfig.VERSION_NAME` 동적 바인딩.
- Hero 동물 이모지를 도메인 5종 ID에 맞게 매핑 (rabbit_001 🐰, fox_001 🦊, deer_001 🦌, owl_001 🦉, lynx_001 🐈‍⬛).

### Known Limitations (다음 패치 예정)
- 관찰 기록 화면의 "조용한 안식 제공 (🐾 25)" 버튼 라벨이 mock의 25로 박혀있어 실제 도메인 비용(stage에 따라 50/106/170/…)과 표시가 다름. 도메인은 정확하지만 UI 텍스트 정리는 v0.6.2+.
- 잠긴 동물 카드의 "흔적 발견" 버튼은 no-op. 기존 도메인은 조건(`UnlockCondition`) 충족 시 자동으로 보호 동물에 합류한다. v0.7+에서 수동 unlock 옵션 추가 또는 UI 단순화 예정.
- 일일 보호 활동 보상(`DailyBonusRules`)은 새 디자인에 자리가 없어 카드 노출이 비활성. 자격은 도메인에 보존되며 다음 패치에서 새 UI에 통합.

### Build / CI
- `versionCode` 7 → 8, `versionName` 0.6.0 → 0.6.1
- `buildFeatures.buildConfig = true` 활성화 (BuildConfig.VERSION_NAME 사용을 위함)
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.6.1.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (회귀 없음)
- `./gradlew :app:assembleDebug` 성공
- `./gradlew :app:assembleRelease` 성공 (R8 활성)
- 실기기 검증 (Samsung 1080×2340, 480dpi):
  - 보호 포인트가 1초마다 +1.2 (sanctuaryLevel 1 + rabbit stage 1 base 0.2 × archive multiplier 1.02 ≈ 1.224)
  - 5개 탭 전환 정상, 숲토끼 hero 카드 진척도 5% (stage 1/20)
  - 도감에서 보호 중인 1종 펼침 + 미발견 4종 잠금
  - 설정 화면 버전 표기 "v0.6.0" (실제 versionName, v0.6.1 릴리즈 빌드에서는 v0.6.1로 표시)

## v0.6.0 - 2026-05-23

### Changed
- 앱 디자인 전면 개편: 보호구역(홈) / 관찰 기록 / 서식지 환경 / 도감 / 설정 5개 화면 구조로 재구성. 하단 NavigationBar + 상단 Sanctuary Status 카드 헤더. 새 팔레트(Artistic Olive·Sage·Ivory·EarthySand·TerraCotta) 적용.
- 진입 Activity를 새 디자인 MainActivity(`com.jeiel85.wildhavenidle.renew.MainActivity`)로 교체. 기존 MainActivity 클래스는 차후 기능 통합 참조용으로 코드 보존.

### ⚠️ Known Issue (중요)
- **이번 빌드는 디자인 셸 출시입니다.** 새 화면들은 자체 인메모리 mock 데이터로 동작하며, 기존 `GameRepository`/`GameStateDataStore`/`BalanceCalculator`/`DailyBonus` 등 실제 게임 로직과 아직 연결되어 있지 않습니다. 이전 버전(v0.5.1)에서 모아둔 보호 포인트·동물 회복 진행·일일 보너스 상태는 화면에 표시되지 않으며, 새 화면에서 한 행동은 앱을 닫으면 사라집니다. 저장된 DataStore 데이터 자체는 삭제되지 않으며, 다음 패치에서 새 UI에 연결될 예정입니다.

### Build / CI
- `versionCode` 6 → 7, `versionName` 0.5.1 → 0.6.0
- 의존성 추가: `androidx.compose.material:material-icons-extended`, `androidx.lifecycle:lifecycle-runtime-compose`
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.6.0.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공 (HelpOutline/VolumeUp AutoMirrored 권고 warning 2건 — 원본 디자인 코드 그대로 보존)
- `./gradlew :app:testDebugUnitTest` 성공 (회귀 없음)
- `./gradlew :app:assembleDebug` 성공
- ⚠️ 실기기 사이드로드 검증 필수: 앱 시작 / 5개 탭(보호구역/관찰 기록/서식지 환경/도감/설정) 전환 / 오프라인 보상 팝업 / 회복 지원 버튼 / 서식지 환경 업그레이드 버튼

## v0.5.1 - 2026-05-15

### Changed
- 홈 화면 카드 순서 정렬: `보호구역 헤더 → 보호 포인트 → 지금 추천 → 다음 해금 → 일일 보상 → 보호구역 확장 → 보호 중인 동물`. 사용자가 첫 스크롤에서 "현재 상태 → 보호 포인트 → 추천 행동 → 보상/진행" 순서로 한눈에 읽히도록 재배치 (Phase 0.5 P4).
- 홈 추천 카드 강조 격상: 컨테이너 색을 `tertiaryContainer` → `primaryContainer`, tonal elevation을 `sm` → `md`, 메인 버튼 색을 `tertiary` → `primary`. 추천 행동이 화면에서 가장 강한 시각 위계를 가짐.
- 홈 보호구역 확장 카드(`SanctuaryUpgradeCard`)의 컨테이너 색을 `primaryContainer` → `surface` + `tonalElevation = sm`로 한 단계 낮춤. 추천 카드와의 강조 충돌을 줄임.
- 홈 보호 중인 동물 카드(`AnimalRecoveryCard`)의 tonal elevation을 `md` → `sm`로 통일.
- 홈 하단 보조 navigation 버튼(`도감` / `설정`)을 `Button(buttonColors)` → `OutlinedButton`로 변경. 보조 행동의 강조를 낮춰 메인 행동(추천/일일 보상)이 자연스럽게 더 강조됨.
- 보호구역 헤더(`SanctuaryHeader`) 위 `Lv.N` 라벨에 반투명 흰색 알약 배경(`shapes.small` + 82% alpha)을 추가하고 텍스트 색을 더 짙은 톤(`#1F3A28`)으로 조정. 헤더 PNG의 어두운 잎 영역 위에서 가독성 확보.

### Documentation
- `docs/ART_DIRECTION.md` §11 신설: 에셋 분류 규칙(`keep` / `repurpose` / `replace`)과 현재 도입된 에셋의 분류 표(2026-05-15 기준 동물 5종/헤더/앱 아이콘 모두 `keep`, 스토어 그래픽은 `review`).
- 의심 에셋 처리 절차 명문화: 분류 결정 → 본 문서에 기록 → §8~§10으로 새 에셋 생성 → 한 PR에서 교체. *즉흥 판단으로 시리즈 일관성을 무너뜨리는 것*을 막는다.

### Build / CI
- `versionCode` 5 → 6, `versionName` 0.5.0 → 0.5.1
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.5.1.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (회귀 없음)
- `./gradlew :app:bundleRelease` 로컬 서명 성공 (R8 활성 유지)
- `jarsigner -verify -strict app-release.aab` → `jar verified.`
- ⚠️ 실기기/Studio Preview 시각 회귀 점검은 사용자 사이드로드 권고: 앱 시작 / 홈 진입 (카드 순서·추천 강조·도감/설정 OutlinedButton) / 보호구역 헤더 Lv.N 알약 가독성 / 보호구역 탭 / 회복 지원 / 보호구역 확장 / 도감 / 설정

## v0.5.0 - 2026-05-14

### Added
- 홈에 *지금 추천* 카드 추가: 사용자가 다음에 무엇을 하면 좋은지 한 가지를 강조 표시. 보호구역 확장이 가능하면 우선, 그 다음 회복 비용 대비 생산량 증가량(ROI)이 가장 좋은 동물, 둘 다 불가하면 가장 가까운 다음 행동까지 대기 시간 안내.
- `RecommendedAction` sealed 인터페이스 (`UpgradeSanctuary` / `SupportRecovery` / `WaitForNext`)와 `BuildHomeUiStateUseCase`의 추천 우선순위 계산.
- 홈 360dp(좁은 화면) + 큰 숫자(보호구역 Lv.99, 1.5M 보호 포인트, 999/sec 등) 시나리오용 Compose Preview 추가 (`HomeScreenSmallScreenPreview`) — 디자인 회귀 점검용.
- 일일 보호 활동 보상(`DailyBonusCard`) — 로컬 자정 경계로 1일 1회 자격 부여, 보상은 *현재 생산량 × 3시간* (최소 50pt). 광고/결제 없이 순수 로컬. 자격이 있을 때만 홈에 카드가 노출되며, 수령 후 자정까지 사라짐. 다이얼로그가 아닌 카드 형태로 사용자 자율성 존중 (감정 압박형 강제 노출 회피).
- `domain/dailybonus/DailyBonusRules` 도메인 객체 (eligibility + computeReward).
- `GameState.lastDailyBonusClaimedAtMillis` (nullable) — DataStore 키 `last_daily_bonus_claimed_at`로 직렬화. 키가 없는 *기존 사용자*는 한 번도 받지 않은 것으로 간주되어 다음 진입 시 자격 부여 (혜택만 늘어나므로 안전).
- `HomeUiState.dailyBonus: DailyBonusOffer?` + `HomeViewModel.claimDailyBonus()`.

### Changed
- `HomeUiState.recommendedAction` 추가, 홈에서 `CarePointPanel` 바로 아래·`MilestoneCard` 위에 추천 카드 노출.
- 360dp 좁은 화면에서 잘림/오버플로 방지: 홈 화면 모든 카드(`CarePointPanel`/`RecommendedActionCard`/`MilestoneCard`/`SanctuaryUpgradeCard`/`AnimalRecoveryCard`)와 도감 카드의 텍스트에 `maxLines` + `overflow = Ellipsis` 일괄 적용. 좌·우 분리 `Row(SpaceBetween)`은 좌측에 `weight(1f)`를 줘 우측이 잘리지 않도록 보호.

### Build / CI
- R8 코드 축소·난독화·최적화 활성화 (`isMinifyEnabled = true`).
- 리소스 축소 활성화 (`isShrinkResources = true`).
- `proguard-rules.pro`에 줄 번호/소스 파일 보존 (`-keepattributes SourceFile,LineNumberTable`) 추가 — 스택 트레이스 가독성 유지.
- mapping.txt가 AGP에 의해 AAB의 `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map`로 자동 포함되어 Play Console이 별도 업로드 없이 디오브퓨스케이션에 사용.
- AAB 크기 약 53% 감소 (10.2 MB → 4.8 MB) 예상 (로컬 빌드 기준).

### Build / CI
- `versionCode` 4 → 5, `versionName` 0.4.0 → 0.5.0
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.5.0.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (총 20건: BalanceCalculator 5 + DailyBonusRules 6 + BuildHomeUiStateUseCase 9)
- 신규 테스트: 자정 경계 자격, 시간대 영향, 생산량 기반 보상 스케일링, 0 생산량 하한 클램프 등
- `./gradlew :app:bundleRelease` 로컬 서명 성공 (R8 활성, mapping AAB 메타에 자동 포함)
- `jarsigner -verify app-release.aab` → `jar verified.`
- ⚠️ R8 활성화 release 빌드 실기기 동작 확인은 미수행 — 사용자 사이드로드 검증 권고 (앱 시작 / 홈 / 보호구역 탭 / 회복 지원 / 보호구역 확장 / 도감 / 설정 / 일일 보상 수령)
- `./gradlew :app:bundleRelease` (R8 활성화) 성공 — `minifyReleaseWithR8` 통과, AAB 4.8 MB, jarsigner verify OK
- ⚠️ **R8 활성화 후 release 빌드 실기기 동작 확인은 미수행** — 다음 릴리즈 출시 전 사이드로드 테스트 필수

## v0.4.0 - 2026-05-14

### Added
- AI 이미지 서비스 잠금: OpenAI gpt-image-1 / DALL·E 3 (ChatGPT Plus) — 사용자의 ChatGPT/Gemini 두 구독으로 시연(bake-off) 후 톤 일치도와 일관성에서 DALL·E 3가 우세하여 잠금 결정 (`docs/assets/bakeoff/rabbit_001-bakeoff.md`).
- 동물 5종 AI 생성 일러스트 전면 도입: `wh_animal_{rabbit,fox,deer,owl,lynx}_001.png` (각 512×512, 191~219 KB) — `AnimalIllustration`이 ID 매핑으로 모두 PNG 표시.
- 보호구역 헤더 일러스트 도입: `wh_habitat_forest_001.png` (가로 풀폭 960×540, 395 KB) — 동물 5종과 같은 시리즈 톤의 자연관찰노트 풍 풍경.
- 5종 프롬프트 파일 (`docs/assets/prompts/wh_animal_*_001.txt`) — Subject 슬롯만 다르고 Style/Palette/Negative는 동일하게 잠가 시리즈 톤 일관성 확보.

- 디자인 토큰 시스템: `WildHavenTheme`이 컬러/타이포그래피/Shape/Spacing/Elevation 토큰을 한 곳에서 주입
  - `WildHavenColors`: 의미 색상(보호구역 톤, 희귀도) — `WildHavenTheme.colors.rarityRare` 형태로 접근
  - `WildHavenTypography`: 큰 숫자/카드 타이틀/라벨 weight·letterSpacing 조정
  - `WildHavenShapes`: extraSmall(4) → extraLarge(20) 5단계 라운딩
  - `WildHavenSpacing`: T-shirt 스케일 + `cardPadding`/`cardGap`/`screenPadding` 의미 별칭
  - `WildHavenElevation`: none/sm/md/lg 4단계 tonalElevation 토큰

### Changed
- HomeScreen, OnboardingOverlay, SettingsScreen, ArchiveScreen, SanctuaryHeader가 토큰만 참조하도록 정리 (하드코딩 `RoundedCornerShape(N.dp)`, `tonalElevation = N.dp`, 주요 padding/spacing 제거)
- `presentation/components/WildlifeIllustration.kt`의 `AnimalIllustration`이 동물 ID → drawable 리소스 매핑(`animalDrawableMap`)으로 5종 모두 PNG 표시. 모든 호출부가 기본값만 사용해 `color` 파라미터를 제거. 매핑되지 않은 ID는 빈 박스로 폴백. `AnimalSilhouette`(LOCKED 상태)은 그레이 통일을 위해 절차적 Canvas 유지.
- `presentation/components/SanctuaryHeader.kt`의 절차적 풍경 캔버스(태양/구름/나무/풀/꽃을 매 프레임 그리던 `drawScenery`/`computeTrees`/`computeFlowers`/`drawCloud`/`Tree`/`Flower`)를 모두 제거하고 PNG 한 장으로 교체. 동물 산책 스프라이트, 보상 플로터, Lv 라벨, 탭 제스처는 그대로 유지. 결과: 헤더 시각 인상 대폭 향상 + Compose 매 프레임 캔버스 드로잉 부담 감소.

### Removed
- `SanctuaryHeader`의 절차적 풍경 코드 약 110줄 (헤더 PNG 도입으로 불필요).
- 보호구역 Lv별 *나무 수 동적 변화* 시각 효과는 사라짐 — 후속 작업으로 Lv별 헤더 PNG 변형(예: 묘목→성숙림) 검토 가능.

### Build / CI
- `versionCode` 3 → 4, `versionName` 0.3.0 → 0.4.0
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.4.0.txt`

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (8건)
- `./gradlew :app:bundleRelease` 로컬 서명 성공
- `jarsigner -verify app-release.aab` → `jar verified.`
- 양자화 후 6장 PNG(동물 5종 + 헤더 1장) 시각 회귀 확인 (Read 툴)
- 실기기/에뮬레이터 수동 시각 확인은 수행하지 않음

### Documentation
- `docs/ART_DIRECTION.md` §8.1에 AI 서비스 잠금 결정(DALL·E 3) 명시.
- `docs/ASSET_LICENSES.md` §2에 rabbit_001 메타(서비스/모델/프롬프트 SHA-256/생성일/수정 내역) 한 줄 추가.
- `docs/assets/bakeoff/rabbit_001-bakeoff.md` 평가 결과·결정 기록.

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (8건)
- 시각 출력은 같은 값에서 토큰 경유로만 바뀜 — 회귀 위험 낮음

## v0.3.0 - 2026-05-14

### Added
- 첫 사용자 온보딩 오버레이: 신규 데이터에서만 1회 노출되는 3-step 환영 가이드 (보호 포인트 자동 누적, 보호구역 탭 보상, "다음 해금" 카드 안내) — `OnboardingOverlay`
- 상용화 개선 계획 문서 추가: `docs/COMMERCIALIZATION_PLAN.md` (Phase 1/2/3 우선순위와 비목표 명시)
- 한국어/영어 Play Store 출시 노트: `store-release-notes/v0.3.0.txt`

### Changed
- `GameState`에 `onboardingCompleted` 플래그 추가
- `HomeUiState.showOnboarding`을 추가하고, `BuildHomeUiStateUseCase`에서 신규 데이터일 때만 true로 전파
- `HomeViewModel.completeOnboarding()`이 `GameRepository.markOnboardingCompleted()`를 호출하도록 추가
- 설정 화면 표기를 v0.3.0으로 갱신

### Migration
- `GameStateDataStore`: `onboarding_completed` 키가 없는 기존 저장 데이터는 `onboardingCompleted = true`로 읽어 들여, 이미 게임에 익숙한 기존 사용자에게 환영 오버레이가 다시 뜨지 않도록 한다. 신규 설치(저장 데이터 없음)는 `false`로 시작해 한 번 노출 후 저장한다.

### Build / CI
- `versionCode` 2 → 3, `versionName` 0.2.0 → 0.3.0

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공 (신규 `BuildHomeUiStateUseCaseTest` 3건 포함)
- `./gradlew :app:bundleRelease` 로컬 서명 성공
- `jarsigner -verify -strict app-release.aab` 성공
- 실기기/에뮬레이터 수동 확인은 이번 작업에서 수행하지 않음

## v0.2.0 - 2026-05-13

### Added
- 메인 화면에 인라인 업그레이드 통합: 보호구역 확장과 동물 회복 지원을 한 화면에서 처리 (별도 "구조 동물" 화면 제거)
- 다음 해금 진척률 카드: 미해금 동물의 잠금 해제 조건(포인트/회복단계/생산량/보호종 수) 기반 진행률 표시
- 헤더 보호구역 탭 인터랙션: 탭 1회당 `max(1, 초당 생산량)` 만큼 즉시 보상 + 탭 위치에서 `+N` 플로팅 텍스트
- 보호한 동물 산책 애니메이션: 헤더에서 보호 동물 일러스트가 좌우 산책 + 상하 보빙 + 방향 반전
- 보호구역 성장 시각화: 보호구역 레벨에 따라 추가 나무·들꽃이 결정적으로 늘어남
- 헤더 환경 디테일: 태양 글로우, 흘러가는 구름, 나무 흔들림
- 보호 포인트 카운터 보간 애니메이션 (`animateFloatAsState`)
- 구매 가능한 업그레이드/회복 버튼 펄스 효과 (1.0 ↔ 1.04 스케일)

### Changed
- HomeUiState에 `sanctuaryUpgradeCost`, `animals`, `protectedAnimalIds`, `nextUnlock`, `tapReward` 통합
- BuildHomeUiStateUseCase에서 동물 회복 항목과 다음 해금 진척률 계산 일원화
- HomeViewModel에 `upgradeSanctuary()`, `supportRecovery(id)`, `tapSanctuary()` 액션 추가
- 네비게이션에서 `ANIMALS` 라우트 제거, 홈 → 도감/설정만 유지

### Fixed
- Android 15+ 강제 edge-to-edge 환경에서 펀치홀/노치 유무에 따라 상단바와 콘텐츠가 겹치는 정도가 달라지던 문제: `MainActivity.enableEdgeToEdge()` 적용 + 모든 화면 루트에 `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` 적용

### Removed
- `AnimalListScreen`, `AnimalListViewModel`, `AnimalListViewModelFactory`, `AnimalListUiState` 4파일과 `presentation.animals` 패키지 제거 (홈 화면으로 통합됨)

### Verification
- `./gradlew :app:compileDebugKotlin` 성공
- `./gradlew :app:testDebugUnitTest` 성공

## v0.1.0 - 2026-05-13

### Added
- Wild Haven Idle 프로젝트 초기 설계 문서 추가
- IP 및 윤리 정책 문서 추가
- AI 에이전트 작업 규칙 추가
- MVP 범위와 Android 기술 구조 정의
- 공개 GitHub 저장소 문서 구조 정의

### Documentation
- README, AGENTS, GAME_DESIGN, TECH_SPEC, BALANCE, ART_DIRECTION, IP_AND_ETHICS 문서 구조 정의
- 작업 이력과 의사결정 기록을 위한 `.agent` 문서 구조 정의
- GitHub 공개 페이지용 README를 게임 소개, MVP 상태, 기술 스택, 빌드/릴리즈, 문서 링크 중심으로 개편

### Verification
- 문서 패키지 생성 확인
- Android 빌드 및 테스트는 아직 실행하지 않음

## Unreleased - 2026-05-13

### Added
- Android Compose 프로젝트 초기 골격 추가
- MVP 도메인 모델, 구조 동물 정의, BalanceCalculator, 홈 화면 초안 추가
- BalanceCalculator 단위 테스트 추가
- Gradle Wrapper와 Android 프로젝트용 `.gitignore` 추가
- DataStore Preferences 기반 GameState 저장/로드 추가
- 홈 화면 보호 포인트 자동 증가와 오프라인 보상 안내 추가
- 게임 정체성을 드러내는 앱 런처 아이콘 추가
- Compose Navigation (navigation-compose 2.9.0) 추가 및 화면 간 이동 구현
- 구조 동물 목록 화면: 회복 단계 상승, 보호구역 업그레이드 기능
- 도감 화면: LOCKED/DISCOVERED/PROTECTED 상태별 동물 정보 표시
- 설정 화면: 데이터 초기화 (확인 대화상자 포함), 버전 정보
- 해금 조건 자동 체크: 상태 변경 시마다 신규 동물 해금 확인
- GameRepository에 supportAnimalRecovery, upgradeSanctuary, resetData 메서드 추가

### Build / CI
- AGP 9.2.0, Gradle 9.4.1, Compose BOM 2026.04.01 기반으로 빌드 설정 구성
- GitHub Actions에서 Android SDK 플랫폼과 빌드 도구를 설치하도록 구성
- AndroidX DataStore 1.2.1과 Lifecycle ViewModel 2.10.0 의존성 추가
- Linux CI에서 `./gradlew`를 실행할 수 있도록 Gradle Wrapper 실행 권한 설정
- 환경 변수 기반 release signing config 추가
- GitHub Actions PR/main CI와 수동/태그 릴리즈 워크플로에서 signed release APK/AAB 생성 추가
- GitHub Actions Node.js 20 deprecation 경고 대응을 위해 workflow action 버전 갱신

### Documentation
- GitHub Pages용 정적 브랜딩 페이지 추가
- GitHub Pages 상단 내비게이션과 히어로에 APK 다운로드 CTA 추가

### Build / CI (Releases)
- 태그 `v*` 푸시 시 GitHub Release를 생성하고 signed APK/AAB를 자동 첨부하도록 Release workflow 확장

### Verification
- `.\gradlew.bat test` 실행 성공
- `.\gradlew.bat assembleDebug` 실행 성공
- `.\gradlew.bat test assembleRelease bundleRelease` 실행 성공
- `apksigner verify --verbose --print-certs app-release.apk` 실행 성공
- `jarsigner -verify app-release.aab` 실행 성공
- GitHub Actions 1차 실행은 `./gradlew` 실행 권한 문제로 실패하여 수정 후 재실행
- GitHub Actions 2차 실행 성공
- GitHub Actions Android CI에서 signed release APK/AAB 생성 및 artifact 업로드 성공
- 동물 회복 목록, 도감, 설정 화면 및 네비게이션 빌드/테스트 검증 완료
