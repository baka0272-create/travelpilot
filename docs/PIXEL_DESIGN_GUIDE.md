# TravelPilot 6-Bit / Stardew Retro Pixel Component Design Guide

트래블파일럿(TravelPilot) UI는 **모던 여행 앱의 높은 가독성과 여백(깔끔한 컨셉)**을 유지하면서, **스타듀 밸리(Stardew Valley) 감성의 6비트/16비트 레트로 픽셀 아트** 질감을 버튼과 카드 컴포넌트에 녹여낸 하이브리드 디자인 시스템을 따릅니다.

---

## 1. 핵심 디자인 원칙 (Design Principles)

1. **Crisp Quantized Geometry (선명한 도트 격자 & 계단형 모서리)**
   - 흐릿한(blurry) 드롭 섀도우 대신, `2.dp`~`3.dp` 단위로 끊어지는 **하드 픽셀 섀도우(Hard Stepped Shadow)**와 **2톤 픽셀 베벨 테두리**를 사용합니다.
   - 모서리는 완전한 원형보다 픽셀 노치(Notched Corner) 혹은 절제된 `10.dp ~ 14.dp` 반경에 2px 단위 픽셀 코너 포인트를 결합해 레트로 감성을 전달합니다.

2. **Subtle Dot-Matrix & Dither Texture (절제된 도트 텍스처)**
   - 카드 배경과 버튼 표면에는 **베이어(Bayer) 4×4 디더링 / 도트 매트릭스 패턴**을 저채도·저투명도(`4% ~ 12%`)로 배치합니다.
   - 텍스트 가독성을 해치지 않도록 본문 영역의 도트 대비는 낮추고(`4~6%`), 상·하단 테두리 및 버튼 하이라이트 엣지에 도트 포인트를 집중합니다.

3. **Tactile RPG Press Physics (물리적 클릭감)**
   - 주요 버튼(`RetroPixelButton`)은 누름(`isPressed`) 상태에서 그림자 오프셋만큼 아래로 `2.dp` 물리적으로 눌리는 스텝 애니메이션을 적용합니다.

4. **Discrete Stepped Motion (스텝 프레임 애니메이션)**
   - 픽셀 스프라이트와 아이콘은 부드러운 보간 대신 `rememberPixelFrame()`을 사용해 4~8프레임 단위로 톡톡 튀듯 움직입니다.

---

## 2. 컬러 팔레트 & 6비트 톤 시스템 (Color Tokens)

| 토큰명 | Hex | 용도 |
|---|---|---|
| `PixelParchment` | `#FFF7E6` | 스타듀 밸리 양피지 느낌의 강조 카드 배경 |
| `PixelParchmentClean` | `#FFFDF7` | 타임라인·리스트 등 가독성 중심 카드 배경 |
| `PixelWoodWarm` | `#A86B3E` | 카드·초상화·배지의 따뜻한 원목 테두리 |
| `PixelWoodDark` | `#6B3E26` | 원목 프레임 외곽선 및 하드 픽셀 그림자 |
| `PixelWoodHighlight` | `#D49A6A` | 상단·좌측 1px 베벨 하이라이트 |
| `PixelGold` | `#FFC93C` | 코인·성취·별빛 스파클 및 강조 버튼 포인트 |
| `PixelGoldShadow` | `#E09F1F` | 골드 톤 그림자 및 입체 음영 |
| `PixelLeafGreen` | `#4CAF50` | 완료 체크, 일정 추가/가져오기 성공 상태 |
| `PixelCobalt` | `#0A84FF` | 주요 CTA 버튼 메인 컬러 (기존 IosBlue 계승) |
| `PixelCobaltDark` | `#0055B3` | 주요 CTA 버튼 픽셀 테두리 및 하단 음영 |

---

## 3. 도트 텍스처 스펙 (Dot Texture Specification)

- **기본 도트 크기(`dotSize`)**: `2.dp` 정사각형 픽셀 단위
- **도트 간격(`step`)**: `6.dp` 또는 `8.dp` 체커보드 교차(Staggered Bayer Grid)
- **카드 표면 텍스처(`RetroDotCard`)**:
  - 상단 `10.dp` 및 하단 `10.dp` 엣지 디더링 존 + 중앙 미세 도트(`alpha = 0.035f ~ 0.05f`)
  - 좌상단 `1.5.dp` 밝은 픽셀 하이라이트 + 우하단 어두운 픽셀 음영 + `3.dp` 하드 오프셋 그림자
- **버튼 표면 텍스처(`RetroPixelButton`)**:
  - 상단 2줄 픽셀 디더 하이라이트(체커보드 도트 하이라이트)
  - 하단 2줄 어두운 엣지 셰이딩
  - 모서리 4곳 안쪽 1픽셀 코너 브래킷 도트
  - 기본 오프셋 그림자 `3.dp` → 눌림 시 `offset(y = 2.dp)` 및 그림자 `1.dp` 축소

---

## 4. 컴포넌트별 적용 가이드

### A. `RetroPixelCard` (주요 카드 UI)
- **용도**: 홈 1-Tap 여행 생성 카드, 테마 대표 카드/코스 카드, 일정 일차별 타임라인 카드, 예산 요약 카드, 커뮤니티 게시글 카드
- **톤 변형(`RetroCardTone`)**:
  - `Parchment`: 따뜻한 양피지 + 원목 베벨 (`PixelWoodWarm` / `PixelWoodDark`) — 홈 생성기, 테마 하이라이트 카드
  - `IvoryClean`: 밝은 아이보리 + 정갈한 픽셀 베벨 (`PixelSlateBorder`) — 일정 타임라인, 지출 리스트, 커뮤니티 피드 (정보 밀도가 높은 영역에서 깔끔함 유지)
  - `SkyHighlight`: 하늘색 그라데이션 + 구름 픽셀 디더링 — 홈 날씨 카드

### B. `RetroPixelButton` (주요 액션 버튼)
- **용도**: `딸깍! 맞춤 여행 생성`, `베스트 일정 바로 짜기`, `내 일정 공유` 등 핵심 CTA
- **접근성**: 최소 높이 `48.dp` 보장, 명확한 레이블·아이콘 대비(`White on PixelCobalt` 또는 `InkSlate on PixelGold`)
- **상태**:
  - `enabled = true`: 도트 하이라이트 + 하드 그림자 + 눌림 애니메이션
  - `enabled = false` / `Loading`: 채도 감소 + `PixelPlaneLoadingRow` 표시

### C. `RetroPixelDottedDivider`
- 일반 실선 대신 `2.dp` 간격의 픽셀 도트 점선으로 섹션 간 리듬감을 부여합니다(리스트 내 세부 구분선은 기존 0.5dp 헤어라인 유지).

---

## 5. 레이아웃 & 접근성 체크리스트

- 모든 클릭 가능 버튼과 칩은 최소 터치 영역 `48.dp` 기준을 준수합니다.
- 모든 `Image` / `Icon` / 커스텀 `Canvas` 요소에 의미 있는 `contentDescription` 또는 상위 버튼 라벨을 제공합니다.
- 주요 인터랙티브 요소에는 자동화 테스트용 `Modifier.testTag(...)`를 유지합니다.
