# Tasks

## 1.0.0 뒤에 할 일

- [x] 합친 뒤: 태그, Play 비공개 테스트, 스토어 아이콘·글·그림 교체(2027-01-02, 검토에 제출함)
- [ ] Play 검토 결과 확인. 정식 출시는 사용자가 따로 정한다
- [ ] 개선 후보는 이슈 #19(`Hardening candidates: v1.0.0`)
- [ ] 진짜 기기에서 소리 크기의 균형, 오래 켜 둘 때의 발열과 배터리 확인
- [x] 앱 이름 표시: 한국어 기기에서 `와일드 헤이븐`, 그 밖에는 `Wild Haven`(2027-01-02 사용자 결정)
- [ ] 실제 광고 ID와 `remove_ads` 상품(사용자)

> 아래는 0.8.0까지의 기록이다.

## Now

- [ ] Create GitHub repository `wild-haven-idle`
- [x] Create Android Compose project
- [x] Set applicationId to `com.jeiel85.wildhavenidle`
- [x] Add domain models
- [x] Add BalanceCalculator
- [x] Add unit tests for BalanceCalculator
- [x] Add simple HomeScreen MVP
- [x] Create release keystore backup outside repository
- [x] Configure signed release APK/AAB builds
- [x] Add GitHub Actions release workflow using repository secrets
- [x] Add game identity app icon
- [x] Simplify app launcher icon for small-size readability
- [x] Redraw launcher icon (red fox asleep on a leaf) and add adaptive icon resources (v0.6.5)
- [ ] Replace Play listing icon and feature graphic in `store-graphics/` with the new icon art when the listing is updated
- [x] Publish GitHub Release with signed APK/AAB on tag push
- [x] Surface APK download CTA on GitHub Pages
- [x] Refresh public GitHub surfaces for latest version

## Next

- [x] Install/configure Android SDK locally or verify GitHub Actions build environment
- [x] Add DataStore save/load
- [x] Add offline reward dialog
- [x] Add animal recovery list
- [x] Add archive screen
- [x] Add settings screen
- [x] Add data reset action
- [x] Add navigation with Compose Navigation

## Later

- [x] Add habitat expansion
- [x] Add self-made art assets
- [ ] Add localization resources for Korean and English
- [ ] Add optional reward ads only after MVP validation
- [ ] Add cloud sync only after separate approval

## Commercialization Phase 0.5 — Design Polish (per docs/COMMERCIALIZATION_PLAN.md §0.5)

- [x] Pin asset pipeline (AI service selection rules, prompt template, license logging) in `docs/ART_DIRECTION.md` §8~§10
- [x] P1: Tokenize visual system in `WildHavenTheme` (color/typography/spacing/radius/elevation)
- [x] Decide AI image service — **locked: OpenAI gpt-image-1 / DALL·E 3 (ChatGPT Plus)** after rabbit_001 bake-off (2026-05-14)
- [x] P2: Replace sanctuary header with one AI-generated landscape PNG (`wh_habitat_forest_001.png`, 960×540, 395 KB) — SanctuaryHeader의 절차적 풍경 캔버스 제거, 동물 스프라이트/Floater/Lv 라벨 유지
- [x] P3: Generate 5 animal illustrations and switch `AnimalIllustration` to PNG
  - [x] `wh_animal_rabbit_001.png` (dalle3-1, 512×512 quantized 218 KB)
  - [x] `wh_animal_fox_001.png` (211 KB)
  - [x] `wh_animal_deer_001.png` (212 KB)
  - [x] `wh_animal_owl_001.png` (191 KB)
  - [x] `wh_animal_lynx_001.png` (219 KB)
  - [x] `AnimalIllustration` map switch: 5종 모두 PNG, `color` 파라미터 제거 (절차적 호출 폐기)
  - [x] `AnimalSilhouette` (LOCKED) 절차적 Canvas 유지 — 그레이 통일감 위해 의도적 보존
