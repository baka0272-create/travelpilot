# 트래블파일럿 (TravelPilot)

<p align="center"><img src="docs/screenshot-home.jpg" width="320" alt="TravelPilot home screen"></p>


한 줄로 여행 요청을 적으면 일정을 만들고, 날씨·환율·교통·예산·지도를 한 화면에서 보는 일본/여행 플래너 안드로이드 앱입니다. 료칸·온천·이자카야·공항·호텔·식당을 거니는 6비트 3D 디오라마(가상 일본 산책), 스탬프, 문화 예절 퀴즈 18개, 뱃지 6개도 포함합니다.

Google AI Studio에서 Gemini로 프로토타입을 만들었습니다.

## 주요 기능

- 한 줄 요청으로 AI 여행 일정 생성
- 실시간 대시보드: 목적지 날씨, 악천후 알림, 환율, 주변 대중교통
- 관심 항공편 레이더(기본 예시: KAL703)
- 일정·예산·지도·모임 탭
- 가상 일본 산책: 렌더 모드 3종(6비트 3D, HD-2D 3D, 2D 클래식)

## 실제 데이터와 예시 데이터

**실제 공개 API (키 없이 동작)**

- 날씨: [Open-Meteo](https://open-meteo.com/)
- 환율: [open.er-api.com](https://open.er-api.com/), 예비로 [Frankfurter](https://www.frankfurter.dev/) (ECB)
- 장소·교통: Wikipedia, OpenStreetMap (Overpass, Nominatim)

**예시이거나 AI가 추정하는 정보**

- 첫 실행 때 생기는 「도쿄 미식 & 아트 3박 4일」 일정과 관심 항공편 **KAL703**은 샘플입니다.
- 항공편 **위치**는 OpenSky에서 잡을 수 있지만, **지연·결항은 항공사 공식 데이터가 아니라 AI 추정**이거나 앱 안 시뮬레이션입니다.
- Firebase와 Gemini를 연결하지 않으면 일정 생성은 샘플(플레이스홀더) 응답으로 대체됩니다.
- Google Maps는 로컬에 Maps API 키를 넣었을 때만 켜지고, 없으면 픽셀 동선 미리보기를 보여 줍니다.

## 기술 스택

Kotlin, Jetpack Compose, Room, Retrofit/OkHttp, Firebase (AI Logic / Auth / Firestore / App Check), Google Maps, Gradle 9.3.1, AGP 9.1.1.

## 로컬에서 실행하기

1. Android Studio(최근 버전)로 이 저장소를 엽니다. Gradle Wrapper(`./gradlew`)가 포함되어 있습니다.
2. **키와 설정 파일은 로컬에만 두고, 절대 커밋하지 마세요.**
   - Firebase/Google 로그인을 쓰려면 `google-services.json`을 앱 모듈(`app/`)에 둡니다.
   - Google Maps를 쓰려면 프로젝트 루트의 `.env`에 `MAPS_API_KEY=...`를 넣습니다. 형식은 `.env.example`을 참고하세요.
3. 위 파일이 없어도 앱은 열립니다. AI는 샘플 모드, 지도는 미리보기 보드로 동작합니다.
4. `google-services.json`, `.env`, `local.properties`, 키스토어(`*.jks`, `*.keystore`)는 `.gitignore`에 들어 있습니다.

---

# TravelPilot

An Android travel planner: type a one-line request and get an itinerary, plus weather, FX, transit, budget, and maps. It also includes a 6-bit 3D diorama “virtual Japan walk” (ryokan, onsen, izakaya, airport, hotel, restaurant), stamps, 18 culture quizzes, and 6 badges.

The prototype was built with Gemini in Google AI Studio.

## Features

- One-line prompt → AI itinerary
- Live dashboard: destination weather, bad-weather alerts, exchange rates, nearby transit
- Watched-flight radar (sample default: KAL703)
- Itinerary, budget, map, and meetup tabs
- Virtual Japan walk with three render modes (6-bit 3D, HD-2D 3D, 2D classic)

## Real data vs sample / estimated data

**Live public APIs (no key required)**

- Weather: [Open-Meteo](https://open-meteo.com/)
- FX: [open.er-api.com](https://open.er-api.com/), fallback [Frankfurter](https://www.frankfurter.dev/) (ECB)
- Places and transit: Wikipedia, OpenStreetMap (Overpass, Nominatim)

**Sample or AI-estimated**

- The first-run Tokyo starter trip and watched flight **KAL703** are sample data.
- Flight **positions** may come from OpenSky, but **delays/cancellations are not official airline data**—they are AI estimates or in-app simulations.
- Without Firebase/Gemini, itinerary generation uses the built-in placeholder (sample) responses.
- Google Maps appears only when a Maps API key is set locally; otherwise a pixel route preview is shown.

## Tech stack

Kotlin, Jetpack Compose, Room, Retrofit/OkHttp, Firebase (AI Logic / Auth / Firestore / App Check), Google Maps, Gradle 9.3.1, AGP 9.1.1.

## Local setup

1. Open this repository in a recent Android Studio. The Gradle Wrapper (`./gradlew`) is included.
2. **Keep secrets on your machine. Never commit them.**
   - For Firebase / Google Sign-In, place `google-services.json` in the `app/` module.
   - For Google Maps, add `MAPS_API_KEY=...` to a root `.env` file (see `.env.example`).
3. The app still launches without those files: AI runs in sample mode, and the map uses the preview board.
4. `google-services.json`, `.env`, `local.properties`, and keystores (`*.jks`, `*.keystore`) are gitignored.

## License

MIT License. See [LICENSE](LICENSE).
