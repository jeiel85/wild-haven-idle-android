# ASSET_LICENSES.md

# Wild Haven Idle 에셋 라이선스 기록

모든 이미지, 아이콘, 폰트, 효과음, 배경음악, 일러스트, 스크린샷, 마케팅 리소스는
이 문서에 출처와 사용 권한을 기록한다.

---

## 0. 지금 앱에 든 것 (1.0.0)

| 에셋 | 파일 | 만든 법 | 권리 |
|---|---|---|---|
| 땅, 식물, 동물 모형, 잎과 노이즈 결 | `app/src/main/assets/world/*` | `tools/world/*.py`가 수식(부호 거리 함수)으로 빚고 Blender로 면을 줄여 구움. 사진·스캔·남의 모형 없음 | 직접 제작 |
| 셰이더 | `world/Shaders*.kt` 등 | 직접 씀 | 직접 제작 |
| 동물 초상화, 시설 풍경, 대신 쓰는 그림 | `res/drawable-nodpi/face_*.webp`, `place_*.webp`, `valley_still.webp` | `tools/desk`가 위 에셋을 같은 그리기 코드로 찍음 | 직접 제작 |
| 앱 아이콘, 스토어 그림 | `res/mipmap-*`, `res/drawable-nodpi/ic_launcher_*.webp`, `store-graphics/play-console-current/*`, `docs/assets/*` | 위와 같음 | 직접 제작 |
| 골짜기 소리와 셔터 소리 | `res/raw/wh_{water,day,night,breeze,shutter}.ogg` | `tools/audio/valley_audio.py`로 합성. 녹음 없음 | 직접 제작 |
| 효과음, 음악 | 나머지 `res/raw/wh_*.ogg` | 파이썬으로 합성(2026-12-27) | 직접 제작 |
| 제목 글꼴 | `res/font/title.ttf` | Paperlogy ExtraBold를 KS X 1001 한글로 줄임 | SIL Open Font License 1.1 (이주임·김도균) |
| 본문 글꼴 | `res/font/text.ttf`, `text_bold.ttf` | Pretendard Medium·Bold를 KS X 1001 한글로 줄임 | SIL Open Font License 1.1 (길형진) |

두 글꼴의 이름과 라이선스는 앱의 설정 화면 아래에도 적는다. 1.0.0부터 생성형 AI로 만든 그림은 앱에 들어 있지 않다.
아래 §1~§2는 0.8.0까지의 기록이다. 거기 적힌 `wh_*` 그림은 1.0.0에서 앱에서 뺐다.

---

## 1. 직접 제작 / 일반 라이선스 에셋

| Asset | File | Source | License | Commercial Use | Modified | Notes |
|---|---|---|---|---|---|---|
| App launcher icons | `app/src/main/res/drawable-nodpi/ic_launcher_art.webp`, `app/src/main/res/values/ic_launcher_art.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`, `app/src/main/res/mipmap-*/ic_launcher*.png` | Derived from `art/icon-1024.png` (§2 App icon) | Owned | Yes | Yes | 적응형 아이콘 전경 432×432 WebP와 바탕색 `#2A6738`. 밀도별 PNG도 같은 그림에서 다시 만든 것 |
| App icon web copies | `docs/assets/wild-haven-icon-source.png` (1024×1024), `docs/favicon.png` (1254×1254) | Derived from `art/icon-1024.png` (§2 App icon) | Owned | Yes | Yes | GitHub Pages, README, og:image에 쓰는 같은 그림. 크기만 맞춤 |
| Previous app icon (store listing copies) | `store-graphics/icon-512.png`, `store-graphics/play-console-current/icon-512.png` | Self-generated geometric raster asset with local PIL script. 원본은 git 태그 `v0.6.4`의 `docs/assets/wild-haven-icon-source.png` | Owned | Yes | Yes | v0.6.4까지의 방패 + 큰 잎 심볼. `store-graphics/`의 기능 그래픽에도 들어 있음. Play 등록정보 그래픽을 바꿀 때 함께 교체 |
| Animal silhouettes (not yet met) | (동물 그림에 색을 입혀 그림자로 표시, `renew/Panels.kt`) | Self-coded | Owned | Yes | No | 따로 둔 그림 파일 없음 |
| Font | TBD | TBD | TBD | TBD | TBD | Must verify before release |
| Sound effects and music | `app/src/main/res/raw/wh_*.ogg` (효과음 12개, 배경 음악 1개) | 직접 만든 파이썬 합성 스크립트로 생성(샘플·외부 음원 없음) | Owned | Yes | No | 2026-12-27 추가 |

