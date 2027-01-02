# Progress

## 2027-01-02 — 1.0.0 전면 재제작 (PR #17)

- 끝난 것: 실시간 3D 골짜기, 동물 17종의 몸짓, 새 진행 규칙과 저장 이어받기, 연출, 화면 전부, 소리, 아이콘, 소개 페이지, 스토어 글과 그림.
- 확인한 것과 확인하지 못한 것은 PR #17 본문에 있다.
- 태블릿(TB320FC, Adreno 730, 1600 x 2560)에서 릴리스 빌드의 점검용 사본으로 확인: 17종이 모두 사는 다 자란 골짜기를 3분 동안 훑어 초당 60장(가운데 간격 16.67ms), 배터리 29 → 31도(충전 중), 열 상태 0. 이때 고친 것: 기기 빠르기를 잘못 재던 것, 첫 장면에서 등을 돌리던 멧토끼.
- 합치기 전 지적을 받아 동물의 얼굴, 귀, 그림자 경계를 다시 만들고 모든 그림을 새로 찍음(`HISTORY.md`). 같은 태블릿에서 다시 재어 초당 60장(가운데 간격 16.67ms), 가까이 보기도 같음.
- 배포: PR #17·#18을 합치고 `v1.0.0`을 GitHub와 Play 비공개 테스트(versionCode 15)에 올림. 스토어 이름, 글, 그림도 바꾸고 영어 등록정보를 새로 넣어 함께 검토에 보냄. 정식 출시는 하지 않음.
- 다음: Play 검토 결과, 진짜 기기에서 소리와 오래 켜 둔 때의 배터리.

## 2026-12-27 — 전면 개편 (PR #11·#12, v0.8.0)

- 끝난 것: 서식지 3곳, 시설 9종, 동물 17종, 탐사, 빛 모으기, 목표, 새 그림과 소리, 가로·태블릿 배치, 화면 시험.
- 다음: 실제 광고 ID와 `remove_ads` 상품(사용자), 기기에서 소리 확인, 스토어 그림 교체.

## 2026-12-26 — v0.7.0 완성도 수정 및 릴리즈 준비

### Done

- 야생 복귀 구현(저장 형식에 선택 필드 추가, 이전 저장 데이터 호환).
- 화면이 다시 보일 때마다 오프라인 정산, 1초 틱은 화면이 보이는 동안만.
- 회복 지원 버튼의 비용 기준과 동물 카드의 초당 수치 수정.
- 설정: 동작하지 않던 스위치와 "최신" 배지 제거, 데이터 초기화 추가.
- 첫 실행 안내 3단계, 동물·서식지 그림 사용, 장식 칩 제거, "준비 중" 카드 비활성 표시.
- 영어 표기·오타·해금 안내 문구 수정, 탭 상태 유지, 밝은 배색 고정.
- 단위 테스트 추가, 버전 0.7.0(versionCode 13), 출시 노트와 문서 갱신.

### Verification

- PR #9의 `Android CI` 성공(run 51840361532): test, assembleDebug, 서명된 assembleRelease bundleRelease.
- `store-release-notes/v0.7.0.txt`: ko 331자, en 477자(워크플로와 같은 정규식, 한도 500자).
- 로컬 Gradle 빌드와 기기/에뮬레이터 확인은 실행하지 않음.

### Next

- 기기에서 확인: 야생 복귀 흐름, 백그라운드 뒤 복귀 정산과 팝업, 첫 실행 안내, 데이터 초기화, 회전 뒤 탭 유지, 다크 모드에서의 화면·시스템 바, 그림 표시.
- 확인 뒤 PR #9 병합, `v0.7.0` 태그 푸시(태그는 곧바로 Play 비공개 테스트에 올라감).

## 2026-12-25 — v0.6.5 앱 아이콘 교체 및 릴리즈 준비

### Done

