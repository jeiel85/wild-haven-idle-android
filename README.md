# Wild Haven — 와일드 헤이븐

[![Android CI](https://github.com/jeiel85/wild-haven-idle-android/actions/workflows/android.yml/badge.svg)](https://github.com/jeiel85/wild-haven-idle-android/actions/workflows/android.yml)
[![Release](https://img.shields.io/badge/GitHub%20Release-APK-213b2b)](https://github.com/jeiel85/wild-haven-idle-android/releases/latest)

**물이 돌아오는 골짜기.** 불이 지나가고 물이 마른 땅을 되살리고, 다친 야생동물을 돌봐 야생으로 돌려보내는 안드로이드 게임입니다.

![해 질 녘의 골짜기](docs/assets/valley.jpg)

*Wild Haven is an Android game about bringing a burned, dried-out valley back to life and returning the animals you care for to the wild.*

| | |
|---|---|
| 소개 | <https://jeiel85.github.io/wild-haven-idle-android/> |
| 내려받기 | [최신 GitHub 릴리스](https://github.com/jeiel85/wild-haven-idle-android/releases/latest) |
| 개인정보처리방침 | <https://jeiel85.github.io/wild-haven-idle-android/privacy.html> |
| 버전 | `1.0.0` (versionCode 15) |
| 패키지 | `com.jeiel85.wildhavenidle` · Android 8.0 이상 |

## 어떤 게임인가

- **살아 있는 골짜기**: 숲과 습지와 산이 한 땅으로 이어져 있습니다. 손가락으로 밀어 걸어 다니고, 시각은 기기의 시계를 따라 바뀝니다. 가꾼 만큼 풀이 돋고 물이 돌아옵니다.
- **제 걸음으로 사는 동물 열일곱**: 풀을 뜯고, 물을 마시고, 쉬고, 밤에 다닙니다. 누르면 곁에 앉아 지켜볼 수 있고, 곁에 있으면 더 빨리 쉽니다.
- **돌보고 돌려보내기**: 흔적을 따라가 만나고, 스무 단계를 돌봐 야생으로 보냅니다. 돌아간 동물에게서는 소식이 옵니다.
- **순간 기록**: 동물마다 세 가지 모습을 사진으로 남겨 도감을 채웁니다.
- 접속하지 않아도 나빠지는 것이 없습니다. 계정과 서버가 없고, 기록은 기기에만 있습니다.
- 광고는 고를 때만 나오고, 한 번 구매해 없앨 수 있습니다([수익화](docs/MONETIZATION.md)).

## 만든 방법

그림 파일을 붙인 것이 아니라 골짜기를 실시간으로 그립니다. 게임 엔진 없이 OpenGL ES 3.0으로 직접 그리고, 땅·식물·동물은 파이썬이 수식으로 빚어 굽습니다. 소리도 합성했습니다. 구조는 [기술 설계](docs/TECH_SPEC.md)에 있습니다.

```text
app/src/main/java/com/jeiel85/wildhavenidle/
  domain/   규칙          data/   저장          world/   골짜기(안드로이드 의존 없음)
  view/     기기에 올리기   renew/  화면과 소리    shop/    구매와 광고
tools/      desk(PC에서 같은 그림 그리기) · world(땅·동물 굽기, 진행 재는 봇) · audio · device(덮어 설치 점검)
```

## 빠른 시작

필수 환경:

- JDK 17 이상
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Windows에서는 `gradlew.bat`, Linux/macOS/CI에서는 `./gradlew` 사용

로컬 SDK 경로가 자동 인식되지 않으면 저장소 루트의 `local.properties`에 개인 환경 경로를 설정합니다. 이 파일은 커밋하지 않습니다.

```properties
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

검증:

```bash
./gradlew test
./gradlew assembleDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

## 릴리즈 빌드

릴리즈 APK/AAB는 keystore를 저장소 밖에 보관하고, 로컬 환경 변수 또는 GitHub Actions Secrets로만 주입합니다.

필요한 환경 변수:

```text
ANDROID_RELEASE_KEYSTORE_PATH
ANDROID_RELEASE_KEYSTORE_PASSWORD
ANDROID_RELEASE_KEY_ALIAS
ANDROID_RELEASE_KEY_PASSWORD
```

로컬 release 빌드:

```bash
./gradlew assembleRelease bundleRelease
```

GitHub Actions에서는 다음 Secrets를 사용합니다.

```text
ANDROID_RELEASE_KEYSTORE_BASE64
ANDROID_RELEASE_KEYSTORE_PASSWORD
ANDROID_RELEASE_KEY_ALIAS
ANDROID_RELEASE_KEY_PASSWORD
```

현재 release workflow:

- `Android CI`: PR/main 검증, debug APK, signed release APK/AAB artifact 생성
- `Android Release`: 수동 실행 또는 `v*` 태그 푸시로 signed release artifact 생성
- `Play release`: `v*` 태그 푸시(또는 수동 실행)로 Play용 AAB를 빌드해 Play 테스트 트랙(현재 `alpha` = 비공개 테스트)에 올림

### Play 업로드

`v*` 태그 하나를 올리면 두 워크플로가 따로 돕니다. `Android Release`는 GitHub 릴리스(APK)만 만들고 Play에는 올리지 않으며, Play 업로드는 `Play release`만 합니다. 그래서 같은 태그로 Play에 두 번 올라가지 않습니다.

- `Play release`는 GitHub 환경 `play`에서 돌고, 이 환경은 jeiel85의 승인을 받아야 시작합니다(배포 정책: `main` 브랜치·`v*` 태그만). 서명 키(`ANDROID_RELEASE_*`)와 `PLAY_SERVICE_ACCOUNT_JSON`은 이 환경의 Secrets에 있습니다.
- 태그 `vX.Y.Z`는 `app/build.gradle.kts`의 `versionName`과 같아야 하고, `store-release-notes/vX.Y.Z.txt`(`<ko-KR>`·`<en-US>` 블록, 각 500자 이내)가 있어야 합니다. 둘 중 하나라도 어긋나면 빌드 전에 멈춥니다.
- 순서: 시험 → `bundleRelease` → 키스토어 인증서 SHA-256이 Play 업로드 키(`D6:75:4C:…:7C:A5`)와 같은지 확인 → 트랙 상태 조회 → 첫 트랙에 AAB 업로드(AAB 서명 지문·versionCode 재확인) → 나머지 트랙에 같은 versionCode 붙이기 → 트랙 상태 조회. 키스토어는 마지막에 지웁니다. 업로드 스크립트는 [tools/play-publish.ps1](tools/play-publish.ps1)(전역 `play-publish` 스킬의 복사본)입니다.
- Actions 화면에서 `Play release`를 수동 실행할 때 `dry_run`을 켜면 빌드·서명 확인·트랙 조회까지만 하고 올리지 않습니다.
- Play 업로드는 이 워크플로가 맡으므로, 로컬에서 `play-publish`로 같은 버전을 다시 올리거나 바탕화면 AAB를 Play Console에 손으로 올리지 않습니다. 같은 versionCode는 Play가 거부합니다. 워크플로가 실패했을 때만 원인을 고친 뒤 수동 실행으로 다시 올립니다.

## Play Store 준비 자료

스토어 등록에 필요한 공개 자료는 저장소에 함께 정리되어 있습니다.

| 자료 | 위치 |
|---|---|
| 앱 아이콘 512px | [store-graphics/icon-512.png](store-graphics/icon-512.png) |
| 기능 그래픽 1024×500 | [store-graphics/feature-graphic-1024x500.png](store-graphics/feature-graphic-1024x500.png) |
| 휴대전화 스크린샷 | [store-graphics/screenshots](store-graphics/screenshots/) |
| 현재 Play Console 업로드 묶음 | [store-graphics/play-console-current](store-graphics/play-console-current/) |
| 버전별 출시 노트 | [store-release-notes](store-release-notes/) |
| 개인정보처리방침 | [docs/privacy.html](docs/privacy.html) |

## 개발 원칙

Wild Haven Idle은 야생동물 보호구역 복원 게임입니다. 동물을 소유물처럼 다루거나 접속하지 않았다는 이유로 피해를 주는 구조를 만들지 않습니다.

다음을 추가하지 않습니다.

- 로그인 또는 계정
- 클라우드 동기화
- 띠 광고, 강제 전면 광고, 동물 구조를 조건으로 거는 결제
- 분석 SDK
- 푸시 알림
- 실제 기부 또는 현실 단체 연계 암시

자세한 정책은 [IP and Ethics](docs/IP_AND_ETHICS.md)를 확인하세요.

## 문서

| 문서 | 내용 |
|---|---|
| [AGENTS.md](AGENTS.md) | AI 코딩 에이전트 작업 규칙 |
| [GAME_DESIGN.md](docs/GAME_DESIGN.md) | 게임 기획과 MVP 범위 |
| [TECH_SPEC.md](docs/TECH_SPEC.md) | Android 기술 설계 |
| [BALANCE.md](docs/BALANCE.md) | 생산량, 비용, 해금 밸런스 |
| [ART_DIRECTION.md](docs/ART_DIRECTION.md) | 아트 방향과 금지 표현 |
| [ASSET_LICENSES.md](docs/ASSET_LICENSES.md) | 에셋 출처와 라이선스 기록 |
| [IP_AND_ETHICS.md](docs/IP_AND_ETHICS.md) | IP 안전성과 윤리 정책 |
| [ROADMAP.md](docs/ROADMAP.md) | 단계별 개발 계획 |
| [MIGRATION.md](docs/MIGRATION.md) | 저장 데이터 마이그레이션 정책 |

## 작업 흐름

1. `main`을 최신 상태로 동기화합니다.
2. 작업별 브랜치를 만듭니다.
3. 코드와 관련 문서를 함께 갱신합니다.
4. `./gradlew test`와 필요한 빌드를 실행합니다.
5. 변경 범위를 확인한 뒤 커밋합니다.
6. PR에서 GitHub Actions 결과를 확인합니다.

## 라이선스

모든 권리 보유(All rights reserved)입니다. 2026-12-28 이전 버전은 MIT 라이선스로 공개했고, 그 버전에는 그 조건이 그대로 적용됩니다. 자세한 내용은 [LICENSE](LICENSE)에 있습니다.

이미지, 아이콘, 사운드 등 에셋은 별도 출처와 사용 권한을 [ASSET_LICENSES.md](docs/ASSET_LICENSES.md)에 기록합니다.