---

## 2. AI 생성 에셋 (gen_meta 포함)

`ART_DIRECTION.md` §10 절차로 도입된 에셋은 아래 표에 한 줄씩 기록한다.
`gen_meta` 컬럼은 추적성을 위해 *반드시* 모든 슬롯을 채운다.

| Asset | File (in-app) | File (source) | Service | Model/Version | Prompt 요약 또는 SHA-256 prefix | Seed/Reference | Generated At | Modified | License Class |
|---|---|---|---|---|---|---|---|---|---|
| Cottontail rabbit (rabbit_001) card | `app/src/main/res/drawable-nodpi/wh_animal_rabbit_001.png` | `docs/assets/source/wh_animal_rabbit_001.png` (= bakeoff/rabbit_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_animal_rabbit_001.txt` (SHA-256 prefix `1cc39e7fea5a`) | None (DALL·E 3는 시드/Reference 미노출 — 동일 프롬프트로 재현) | 2026-05-14 | 1254×1254 → 512×512 LANCZOS 리사이즈, PIL 256-color quantize (218 KB) | Project-owned (OpenAI gpt-image-1) |
| Red fox (fox_001) card | `app/src/main/res/drawable-nodpi/wh_animal_fox_001.png` | `docs/assets/source/wh_animal_fox_001.png` (= bakeoff/fox_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_animal_fox_001.txt` (SHA-256 prefix `dbb5185aa8e7`) | None (Subject 슬롯만 교체, 나머지 4슬롯은 rabbit_001과 동일) | 2026-05-14 | 1254×1254 → 512×512 LANCZOS 리사이즈, PIL 256-color quantize (211 KB) | Project-owned (OpenAI gpt-image-1) |
| Fawn deer (deer_001) card | `app/src/main/res/drawable-nodpi/wh_animal_deer_001.png` | `docs/assets/source/wh_animal_deer_001.png` (= bakeoff/deer_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_animal_deer_001.txt` (SHA-256 prefix `2e00b6cce744`) | None (Subject 슬롯만 교체) | 2026-05-14 | 1254×1254 → 512×512 LANCZOS 리사이즈, PIL 256-color quantize (212 KB) | Project-owned (OpenAI gpt-image-1) |
| Tawny owl (owl_001) card | `app/src/main/res/drawable-nodpi/wh_animal_owl_001.png` | `docs/assets/source/wh_animal_owl_001.png` (= bakeoff/owl_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_animal_owl_001.txt` (SHA-256 prefix `1f7cfb1108dd`) | None (Subject 슬롯만 교체, 황혼 라벤더 톤 추가) | 2026-05-14 | 1254×1254 → 512×512 LANCZOS 리사이즈, PIL 256-color quantize (191 KB) | Project-owned (OpenAI gpt-image-1) |
| Eurasian lynx (lynx_001) card | `app/src/main/res/drawable-nodpi/wh_animal_lynx_001.png` | `docs/assets/source/wh_animal_lynx_001.png` (= bakeoff/lynx_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_animal_lynx_001.txt` (SHA-256 prefix `4aac16b3ede8`) | None (Subject 슬롯만 교체, 초겨울 침엽수림 톤) | 2026-05-14 | 1254×1254 → 512×512 LANCZOS 리사이즈, PIL 256-color quantize (219 KB) | Project-owned (OpenAI gpt-image-1) |
| Forest sanctuary header (habitat_forest_001) | `app/src/main/res/drawable-nodpi/wh_habitat_forest_001.png` | `docs/assets/source/wh_habitat_forest_001.png` (= bakeoff/habitat_forest_001/dalle3-1.png) | OpenAI ChatGPT Plus | DALL·E 3 / gpt-image-1 (2026-05-14) | `docs/assets/prompts/wh_habitat_forest_001.txt` (SHA-256 prefix `b4ed0cad51ec`) | None (가로 풀폭, 동물·사람·건물 일체 금지, 좌상단 비움/우상단 햇살 제약) | 2026-05-14 | 1672×941 → 960×540 LANCZOS 리사이즈, PIL 256-color quantize (395 KB) | Project-owned (OpenAI gpt-image-1) |
| App icon (red fox asleep on a leaf) | `app/src/main/res/drawable-nodpi/ic_launcher_art.webp` 외 (§1 App launcher icons) | `art/icon-1024.png` (`art/icon-512.png`은 축소본) | OpenAI Codex CLI의 이미지 생성 도구 | `codex exec -m gpt-6.1-sol`로 호출. 이미지 모델 버전은 기록되어 있지 않음 | `docs/assets/prompts/wh_app_icon.txt` (SHA-256 prefix `288163188004`) | None | 2026-12-25 | 원본 1024×1024는 그대로 보관. 런처용 전경은 피사체를 적응형 아이콘 안전 영역에 맞춰 0.80배로 줄이고 둘레를 바탕색으로 채움 | Project-owned (OpenAI Codex image generation) |

### 2.1 라이선스 분류 정의

- **Project-owned (Firefly commercial-safe)** — Adobe Firefly 출력, Adobe 약관에
  따라 상업 사용 안전. 학습 데이터가 라이선스 정리됨.
- **Project-owned (OpenAI gpt-image-1)** — OpenAI 약관에 따라 출력 권리가 사용자
  소유. 상업 사용 가능. (학습 데이터 출처는 OpenAI 비공개 → IP 충돌 위험은 사람
  검수로 1차 차단.)
- **Project-owned (Imagen on Vertex)** — GCP Vertex AI 약관에 따라 상업 사용 가능.
- **Project-owned (OpenAI Codex image generation)** — OpenAI Codex CLI의 이미지 생성 도구 출력.
  OpenAI 서비스 출력이므로 위 OpenAI 항목과 같은 기준으로 다룬다. 앱 아이콘에만 쓰며,
  게임 내 일러스트 시리즈의 서비스 잠금(`ART_DIRECTION.md` §8.1)과는 별도다.

### 2.2 프롬프트 기록 방법

- 짧은 프롬프트는 큰따옴표로 그대로 기록.
- 긴 프롬프트는 `docs/assets/prompts/<asset_name>.txt`로 별도 저장하고, 표에는
  파일의 SHA-256 앞 6자리를 기록 (`a3f8c1…`처럼).
- 프롬프트에는 IP/윤리 정책의 네거티브 슬롯이 포함돼 있어야 한다 (`ART_DIRECTION.md` §8.4).

---

### 2.3 2026-12-27 전면 개편 그림

위 표의 `wh_animal_*_001.png`와 `wh_habitat_forest_001.png`는 이 개편에서 앱에서 뺐다(원본은 `docs/assets/source/`에 남음). 새 그림은 모두 같은 방법으로 만들었다.

| Asset | File (in-app) | Prompt | Service | Generated At | Modified | License Class |
|---|---|---|---|---|---|---|
| 동물 17종과 쉬는 자세 5종 | `drawable-nodpi/wh_animal_*.webp` | `docs/assets/prompts/wh_v2_animals_{a,b,c,d}.txt` | OpenAI Codex CLI 이미지 생성 도구(`gpt-6.1-sol`로 호출, 이미지 모델 버전은 기록되지 않음) | 2026-12-27 | 단색 바탕을 지우고 한 마리씩 잘라 WebP로 저장 | Project-owned (OpenAI Codex image generation) |
| 풍경 7장 | `drawable-nodpi/wh_{forest,wetland,mountain}_*.webp` | `wh_v2_scene_*.txt`, `wh_v2_wetland_*.txt`, `wh_v2_mountain_*.txt` | 위와 같음 | 2026-12-27 | 크기 조정, WebP 저장 | 위와 같음 |
| 아이콘 16종 | `drawable-nodpi/wh_icon_*.webp` | `wh_v2_icons.txt` | 위와 같음 | 2026-12-27 | 단색 바탕을 지우고 잘라 WebP로 저장 | 위와 같음 |

---

## 3. 원칙

- 출처가 불명확한 에셋은 사용하지 않는다.
- 검색 이미지, 타 게임 스크린샷, 타사 캐릭터 이미지는 사용하지 않는다.
- 상업적 사용 가능 여부가 명확하지 않으면 사용하지 않는다.
- 유료 에셋은 구매 영수증 또는 라이선스 문구를 별도 보관한다.
- AI 생성 에셋은 §2의 모든 메타데이터 슬롯을 채워야 게임 번들에 포함될 수 있다.
- 한 번에 *하나의 AI 서비스*만 사용한다 (혼용 금지 — `ART_DIRECTION.md` §8.1 참조).