- [ ] P4: Card/button micro-polish (shadow, radius, spacing, progress typography)
  - [x] Audit Home first screen before generating/replacing more assets (2026-05-15)
  - [x] Keep current animal/header PNGs unless a concrete `replace` reason is found (현재 분류는 모두 `keep`)
  - [x] Classify any questionable asset as `keep` / `repurpose` / `replace` — `docs/ART_DIRECTION.md` §11 신설
  - [x] Make primary action hierarchy clear: current status → care points → recommended action → rewards/progress — 카드 순서 재정렬 적용
  - [x] Tune card background/elevation/radius/spacing/button emphasis through `WildHavenTheme` tokens — 추천 카드 강조, 보조 버튼 Outlined, elevation 정렬
  - [ ] Verify normal and 360dp previews for text overlap, button clipping, and image crowding — 실기기/Studio Preview 시각 회귀 점검 후속
  - [ ] (후속) MilestoneCard 진행률 타이포 추가 정돈 (현재 % 라벨만 강조됨)
  - [ ] (후속) SanctuaryHeader 위 Lv 라벨에 도감 진척 등 추가 정보 결합 검토
- [ ] P5: Motion timing/easing tokens unified

## Commercialization Phase 1 (per docs/COMMERCIALIZATION_PLAN.md)

- [x] First-run onboarding overlay (3-step intro on Home, shown only for fresh data)
- [x] Highlight a single recommended next-action card on Home (RecommendedActionCard, sealed RecommendedAction with Upgrade/SupportRecovery/WaitForNext)
- [x] Tighten care point / production readability on small screens (maxLines/overflow + Row weight 보호, 360dp 큰 숫자 Preview)

## Commercialization Phase 2

- [x] Local daily login bonus (DailyBonusRules + DailyBonusCard, 자정 경계 기준 1일 1회, 보상 = 생산량 × 3시간 with 50pt 하한)
- [ ] First-recovery milestone celebration dialog (per animal, once)
- [ ] Offline reward dialog: append a 1-line next-step suggestion

## Commercialization Phase 3

- [ ] Daily missions (3 rolling, local) with progress and reward
- [ ] Archive progress card on Home
- [ ] Sanctuary milestone rewards (Lv.5/10/20 once)

## v0.7.0 완성도 수정 (2026-12-26)

- [x] 야생 복귀 동작 구현
- [x] 화면 복귀 시 오프라인 정산
- [x] 회복 지원 버튼 비용 기준, 초당 수치 표시 수정
- [x] 설정의 동작하지 않는 스위치 제거, 데이터 초기화 추가
- [x] 첫 실행 안내, 동물·서식지 그림 사용
- [x] 다크 모드 글자색(밝은 배색 고정), 탭 상태 유지, 표기·오타
- [ ] 기기에서 위 항목 확인 후 PR #9 병합과 `v0.7.0` 태그

### 제품 결정이 필요해 만들지 않은 것

- [ ] "준비 중" 서식지 3종(조용한 숲길 정비, 밀집 관목 덤불숲 확장, 종합 자연 치유 지원소) — 만들지, 카드를 뺄지
- [ ] 배경음·진동·알림 — 넣을지(알림은 권한 정책 변경 필요)
- [ ] 영어 지원(문자열 리소스 분리)
- [ ] 홈 조언 카드 문구가 앱에 없는 기능을 언급함 — 문구 정리
- [ ] 다크 배색(고정 색을 colorScheme 역할로 옮긴 뒤)

### Hardening candidates: v0.7.0

- [ ] 야생 복귀 확인 절차 — 되돌릴 수 없는 동작인데 확인 없이 한 번에 실행됨 — 관찰 기록 화면
- [ ] 저장 실패 안내 — I/O 오류 때 동작을 건너뛰고 로그만 남겨 사용자는 눌러도 반응이 없다고 느낌 — 모든 사용자 동작
- [ ] 화면 단위 UI 테스트 없음 — 버튼 활성 조건·대화상자는 단위 테스트로만 간접 확인됨 — `renew/MainActivity.kt`
- [ ] `renew/MainActivity.kt` 한 파일에 ViewModel과 모든 화면이 있음 — 변경 때 회귀 범위가 넓음 — 화면 전체
- [ ] 쓰이지 않는 이전 UI(`presentation/`)가 남아 있음 — 일러스트 컴포넌트만 새 화면에서 사용 — 빌드 크기·혼동
- [ ] `Icons.Default.HelpOutline` 사용 중단 경고 — AutoMirrored 버전으로 교체 — 잠긴 동물 카드