- 2026-12-25 Play 점검에서 다시 그린 아이콘(큰 잎 위에서 잠든 붉은여우 + 새싹)을 런처 아이콘으로 적용.
- 적응형 아이콘 추가: `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, 전경 `drawable-nodpi/ic_launcher_art.webp`, 바탕색 `values/ic_launcher_art.xml`.
- `mipmap-*`의 `ic_launcher.png` / `ic_launcher_round.png`를 같은 크기로 다시 만듦.
- 아이콘 원본을 `art/icon-1024.png`, `art/icon-512.png`에 보관.
- GitHub Pages용 사본 `docs/assets/wild-haven-icon-source.png`(1024×1024), `docs/favicon.png`(1254×1254) 교체, `docs/index.html` alt 문구 갱신.
- `docs/ART_DIRECTION.md` §7·§9·§11, `docs/ASSET_LICENSES.md`, `.agent/decisions.md` 갱신. 생성 프롬프트는 `docs/assets/prompts/wh_app_icon.txt`.
- 버전 갱신: versionCode 11 → 12, versionName 0.6.4 → 0.6.5.
- `CHANGELOG.md`의 Unreleased 항목을 `v0.6.5`로 옮기고, v0.6.4 뒤 병합된 워크플로 변경을 함께 기록.
- `README.md`, `HISTORY.md`, `store-release-notes/v0.6.5.txt` 갱신.

### Verification

- Pillow로 아이콘 파일 규격 확인, XML 파서로 적응형 아이콘 리소스 참조 확인.
- `store-release-notes/v0.6.5.txt`: ko 258자, en 474자(워크플로와 같은 정규식, 한도 500자).
- `git diff --check` 성공.
- PR #7의 `Android CI` 성공(run 51730118537): test, assembleDebug, 서명된 assembleRelease bundleRelease.
- 로컬 Gradle 빌드와 기기 확인은 실행하지 않음.

### Next

- PR 병합 후 `v0.6.5` 태그 푸시, `Android Release`와 `Play release` 결과 확인.
- 환경 `play`에 승인자 규칙이 실제로 걸려 있는지 확인(GitHub API 조회로는 브랜치 정책만 보임, `HISTORY.md` 2026-12-25 항목).
- `store-graphics/`의 Play 등록정보 아이콘과 기능 그래픽을 새 아이콘으로 교체.

## 2026-05-27 — 릴리즈 노트 태그 및 바탕화면 export 형식 보정

### Done

- 바탕화면의 다른 프로젝트 export 사례 확인:
  - `PulpitInk-v1.3.1-vc5.aab` / `PulpitInk-v1.3.1-vc5-release-notes.txt`
  - `MarkScene-v2.6.0-vc260.aab` / `MarkScene-v2.6.0-vc260-release-notes.txt`
  - `BrioDo-v1.5.2-vc38.aab` / `BrioDo-v1.5.2-vc38-release-notes.txt`
- `store-release-notes/v0.6.4.txt`의 언어 블록을 닫는 태그 포함 형식으로 수정.
- `AGENTS.md` 바탕화면 export 파일명 규칙을 `WildHavenIdle-vX.Y.Z-vcN.*` 형식으로 보정.
- GitHub Release `v0.6.4`의 signed AAB를 내려받아 `WildHavenIdle-v0.6.4-vc11.aab`로 바탕화면에 내보냄.
- 수정된 닫는 태그 포함 출시 노트를 `WildHavenIdle-v0.6.4-vc11-release-notes.txt`로 바탕화면에 내보냄.
- 구형 파일명 `wild-haven-idle-v0.6.4.*` 복사본은 혼동 방지를 위해 제거.

## 2026-05-27 — 릴리즈 바탕화면 복사 규칙 문서화

### Done

- `AGENTS.md`에 "새 버전 만들기" 요청 시 바탕화면 AAB/TXT 복사를 릴리즈 완료 조건으로 추가.
- 실제 바탕화면 탐색 순서 명시: `C:\Users\jeiel\OneDrive\바탕 화면` 우선, 없으면 `C:\Users\jeiel\Desktop`.
- 파일명 규칙 명시: `wild-haven-idle-vX.Y.Z.aab`, `wild-haven-idle-vX.Y.Z-release-notes.txt`.
- signed AAB는 GitHub Release 산출물을 우선 사용하도록 명시.

## 2026-05-27 — v0.6.4 리뉴얼 UI 확인용 릴리즈

### Done

- 최신 `main` 동기화 완료.
- 현재 소스의 launcher Activity가 `.renew.MainActivity`임을 확인.
- GitHub Release `v0.6.3` AAB와 로컬 재빌드 AAB manifest에서 `com.jeiel85.wildhavenidle.renew.MainActivity`, versionName `0.6.3`, versionCode `10` 확인.
- Play Console 현재 스크린샷 `01-sanctuary.png`가 리뉴얼 5탭 UI임을 확인.
- 버전 갱신: versionCode 10 → 11, versionName 0.6.3 → 0.6.4.
- `CHANGELOG.md`, `README.md`, `HISTORY.md`, `store-release-notes/v0.6.4.txt` 갱신.
- `./gradlew :app:test assembleDebug bundleRelease` 성공.
- 로컬 AAB manifest에서 versionCode 11, versionName 0.6.4, launcher `com.jeiel85.wildhavenidle.renew.MainActivity` 확인.
- 로컬 AAB는 release signing 환경변수 없이 생성되어 `jarsigner -verify` 기준 unsigned. signed AAB는 GitHub Actions release workflow에서 생성 예정.

### Next

- 커밋, 태그 `v0.6.4` 푸시, GitHub Release 산출물 확인.

## 2026-05-26 — Play Console 그래픽 자산 준비

### Done

- `codex/simpler-app-icon-v2`는 이미 `main`의 조상임을 확인.
- `git merge --no-ff codex/simpler-app-icon-v2` 실행 결과 이미 최신 상태 확인.
- 경량 아이콘 원본(`docs/assets/wild-haven-icon-source.png`)에서 `store-graphics/icon-512.png` 재생성.
- 경량 아이콘 원본을 포함해 `store-graphics/feature-graphic-1024x500.png` 재생성.
- `store-graphics/play-console-current/`에 Play Console 업로드 묶음 정리:
  - 앱 아이콘 1장
  - 기능 그래픽 1장
  - 휴대전화 스크린샷 6장
- `store-graphics/README.md`와 `README.md`에 현재 업로드 묶음 경로 추가.

### Verification

- `icon-512.png`: 512×512 PNG, 16.8 KB
- `feature-graphic-1024x500.png`: 1024×500 PNG, 80.9 KB
- `play-console-current/phone-screenshots/*.png`: 1080×2340 PNG, 6장

## 2026-05-26 — GitHub 공개 표면 최신화

### Done

- 원격 저장소 메타데이터 확인: 실제 공개 저장소는 `jeiel85/wild-haven-idle-android`, Pages URL은 `https://jeiel85.github.io/wild-haven-idle-android/`
- README의 Android CI badge 링크를 실제 저장소 기준으로 정정
- README 상단에 공개 링크 표 추가:
  - GitHub Pages
  - 개인정보처리방침
  - 최신 GitHub Release
  - 스토어 그래픽 자료
- README에 `v0.6.3` 최신 버전 하이라이트와 Play Store 준비 자료 위치 추가
- GitHub Pages `docs/index.html`의 GitHub/Release 링크를 `wild-haven-idle-android`로 정정
- Pages 랜딩에 privacy 링크와 절대 Open Graph URL 추가
- Google Play URL은 현재 404로 확인되어 Pages/README의 다운로드 CTA에서 제외하고 스토어 준비 자료 링크로 대체
- 단순화된 최신 앱 아이콘에 맞게 hero 이미지 alt 텍스트 갱신
- GitHub 저장소 topics를 현재 앱 성격에 맞게 채움

### Verification

- `git diff --check` 성공
- Python `html.parser`: `docs/index.html`, `docs/privacy.html` 구문 확인 성공
- GitHub Pages 설정: `/docs`, HTTPS enforced, built 상태 확인
- 공개 URL 확인: Pages, Privacy, Release HTTP 200 / Google Play HTTP 404
- 로컬 브라우저 확인: old repo 링크 없음, Android repo 링크 6개, privacy 링크 있음, Play Store 링크 없음, primary CTA `스토어 자료 보기`
- GitHub Actions 최신 상태 확인: `Android CI`, `pages-build-deployment` 최신 run 성공

## 2026-05-23 (밤) — 앱 아이콘 2차 단순화

### Done

- 현재 아이콘 재확인: 48px에서 내부 선, 곡선 잎맥, 배경 글로우가 여전히 뭉쳐 보임
- 새 아이콘 방향 확정: 단색 배경 + 방패 외곽 + 큰 잎 + 중앙 잎맥만 유지
- `docs/assets/wild-haven-icon-source.png`와 `mipmap-*` launcher PNG 재생성
- CHANGELOG / HISTORY / ART_DIRECTION / ASSET_LICENSES / progress 갱신
- `./gradlew :app:assembleDebug` 성공

## 2026-05-23 (밤) — GitHub Pages Jekyll 실패 방지

### Done

- 실패 로그 확인: Pages build의 `Build with Jekyll` 단계에서 `jekyll-github-metadata`가 GitHub API `GET /repos/jeiel85/wild-haven-idle/pages` 호출 중 `401 Bad credentials` 발생
- `/docs`는 정적 `index.html` 중심이므로 Jekyll 변환이 필수가 아님을 확인
- `docs/.nojekyll` 추가로 GitHub Pages Jekyll 처리를 우회하도록 수정
- CHANGELOG / HISTORY / progress 갱신
- 커밋 `525a2f4` 생성 및 `main` 푸시
- GitHub Pages `pages-build-deployment` 성공
- GitHub Actions `Android CI` 성공

## 2026-05-23 (밤) — v0.6.3 앱 아이콘 단순화

### Done

- `codex/simplify-app-icon-v0.6.3` 브랜치 분기
- 기존 사진풍 앱 아이콘을 단순 보호구역 방패 + 큰 잎 실루엣 중심 그래픽으로 교체
- `docs/assets/wild-haven-icon-source.png` 1024×1024 원본 재생성
- `mipmap-mdpi`~`mipmap-xxxhdpi`의 `ic_launcher.png` / `ic_launcher_round.png` 재생성
- 버전 갱신: versionCode 9 → 10, versionName 0.6.2 → 0.6.3
- CHANGELOG / HISTORY / README / ART_DIRECTION / ASSET_LICENSES / 출시 노트 갱신
- `./gradlew :app:test` 성공
- `./gradlew :app:assembleDebug` 성공
- `./gradlew :app:bundleRelease` 성공
- `jarsigner -verify app-release.aab` 성공 (`-strict`는 self-signed 인증서 warning으로 실패)
- 바탕화면 복사 완료: `wild-haven-idle-v0.6.3.aab`, `wild-haven-idle-v0.6.3-release-notes.txt`
- 커밋 `e22c75a` 생성 후 `main` fast-forward 반영 및 원격 푸시
- `v0.6.3` 태그 푸시
- GitHub Actions `Android CI` / `Android Release` 성공
- GitHub Release `v0.6.3` 생성 및 APK/AAB 업로드 확인

## 2026-05-23 (저녁) — v0.6.2 mock 잔여물 정리

### Done

- `feat/v0.6.2-mock-cleanup` 브랜치 분기
- WildlifeSubject에 `supportCost` / `observationNumber` / `unlockHint` 필드 추가
- DomainMapping:
  - `supportCost` 계산 — `BalanceCalculator.calculateRecoverySupportCost(getRecoveryBaseCost(def), stage)`
  - `observationNumber` — `AnimalDefinitions.mvpAnimals` 인덱스 + 1
  - `unlockHintFor` — UnlockCondition별 한국어 안내 (보호 포인트 누적·다른 동물 회복 단계·생산량·보호 동물 누적 수)
- UI mock 교체:
  - AnimalRehabCard 비용 라벨 → `animal.supportCost`
  - LockedAnimalDiscoveryCard → unlockHint 텍스트 + "관찰 중" 배지 (mock 비용/흔적 발견 버튼 제거)
  - Hero "OBSERVATION 042" → `%03d` 동적
- ViewModel에 `dailyBonusEligible` / `dailyBonusReward` StateFlow + `claimDailyBonus()` 추가
- SanctuaryDashboardScreen에 `DailyBonusCard` 자격 시 노출
- 버전 8 → 9, 0.6.1 → 0.6.2
- 컴파일/테스트/assemble/bundle 모두 성공, 실기기 6장 검증
- jarsigner -verify 통과, 바탕화면 복사 완료

### Not Done

- 커밋·main 머지·v0.6.2 태그 푸시 (이후 자동 실행)
- Play Store 업로드 (pedaiah85@gmail.com 계정 / Chrome 새 창 사용자 대기 중)

### v0.7+ 예정

- Settings 토글 3개 DataStore 영속화
- 환경 정비 4 카테고리 도메인 확장

## 2026-05-23 (오후) — v0.6.1 도메인 통합

### Done

- `feat/v0.6.1-domain-integration` 브랜치 분기
- 새 디자인의 mock `WildHavenViewModel`을 `GameRepository` 기반 실 구현으로 교체
- `renew/DomainMapping.kt` 신규: `WildlifeSubject`/`ShelterRestoration` 매핑, hero emoji 5종, 환경 정비 활성 여부 판별
- `renew/MainActivity.kt`:
  - `WildHavenViewModel`: `points`/`pointsPerSec`/`wildlifeList`/`restorations`를 모두 `gameRepository.gameState` map으로 노출
  - `runPassiveTick`이 `addCarePoint(rate)`로 DataStore에 누적
  - 진입 시 `applyOfflineRewardIfNeeded` 결과를 OfflineRewardPopup 표시
  - `WildHavenViewModelFactory` 추가
  - `MainActivity.onCreate`에서 `GameRepository(GameStateDataStore, SystemTimeProvider)` 생성
  - hero 이모지 `when`을 `DomainMapping.heroEmojiFor`로 교체 (rabbit_001 등 5종 ID 매핑)
  - 설정 버전 표기 `v2.1.0` → `BuildConfig.VERSION_NAME`
  - `HabitatRestorationScreen`에서 `DomainMapping.isRestorationEnabled`로 4개 카드 분기 (첫 번째만 활성, 나머지 "준비 중")
- `app/build.gradle.kts`: versionCode 7 → 8, versionName 0.6.0 → 0.6.1, `buildConfig = true` 추가
- CHANGELOG v0.6.1 + Known Limitations
- 출시 노트 `store-release-notes/v0.6.1.txt` (ko 277 / en 439)
- 컴파일/테스트/assembleDebug/assembleRelease 모두 성공
- 실기기(Samsung) 5개 탭 + restore 화면 검증 — `store-graphics/v0.6.1-device-shots/wh61_01~05.png`

### Not Done

- 바탕화면 자동 복사 (커밋 후 자동 실행 예정)
- main 머지 + 태그 v0.6.1 푸시 (커밋 직후 자동 실행 예정)
- Play Store 업로드 (Chrome MCP로 pedaiah85 계정 전환 후 진행)

### v0.6.2+ 예정

- 회복 지원 버튼 텍스트 비용 표시 도메인 동기화
- 잠긴 동물 카드 흔적 발견 버튼 정리 또는 도메인 수동 unlock 추가
- 일일 보호 활동 보상 카드 새 디자인에 통합
- 환경 정비 4개 카테고리 도메인 확장

## 2026-05-23 — v0.6.0 릴리즈 준비 (디자인 전면 개편 셸)

### Done

- `design/renew` 브랜치 분기, 사용자가 별도 프로젝트(`D:\Project\wild-haven-idle-renew`)에서 만든 디자인 코드 4파일을 `com.jeiel85.wildhavenidle.renew` 서브패키지로 이식 (패키지 선언만 변경, 본문 그대로)
- AndroidManifest launcher Activity를 `.renew.MainActivity`로 교체, 기존 `.MainActivity`는 `exported=false`로 비활성화하고 코드는 보존
- 의존성 추가: `material-icons-extended`, `lifecycle-runtime-compose` (libs.versions.toml + app/build.gradle.kts)
- 버전 갱신: versionCode 6 → 7, versionName 0.5.1 → 0.6.0
- CHANGELOG v0.6.0 + Known Issue 섹션 (디자인 셸·기존 데이터 표시 보류 명시)
- 출시 노트 `store-release-notes/v0.6.0.txt` 신규 (ko 281 / en 444, 500자 한도 내)
- 로컬 서명 AAB 빌드 성공, `jarsigner -verify -strict` 통과
- 바탕화면 자동 복사 (`wild-haven-idle-v0.6.0.aab`, `wild-haven-idle-v0.6.0-release-notes.txt`)

### Known Risk (사용자 출시 강행 결정 후 진행)

- 새 MainActivity는 자체 인메모리 mock 상태만 사용 — 기존 `GameRepository`/`GameStateDataStore`/`BalanceCalculator`/`DailyBonus`와 단절
- v0.5.1 사용자가 v0.6.0 받으면 진행 상태(포인트, 동물 회복도, 일일 보너스)가 화면에서 사라짐
- DataStore preferences는 삭제되지 않으므로 다음 패치에서 복원 가능

### Not Done

- main 머지 + 태그 v0.6.0 푸시 (커밋 직후 자동 실행 예정)
- 실기기 사이드로드 검증 (사용자 수동 단계)
- Play Console 업로드 (사용자 수동 단계)
- 다음 패치: mock ViewModel을 기존 도메인/Repository로 교체

## 2026-05-15 (저녁) — v0.5.1 릴리즈 준비

### Done

- 버전 갱신: versionCode 5 → 6, versionName 0.5.0 → 0.5.1 (`app/build.gradle.kts`, SettingsScreen 표기)
- CHANGELOG Unreleased → v0.5.1 - 2026-05-15 승격, Build/CI · Verification 추가
- 출시 노트 신규: `store-release-notes/v0.5.1.txt` (ko-KR 269 / en-US 427자, 500자 한도 안)
- 로컬 서명 AAB 빌드 성공: `app-release.aab` 4.64 MB
  - R8 활성 유지 (`minifyReleaseWithR8` 통과), mapping.txt AAB BUNDLE-METADATA에 자동 포함
  - `jarsigner -verify` → `jar verified.`
- 바탕화면 자동 복사 (Play Console 업로드 가속):
  - `C:\Users\jeiel\OneDrive\바탕 화면\wild-haven-idle-v0.5.1.aab`
  - `C:\Users\jeiel\OneDrive\바탕 화면\wild-haven-idle-v0.5.1-release-notes.txt`

### Not Done

- 태그 v0.5.1 푸시 (커밋 직후 자동 실행 예정)
- 실기기 사이드로드 검증 (사용자 수동 단계)
- Play Console 업로드 (사용자 수동 단계)

## 2026-05-15 (오후) — Phase 0.5 P4 1차: 홈 카드/버튼 마이크로 폴리시

### Done

- 홈 화면 카드 순서 재정렬: `헤더 → 타이틀 → 보호 포인트 → 지금 추천 → 다음 해금 → 일일 보상 → 보호구역 확장 → 동물 목록 → 보조 navigation`
  - 사용자 요구 우선순위 `현재 보호구역 상태 → 보호 포인트 → 추천 행동 → 보상/진행`을 첫 스크롤에서 한눈에 읽히게 정렬
  - 기존 순서에서는 일일 보상이 추천 위에 있어 추천 행동의 강조가 약했다 — 추천을 보호 포인트 바로 아래로 끌어올림
- 추천 카드(`RecommendedActionCard`) 강조 격상
  - 컨테이너 색: `tertiaryContainer` → `primaryContainer`
  - tonal elevation: `sm` → `md`
  - 메인 버튼 색: `tertiary` → `primary` (기본 머티리얼 톤 사용)
  - `onPrimaryContainer` 텍스트 색으로 정합성 유지
- 보호구역 확장 카드(`SanctuaryUpgradeCard`) 강조 하향
  - 컨테이너 색: `primaryContainer` → `surface`, `tonalElevation = sm` 추가
  - 추천 카드와 동일 색이 경쟁하는 문제 해소
- 보호 중인 동물 카드(`AnimalRecoveryCard`) tonal elevation `md` → `sm` 통일
- 홈 하단 도감/설정 버튼: `Button(filled)` → `OutlinedButton` (낮은 강조)
  - 보조 행동이 메인 행동만큼 강하게 보이던 문제 해소
- 보호구역 헤더 `Lv.N` 라벨 가독성 보강
  - 반투명 흰색 알약 배경(`shapes.small` + 82% alpha)
  - 텍스트 색 `#3A4F3A` → `#1F3A28` (헤더 PNG의 잎 영역 위에서도 식별)
- 에셋 분류 규칙 항구화: `docs/ART_DIRECTION.md` §11 신설
  - `keep` / `repurpose` / `replace` 정의
  - 현재 분류표 (동물 5종 PNG + 헤더 PNG + 앱 아이콘 + AnimalSilhouette = `keep`, 스토어 그래픽 = `review`, `repurpose`/`replace` 후보 없음)
  - 의심 에셋 처리 절차 (분류 → 기록 → 새 에셋 생성 → 한 PR 교체)
- 검증
  - `./gradlew :app:compileDebugKotlin` 성공
  - `./gradlew :app:testDebugUnitTest` 성공 (회귀 없음)

### Not Done

- 실기기/Compose Preview 시각 회귀 점검 (Android Studio 미사용 환경, 다음 세션 또는 사용자 사이드로드 시 확인 필요)
- 360dp 작은 화면에서 OutlinedButton 두 개의 텍스트 잘림 여부 시각 확인 (`maxLines=1` + Ellipsis는 적용됨)
- MilestoneCard 진행률 타이포 추가 정돈 (현재 % 라벨만 강조됨) — P4 후속
- SanctuaryHeader Lv 라벨에 도감 진척 등 추가 정보 결합 검토 — P4 후속
- Phase 0.5 P5 (모션 timing/easing 토큰 통일) — 미착수

## 2026-05-15

### Done

- 다음 세션용 디자인 개선 방향 정리
- 사용자 피드백 반영: 현재 디자인 인상이 좋지 않으며, 기존 이미지 에셋을 전부 대체할지 고민 중
- 판단 기록: 에셋 전면 폐기보다 `keep` / `repurpose` / `replace` 분류를 먼저 수행
- 현재 동물 5종 PNG와 보호구역 헤더 PNG는 우선 `keep` 후보로 유지
- 다음 작업 후보를 Phase 0.5 P4 카드/버튼 마이크로 폴리시로 좁힘
- P4 세부 체크리스트를 `.agent/tasks.md`에 추가
- 구체 인계 메모를 `.agent/session-handoff.md`에 추가

### Not Done

- 실제 UI 코드 변경 없음
- 새 이미지 에셋 생성/교체 없음
- 스크린샷 기반 시각 검수 없음
- Gradle 빌드/테스트 실행 없음 (문서 인계 메모만 변경)

## 2026-05-13

### Done

- Initial project direction defined
- Repository name recommended: `wild-haven-idle`
- IP and ethics policy drafted
- MVP scope defined
- Android technical structure drafted
- Agent workflow rules integrated
- Initial document package generated
- Android Compose project scaffold added
- Application ID set to `com.jeiel85.wildhavenidle`
- MVP domain models and animal definitions added
- BalanceCalculator and unit tests added
- Simple HomeScreen MVP added
- Local Android SDK path configured through untracked `local.properties`
- DataStore save/load added for MVP game state
- Home screen now ticks care points and shows offline reward on return
- GitHub Actions passed for PR #1 after fixing Gradle Wrapper execute permission
- Release keystore created outside the repository
- Release signing secrets registered in GitHub Actions
- Signed release APK and AAB generated locally
- Signed release APK and AAB generated in GitHub Actions Android CI for PR #2
- App launcher icon generated and wired into Android resources
- Release workflow publishes signed APK/AAB to GitHub Releases on `v*` tag push
- GitHub Pages page surfaces a Download APK call-to-action linking to latest release

### 2026-05-13 (afternoon)

- Compose Navigation dependency added (navigation-compose 2.9.0)
- AppNavGraph with 4 routes (Home, Animals, Archive, Settings) created
- AnimalListScreen + ViewModel: 구조 동물 목록, 회복 지원, 보호구역 업그레이드
- ArchiveScreen + ViewModel: 도감 화면 (LOCKED/DISCOVERED/PROTECTED 상태 표시)
- SettingsScreen: 데이터 초기화 (확인 대화상자 포함), 버전 정보
- GameRepository 확장: supportAnimalRecovery, upgradeSanctuary, resetData, applyUnlocks
- BalanceCalculator.getRecoveryBaseCost 추가 (희귀도별 회복 비용)
- CheckUnlockConditionsUseCase 추가: CarePoint/회복단계/생산량/보호동물수 조건 체크
- HomeScreen에 네비게이션 버튼 추가 (구조 동물, 도감, 설정)
- MainActivity에서 AppNavGraph 사용하도록 변경
- 해금 조건 자동 체크: 상태 변경 시마다 신규 동물 해금 확인
- Build + test 통과 확인

### Not Done

- Remote repository main branch not confirmed
- Separate manual/tag release workflow has not been triggered yet (first `v*` tag not pushed)
- Art assets are placeholder/generated; self-made art not yet created
- Localization resources (Korean/English) not yet added
- Unit tests for new screens/use cases not yet added

## 2026-05-14

### Done

- 상용화 개선 계획 문서 추가: `docs/COMMERCIALIZATION_PLAN.md` (Phase 1/2/3 우선순위와 비목표 정리)
- Phase 1 P1: 첫 사용자 온보딩 오버레이 구현
  - `GameState.onboardingCompleted` 플래그 추가
  - DataStore 키 `onboarding_completed` 추가, 기존 사용자 마이그레이션 기본값 = true (재노출 방지)
  - `GameRepository.markOnboardingCompleted()` 추가
  - `HomeUiState.showOnboarding` 추가, `BuildHomeUiStateUseCase`에서 플래그 전파
  - `OnboardingOverlay` (3-step) 컴포저블 추가, `HomeScreen`에서 신규 데이터 시 1회 노출
  - 단위 테스트 3개 추가: `BuildHomeUiStateUseCaseTest`
- 검증: `./gradlew :app:compileDebugKotlin` / `./gradlew :app:testDebugUnitTest` 모두 성공
  - 신규 테스트 3개 통과 확인 (`BuildHomeUiStateUseCaseTest`)
  - 실기기/에뮬레이터 시각 확인은 이번 작업에서 수행하지 않음

### Not Done

- 추천 다음 행동 단일 카드 (Phase 1 P2)
- 작은 화면 가독성 정리 (Phase 1 P3)
- 일일 접속 보상, 회복 마일스톤 축하 다이얼로그 (Phase 2)
- 일일 과제, 도감 진척 카드, 보호구역 마일스톤 보상 (Phase 3)

### 2026-05-14 (오후) — v0.3.0 릴리즈 준비

- versionCode 3 / versionName 0.3.0으로 갱신, 설정 화면 표기 동기화
- CHANGELOG의 Unreleased를 v0.3.0으로 승격
- `store-release-notes/v0.3.0.txt` 신규: `<ko-KR>`, `<en-US>` 태그 형식 (Play Console 다국어 출시 노트)
- 로컬 서명 AAB 빌드: `app/build/outputs/bundle/release/app-release.aab` (8.8 MB)
- `jarsigner -verify` 결과 `jar verified.`
- 태그 v0.3.0 푸시 → Android Release 워크플로 성공 → GitHub Release 자동 생성
- "새 버전 만들기" 워크플로 메모리에 태그 푸시 자동화 단계 추가

### 2026-05-14 (v0.5.0 묶음 릴리즈)

- versionCode 5 / versionName 0.5.0
- CHANGELOG Unreleased → v0.5.0 승격 (추천 카드 + 가독성 + R8 + 일일 보상 묶음)
- store-release-notes/v0.5.0.txt 신규 (ko 222 / en 405자)
- 로컬 서명 AAB: 4.85 MB (R8 활성, mapping/baseline.prof 자동 포함, jarsigner verified)
- 다음: 커밋·푸시 → 태그 v0.5.0 푸시 → Android Release 워크플로 자동 트리거 → GitHub Release 자동 생성

### 2026-05-14 (일일 보상) — Phase 2 P1: 일일 보호 활동 보상

- GameState에 lastDailyBonusClaimedAtMillis 추가 (nullable)
- DataStore 키 last_daily_bonus_claimed_at, 키 없는 기존 사용자는 자동 자격 부여
- domain/dailybonus/DailyBonusRules: 자정 경계 자격 판정 + 생산량 × 3시간 보상 (50pt 하한)
- GameRepository.claimDailyBonus(), HomeViewModel.claimDailyBonus()
- BuildHomeUiStateUseCase invoke에 nowMillis 인자 추가, dailyBonus 채움
- DailyBonusCard composable (RecommendedActionCard 위에 노출, 자격 있을 때만)
- 카드 형태로 사용자 자율성 존중 — 무시·능동 수령 가능 (다이얼로그 회피)
- 단위 테스트 8건 추가 (DailyBonusRules 6 + UiState 자격 2), 총 20건 통과
- compileDebugKotlin / testDebugUnitTest 성공

### 2026-05-14 (작은 화면) — Phase 1 P3: 360dp 가독성 보호

- 홈 + 도감의 모든 사용자 노출 텍스트에 maxLines + overflow=Ellipsis 적용
- 좌·우 Row(SpaceBetween) 패턴: 좌측에 weight(1f, fill=false) + 우측에 padding(start) → 우측 라벨이 절대 잘리지 않음
- 도감 카드 동물 설명: maxLines=3로 카드 높이 일관성
- 큰 숫자 시나리오 Preview 추가 (widthDp=360, Lv.99, 1.5M 포인트, 999/sec)
- compileDebugKotlin / testDebugUnitTest 성공 (회귀 없음)

### 2026-05-14 (R8) — R8 활성화: 가독화 파일 + 크기 절반

- Play Console "가독화 파일 없음" 경고 대응
- isMinifyEnabled=true + isShrinkResources=true
- proguard-rules.pro에 SourceFile/LineNumberTable 보존
- AAB 크기 10.2 → 4.8 MB (~53% 감소)
- mapping.txt 24 MB가 AAB BUNDLE-METADATA에 자동 포함 → Play Console 인식
- baseline.prof도 함께 포함 (보너스)
- bundleRelease 성공, jarsigner verified
- ⚠️ release APK 실기기 동작 확인 미수행 — 다음 릴리즈 전 필수

### 2026-05-14 (v0.4.0 이후) — Phase 1 P2: 단일 추천 다음 행동 카드

- 홈 `CarePointPanel` 아래에 "지금 추천" 카드 추가
- 추천 우선순위: 보호구역 확장 > ROI 최고 동물 회복 > 가장 싼 행동까지 대기 시간
- `RecommendedAction` sealed 인터페이스, `recommendAction`/`waitForNext` 헬퍼
- 기존 카드는 모두 유지 — 추천은 강조이고 대체가 아님
- 단위 테스트 4건 추가 (총 7건 통과)
- compileDebugKotlin / testDebugUnitTest 성공

### 2026-05-14 (심야 마무리) — v0.4.0 릴리즈 준비

- versionCode 4 / versionName 0.4.0으로 갱신, 설정 화면 표기 동기화
- CHANGELOG의 Unreleased를 v0.4.0으로 승격
- store-release-notes/v0.4.0.txt 신규: ko-KR 209자 / en-US 417자 (한도 내)
- 로컬 서명 AAB: app-release.aab (10.2 MB, versionName 0.4.0)
- jarsigner -verify → jar verified.
- 다음: 커밋·푸시 → 태그 v0.4.0 푸시 → Android Release 워크플로 자동 트리거 → GitHub Release 자동 생성

### 2026-05-14 (심야, 헤더) — Phase 0.5 P2 완료: 보호구역 헤더 PNG 도입

- 사용자가 ChatGPT Plus에서 헤더 풍경 1장 생성 (재시도 불필요)
- 5-게이트 모두 ✅, 동물 5종과 시리즈 일관성 매우 높음
- 1672×941 → 960×540 LANCZOS + 256-color quantize → 395 KB
- SanctuaryHeader 절차적 풍경 코드 약 110줄 제거, Image로 교체
- 동물 스프라이트/Floater/Lv 라벨/탭 제스처는 그대로 유지
- 트레이드오프: Lv별 나무 증가 시각 효과·미세 모션(구름/태양/나무 흔들림) 사라짐
- compileDebugKotlin / testDebugUnitTest 성공

### 2026-05-14 (심야 후속) — Phase 0.5 P3 완료: 동물 5종 PNG 전면 교체

- 사용자가 ChatGPT Plus에서 fox/deer/owl/lynx 각 1장 생성 (한 번에 통과)
- 에이전트 검수: 5-게이트 모두 ✅, rabbit과 동일 작가 시리즈로 보일 정도의 일관성
- PIL LANCZOS + 256-color quantize → 4장 모두 191~219 KB
- animalDrawableMap에 4개 추가, color 파라미터 제거(모든 호출부 기본값만 사용)
- AnimalSilhouette(LOCKED)은 그레이 통일감을 위해 절차적 Canvas 유지
- compileDebugKotlin / testDebugUnitTest 성공
- 다음: Phase 0.5 P2 (보호구역 헤더 PNG) → 카드 배경

### 2026-05-14 (심야) — Phase 0.5 P2 시작: AI 서비스 잠금 + rabbit_001 PNG 도입

- 사용자의 ChatGPT Plus(DALL·E 3) + Gemini Advanced(Imagen 3) 두 구독으로 rabbit_001 시연 진행
- 에이전트가 8장 직접 시각 검수 → 5-게이트 평가 → DALL·E 3로 잠금 결정 (톤 일치/4장 일관성에서 우세, Imagen은 4-in-1 그리드/액자 마진으로 카드 시스템 부적합)
- ART_DIRECTION §8.1에 잠금 기록, ASSET_LICENSES §2에 rabbit_001 메타 추가, bakeoff 결정 기록 완료
- 채택본 dalle3-1 → PIL LANCZOS 다운샘플(1254→512) + 256-color quantize → 218 KB → `app/src/main/res/drawable-nodpi/wh_animal_rabbit_001.png`
- `AnimalIllustration`에 `animalDrawableMap` 추가 — 매핑 있으면 PNG, 없으면 절차적 Canvas (점진 교체 패턴)
- compileDebugKotlin / testDebugUnitTest 모두 성공 (8건)
- 4종 프롬프트(`wh_animal_{fox,deer,owl,lynx}_001.txt`) 사전 준비 — Subject 슬롯만 교체, 나머지 4슬롯 동일

### 2026-05-14 (밤) — Phase 0.5 P1 토큰 시스템 도입

- `core/design/`에 5개 토큰 파일 신설 (Color/Typography/Shapes/Spacing/Elevation) + Theme.kt 재작성
- 머티리얼3 토큰(ColorScheme/Typography/Shapes)과 본작 고유 토큰(WildHavenColors/Spacing/Elevation/TextStyles)을 한 번에 주입
- `WildHavenTheme` 함수와 같은 이름의 object 접근자 공존 (머티리얼3 패턴) — `WildHavenTheme.spacing.lg` 형태 접근
- 5개 화면(HomeScreen, OnboardingOverlay, SettingsScreen, ArchiveScreen, SanctuaryHeader)을 토큰 참조로 전환
- 시각 출력은 같은 값을 토큰 경유로만 바꿈 — 회귀 위험 최소화
- 검증: compileDebugKotlin / testDebugUnitTest 모두 성공 (8건)

### 2026-05-14 (저녁) — Phase 0.5 디자인 트랙 개시

- 비주얼 인상이 "절차적 Compose Canvas + 머티리얼 기본값"으로 졸업작품 톤에 머무름을 인지
- 에셋 확보 경로 비교 후 *AI 생성 + 사람 검수* 방식으로 결정 (Kenney 등 CC0 팩으로는 "야생동물 5종 + 보호구역" 일관 톤 확보 어려움)
- `docs/ART_DIRECTION.md`에 §8~§10 신설:
  - 사용 가능 서비스 3종 비교 (Adobe Firefly 추천), 한 번에 하나만 사용 원칙
  - 5-슬롯 프롬프트 템플릿, 고정 스타일 앵커, 고정 네거티브
  - 시드/Reference 운영, Play Console 공시, 사람 검수 5단계 게이트
  - 디렉터리 규약 (`docs/assets/source/`, `app/src/main/res/drawable-nodpi/`, `wh_*` 명명), 해상도 가이드
- `docs/ASSET_LICENSES.md`에 AI 생성 에셋 메타 컬럼(§2) 추가, 라이선스 분류 정의, 프롬프트 SHA-256 기록 방식 도입
- `docs/COMMERCIALIZATION_PLAN.md`에 §0.5 Design Polish 트랙 5개 항목(P1~P5) 추가
- `.agent/tasks.md`에 Phase 0.5 태스크 등록 (파이프라인 문서화는 완료 표시)
- 코드 변경 없음 — 빌드/테스트 영향 없음
