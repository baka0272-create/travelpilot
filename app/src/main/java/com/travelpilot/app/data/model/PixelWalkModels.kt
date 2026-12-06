package com.travelpilot.app.data.model

enum class PixelWalkRoom(
    val id: String,
    val emoji: String,
    val tabLabel: String,
    val fullTitle: String,
    val defaultSpeaker: String,
    val subtitle: String,
    val defaultPlaceName: String,
    val defaultCategory: String,
    val defaultLat: Double,
    val defaultLon: Double,
    val defaultCostKrw: Long
) {
    RYOKAN(
        id = "ryokan",
        emoji = "🏯",
        tabLabel = "료칸",
        fullTitle = "전통 다다미 료칸",
        defaultSpeaker = "오카미 하루카",
        subtitle = "은은한 이구사 다다미 향과 유카타·가이세키 예절이 살아 숨 쉬는 료칸",
        defaultPlaceName = "아사쿠사 전통 료칸 거리",
        defaultCategory = "숙소",
        defaultLat = 35.7135,
        defaultLon = 139.7942,
        defaultCostKrw = 180_000L
    ),
    ONSEN(
        id = "onsen",
        emoji = "♨",
        tabLabel = "온천",
        fullTitle = "노천 히노끼 온천",
        defaultSpeaker = "온천 관리인 겐",
        subtitle = "모락모락 피어오르는 온천 수증기와 대나무 정원 입욕 에티켓",
        defaultPlaceName = "하코네 유모토 온천 거리",
        defaultCategory = "액티비티",
        defaultLat = 35.2323,
        defaultLon = 139.1069,
        defaultCostKrw = 35_000L
    ),
    NIGHT_IZAKAYA(
        id = "izakaya",
        emoji = "🏮",
        tabLabel = "이자카야",
        fullTitle = "밤의 이자카야 거리",
        defaultSpeaker = "마스터 켄지",
        subtitle = "노렌이 흔들리는 골목과 붉은 아카초친 불빛 속 로컬 선술집 매너",
        defaultPlaceName = "신주쿠 오모이데 요코초",
        defaultCategory = "식당",
        defaultLat = 35.6930,
        defaultLon = 139.6995,
        defaultCostKrw = 42_000L
    ),
    AIRPORT(
        id = "airport",
        emoji = "✈️",
        tabLabel = "공항",
        fullTitle = "일본 국제공항 터미널",
        defaultSpeaker = "공항 직원 사쿠라",
        subtitle = "입국 심사대와 스카이라이너·에스컬레이터 줄 서기 실전 예절",
        defaultPlaceName = "나리타 국제공항 터미널",
        defaultCategory = "교통",
        defaultLat = 35.7720,
        defaultLon = 140.3929,
        defaultCostKrw = 28_000L
    ),
    HOTEL(
        id = "hotel",
        emoji = "🛎️",
        tabLabel = "호텔",
        fullTitle = "도심 시티 호텔 로비",
        defaultSpeaker = "지배인 타쿠미",
        subtitle = "체크인 데스크와 실내 슬리퍼·조식 라운지 일본 호텔 매너",
        defaultPlaceName = "긴자 미쓰이 가든 호텔",
        defaultCategory = "숙소",
        defaultLat = 35.6681,
        defaultLon = 139.7646,
        defaultCostKrw = 165_000L
    ),
    RESTAURANT(
        id = "restaurant",
        emoji = "🍜",
        tabLabel = "식당",
        fullTitle = "로컬 라멘·스시 식당",
        defaultSpeaker = "셰프 하야토",
        subtitle = "식권 자판기·오시보리 물수건·계산 트레이 일본 식당 에티켓",
        defaultPlaceName = "츠키지 장외시장 스시 거리",
        defaultCategory = "식당",
        defaultLat = 35.6655,
        defaultLon = 139.7707,
        defaultCostKrw = 32_000L
    )
}

data class PixelInteractiveObject(
    val id: String,
    val room: PixelWalkRoom,
    val emoji: String,
    val shortLabel: String,
    val title: String,
    val actionSfx: String,
    val openingLine: String,
    val fallbackTip: String,
    val xFraction: Float,
    val yFraction: Float,
    val spotNameHint: String,
    val categoryHint: String,
    val estimatedCostKrw: Long
)

data class PixelWalkGuideReply(
    val speakerName: String,
    val message: String,
    val spotTitle: String,
    val placeName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long,
    val notes: String,
    val isSampleMode: Boolean = false,
    val isLocalGuide: Boolean = false
)

enum class NpcVisualStyle {
    HARUKA,
    GEN,
    KENJI,
    SAKURA,
    TAKUMI,
    HAYATO
}

data class PixelTownNpc(
    val id: String,
    val room: PixelWalkRoom,
    val name: String,
    val roleLabel: String,
    val emoji: String,
    val style: NpcVisualStyle,
    val baseXFraction: Float,
    val baseYFraction: Float,
    val patrolRadiusX: Float,
    val speechPuffs: List<String>,
    val greetingLines: List<String>,
    val secretLoreLine: String,
    val spotTitle: String,
    val spotPlaceName: String,
    val spotCategory: String,
    val estimatedCostKrw: Long
)

data class PixelRoomSecretSpot(
    val room: PixelWalkRoom,
    val stampTitle: String,
    val rewardTitle: String,
    val rewardDescription: String,
    val spotPlaceName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long
)

data class ResolvedWalkSpot(
    val title: String,
    val placeName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long
)

object PixelWalkCatalog {

    const val TOTAL_STAMP_COUNT = 24
    const val TOTAL_SCENARIO_COUNT = 18
    const val MASTER_EXPLORER_TITLE = "일본 문화·예절 그랜드 마스터"

    val objectsByRoom: Map<PixelWalkRoom, List<PixelInteractiveObject>> = mapOf(
        PixelWalkRoom.RYOKAN to listOf(
            PixelInteractiveObject(
                id = "ryokan_tatami",
                room = PixelWalkRoom.RYOKAN,
                emoji = "🟩",
                shortLabel = "다다미",
                title = "전통 다다미 객실",
                actionSfx = "* 사각사각~ 상쾌한 이구사(왕골) 다다미 향이 객실에 퍼졌다!",
                openingLine = "다다미방에서는 실내 슬리퍼까지 벗고 양말이나 맨발로 오르며, 검은 천 테두리(헤리)는 밟지 않는 것이 전통 예절이에요.",
                fallbackTip = "전통 료칸을 예약할 땐 다다미 위에 무거운 캐리어를 끌지 말고 현관(겐칸)이나 마루 공간에 세워두세요.",
                xFraction = 0.25f,
                yFraction = 0.56f,
                spotNameHint = "아사쿠사 프로스타일 료칸 산책",
                categoryHint = "숙소",
                estimatedCostKrw = 185_000L
            ),
            PixelInteractiveObject(
                id = "ryokan_yukata",
                room = PixelWalkRoom.RYOKAN,
                emoji = "👘",
                shortLabel = "유카타",
                title = "단정한 유카타 옷깃",
                actionSfx = "* 팔락! 짙은 쪽빛 유카타와 허리띠 오비가 깔끔하게 펼쳐졌다!",
                openingLine = "유카타는 반드시 왼쪽 옷깃이 바깥(위)으로 오도록 여며야 해요. 반대로 여미면 장례식 복장(우마에)이 된답니다.",
                fallbackTip = "료칸 안에서는 유카타 차림으로 식사하거나 산책할 수 있어 가볍고 편안한 저녁 시간을 보낼 수 있어요.",
                xFraction = 0.54f,
                yFraction = 0.44f,
                spotNameHint = "아사쿠사 기모노 & 유카타 체험",
                categoryHint = "액티비티",
                estimatedCostKrw = 42_000L
            ),
            PixelInteractiveObject(
                id = "ryokan_kaiseki",
                room = PixelWalkRoom.RYOKAN,
                emoji = "🍱",
                shortLabel = "가이세키",
                title = "제철 가이세키 소반",
                actionSfx = "* 따끈따끈~ 정갈한 칠기 그릇에서 제철 생선과 미소국 김이 올랐다!",
                openingLine = "가이세키 식사는 한 상이 아니라 코스로 천천히 나오며, 젓가락끼리 음식을 건네받는 행동(하시와타시)은 금기예요.",
                fallbackTip = "저녁 가이세키 시간이 정해져 있는 료칸은 체크인 17시 이전 도착이 기본 에티켓이니 교통 일정을 넉넉히 잡으세요.",
                xFraction = 0.78f,
                yFraction = 0.62f,
                spotNameHint = "우에노 전통 일식 가이세키",
                categoryHint = "식당",
                estimatedCostKrw = 95_000L
            ),
            PixelInteractiveObject(
                id = "ryokan_geta",
                room = PixelWalkRoom.RYOKAN,
                emoji = "🩴",
                shortLabel = "현관신발",
                title = "현관(겐칸) 신발장 & 게타",
                actionSfx = "* 딸깍! 나무 게타 나막신이 바깥을 향해 가지런히 놓였다!",
                openingLine = "현관 턱에서 신발을 벗을 땐 신발 코가 문 바깥쪽을 향하도록 돌려놓으면 다음 외출 때 신고 나가기 편해요.",
                fallbackTip = "비가 오는 날엔 료칸 입구에 비닐 커버와 대나무 우산꽂이가 준비되니 젖은 우산은 밖에 세워두세요.",
                xFraction = 0.24f,
                yFraction = 0.79f,
                spotNameHint = "야나카 긴자 전통 찻집 거리",
                categoryHint = "관광지",
                estimatedCostKrw = 16_000L
            )
        ),
        PixelWalkRoom.ONSEN to listOf(
            PixelInteractiveObject(
                id = "onsen_lantern",
                room = PixelWalkRoom.ONSEN,
                emoji = "🏮",
                shortLabel = "등불",
                title = "노천탕 처마 등불",
                actionSfx = "* 포근한 등불이 산들바람에 일렁이며 히노끼 탕 입구를 비췄다!",
                openingLine = "유카타 차림으로 마주하는 저녁 온천의 등불! 입욕 전에는 탈의실 규정을 먼저 확인하는 게 좋아요.",
                fallbackTip = "온천탕 내부와 탈의실은 스마트폰 촬영이 엄격히 금지되어 있으니 로커에 휴대폰을 꼭 보관하세요.",
                xFraction = 0.25f,
                yFraction = 0.42f,
                spotNameHint = "아사쿠사 & 스미다 온천 산책",
                categoryHint = "관광지",
                estimatedCostKrw = 15_000L
            ),
            PixelInteractiveObject(
                id = "onsen_steam",
                room = PixelWalkRoom.ONSEN,
                emoji = "♨",
                shortLabel = "수증기",
                title = "노천 온천탕 (가케유)",
                actionSfx = "* 푸슈우—! 뜨끈한 유황 수증기가 밤공기 속으로 모락모락 피어올랐다!",
                openingLine = "탕에 들어가기 전 반드시 샤워와 가케유(발끝부터 심장 먼 쪽으로 따뜻한 물 끼얹기)를 하고, 작은 수건은 탕에 넣지 마세요.",
                fallbackTip = "작은 타투가 있다면 사전에 문신 허용 여부나 커버 스티커·프라이빗 전세탕(카시키리부로) 예약이 가능한지 확인하세요.",
                xFraction = 0.56f,
                yFraction = 0.67f,
                spotNameHint = "도요스 센캬쿠반라이 온천",
                categoryHint = "액티비티",
                estimatedCostKrw = 42_000L
            ),
            PixelInteractiveObject(
                id = "onsen_shishiodoshi",
                room = PixelWalkRoom.ONSEN,
                emoji = "🎋",
                shortLabel = "물통",
                title = "대나무 물통 (시시오도시)",
                actionSfx = "* 똑... 카콘! 대나무통이 기울며 청아한 물소리가 정원에 울려 퍼졌다!",
                openingLine = "노천탕 옆 정원에서 들리는 '카콘' 소리는 마음을 비우는 일본 온천 명상의 쉼표랍니다.",
                fallbackTip = "온천욕 중간에 어지럽지 않도록 탈의실 냉수기나 자판기에서 수분을 자주 보충하는 것이 건강 팁이에요.",
                xFraction = 0.80f,
                yFraction = 0.72f,
                spotNameHint = "메이지 신궁 & 기요스미 정원",
                categoryHint = "관광지",
                estimatedCostKrw = 12_000L
            ),
            PixelInteractiveObject(
                id = "onsen_cat",
                room = PixelWalkRoom.ONSEN,
                emoji = "🐱",
                shortLabel = "고양이",
                title = "온천 마당 고양이 타마",
                actionSfx = "* 냐옹~ ♥ 온돌 바닥이 따뜻한 듯 고양이 타마가 꼬리를 살랑거렸다!",
                openingLine = "탈의실로 돌아갈 때는 욕장 출구에서 수건으로 물기를 꼭 닦고 나가야 탈의실 바닥이 젖지 않는답니다.",
                fallbackTip = "온천 후 마시는 병 우유(특히 커피 우유) 한 모금은 일본 목욕 문화의 소소한 전통 즐거움이에요.",
                xFraction = 0.24f,
                yFraction = 0.77f,
                spotNameHint = "야나카 긴자 & 고양이 거리",
                categoryHint = "카페·바",
                estimatedCostKrw = 18_000L
            )
        ),
        PixelWalkRoom.NIGHT_IZAKAYA to listOf(
            PixelInteractiveObject(
                id = "izakaya_lantern",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                emoji = "🏮",
                shortLabel = "제등",
                title = "붉은 아카초친",
                actionSfx = "* 살랑— 붉은 아카초친 제등이 은은한 붉은빛을 골목길에 뿌렸다!",
                openingLine = "퇴근길 직장인과 여행자가 어깨를 나란히 하는 이자카야에서는 모두가 음료가 나온 뒤 '칸파이!(건배)'를 함께 외쳐요.",
                fallbackTip = "붉은 제등이 걸린 야키토리 골목에서는 소금구이(시오) 3종과 레몬 사와 첫 잔 조합이 실패 없는 공식이에요.",
                xFraction = 0.20f,
                yFraction = 0.43f,
                spotNameHint = "신주쿠 오모이데 요코초",
                categoryHint = "식당",
                estimatedCostKrw = 38_000L
            ),
            PixelInteractiveObject(
                id = "izakaya_noren",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                emoji = "🎐",
                shortLabel = "노렌",
                title = "선술집 노렌 & 오토시",
                actionSfx = "* 팔랑! 노렌 너머로 숯불 꼬치 향기와 활기찬 '이랏샤이마세!' 소리가 들렸다!",
                openingLine = "자리에 앉으면 주문하지 않은 작은 기본 안주(오토시)가 나오는데, 이는 300~500엔 정도의 정식 자릿세 문화랍니다.",
                fallbackTip = "골든가이 같은 소규모 바는 자릿세(차지)와 음료 1잔 주문이 기본이니 입장 전 인원수를 손가락으로 먼저 알려주세요.",
                xFraction = 0.44f,
                yFraction = 0.56f,
                spotNameHint = "신주쿠 골든가이 선술집 골목",
                categoryHint = "카페·바",
                estimatedCostKrw = 35_000L
            ),
            PixelInteractiveObject(
                id = "izakaya_vending",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                emoji = "🥤",
                shortLabel = "자판기",
                title = "레트로 음료 자판기",
                actionSfx = "* 삐빅— 철컹! 푸른 자판기 불빛이 반짝이며 시원한 우롱차가 굴러떨어졌다!",
                openingLine = "걸으면서 음식을 먹거나 음료를 마시는 '타베아루키'는 번잡한 골목에서 옷을 더럽힐 수 있어 자제하는 편이에요.",
                fallbackTip = "자판기나 편의점 음료를 마신 뒤에는 자판기 옆 전용 재활용 통(빈 캔/페트병)에 분리 배출해 주세요.",
                xFraction = 0.78f,
                yFraction = 0.62f,
                spotNameHint = "아키하바라 야간 골목 산책",
                categoryHint = "쇼핑",
                estimatedCostKrw = 8_000L
            ),
            PixelInteractiveObject(
                id = "izakaya_cat",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                emoji = "🐈",
                shortLabel = "고양이",
                title = "골목 대장 삼색냥이",
                actionSfx = "* 야옹♪ 삼색냥이가 생맥주 박스 위에서 계산하는 손님을 지켜보았다!",
                openingLine = "식사 후 계산할 때는 손을 둥글게 말아 X자를 그리기보다 '오카이케이 오네가이시마스'라고 정중히 말씀해 보세요.",
                fallbackTip = "현금만 받는 오래된 이자카야가 여전히 많으므로 천 엔 지폐와 동전을 미리 여유 있게 준비하면 좋아요.",
                xFraction = 0.62f,
                yFraction = 0.80f,
                spotNameHint = "에비스 요코초 심야 먹거리 골목",
                categoryHint = "식당",
                estimatedCostKrw = 32_000L
            )
        ),
        PixelWalkRoom.AIRPORT to listOf(
            PixelInteractiveObject(
                id = "airport_counter",
                room = PixelWalkRoom.AIRPORT,
                emoji = "🛂",
                shortLabel = "입국심사",
                title = "입국 심사 & Visit Japan QR",
                actionSfx = "* 삐빅! QR 코드가 스캔되며 빠르고 매끄럽게 입국 게이트가 열렸다!",
                openingLine = "일본 공항 입국 심사장과 세관 검사 구역은 보안 구역이므로 스마트폰 사진 촬영과 영상 통화가 엄격히 금지돼요.",
                fallbackTip = "비행기 착륙 전 Visit Japan Web 세관·입국 QR 화면을 스크린샷으로 저장해 두면 와이파이가 느려도 바로 통과할 수 있어요.",
                xFraction = 0.24f,
                yFraction = 0.45f,
                spotNameHint = "나리타 제1터미널 전망 데크",
                categoryHint = "교통",
                estimatedCostKrw = 15_000L
            ),
            PixelInteractiveObject(
                id = "airport_security",
                room = PixelWalkRoom.AIRPORT,
                emoji = "🧳",
                shortLabel = "수하물",
                title = "수하물 카트 & 리튬배터리",
                actionSfx = "* 드르륵~ 수하물 카트 위 짐이 깔끔하게 정리되어 통로가 넓어졌다!",
                openingLine = "보조배터리와 전자담배는 반드시 기내 반입(위탁 수하물 금지)해야 하며, 100ml 초과 액체류는 미리 부쳐야 합니다.",
                fallbackTip = "공항 로비에서 카트를 사용할 때는 출구 앞 지정 구역까지만 이동하고 점자 보도블록을 막지 않도록 세워두세요.",
                xFraction = 0.54f,
                yFraction = 0.56f,
                spotNameHint = "도쿄역 마루노우치 코인라커 허브",
                categoryHint = "교통",
                estimatedCostKrw = 12_000L
            ),
            PixelInteractiveObject(
                id = "airport_escalator",
                room = PixelWalkRoom.AIRPORT,
                emoji = "🪜",
                shortLabel = "에스컬레이터",
                title = "에스컬레이터 좌·우 규칙",
                actionSfx = "* 스르륵~ 탑승객들이 도쿄 기준 왼쪽 줄에 나란히 정돈되었다!",
                openingLine = "도쿄(간토)는 왼쪽에 서고 오른쪽을 비우며, 오사카(간사이)는 반대로 오른쪽에 섭니다. 단, 큰 캐리어가 있을 땐 안전을 위해 걷지 않고 엘리베이터를 이용해요!",
                fallbackTip = "요즘 일본 공항과 주요 역은 안전사고 예방을 위해 '에스컬레이터 걷지 않기(두 줄 서기)' 캠페인도 병행 중이니 안내판을 살피세요.",
                xFraction = 0.80f,
                yFraction = 0.52f,
                spotNameHint = "하네다 공항 모노레일 전망 구간",
                categoryHint = "교통",
                estimatedCostKrw = 10_000L
            ),
            PixelInteractiveObject(
                id = "airport_iccard",
                room = PixelWalkRoom.AIRPORT,
                emoji = "💳",
                shortLabel = "교통카드",
                title = "스이카·파스모 교통카드",
                actionSfx = "* 삑♪ 교통카드 잔액이 충전되며 스카이라이너 개찰구가 반짝였다!",
                openingLine = "공항 리무진과 전철 안에서는 스마트폰을 매너모드(진동·무음)로 설정하고 통화는 하차 후 승강장 끝에서 하는 것이 기본이에요.",
                fallbackTip = "모바일 스이카나 파스모를 미리 애플페이/월렛에 추가하면 공항 티켓 매표소 줄을 서지 않고 바로 개찰구를 통과해요.",
                xFraction = 0.25f,
                yFraction = 0.78f,
                spotNameHint = "우에노 게이세이 스카이라이너 역",
                categoryHint = "교통",
                estimatedCostKrw = 28_000L
            )
        ),
        PixelWalkRoom.HOTEL to listOf(
            PixelInteractiveObject(
                id = "hotel_desk",
                room = PixelWalkRoom.HOTEL,
                emoji = "🛎️",
                shortLabel = "프론트",
                title = "프론트 데스크 & 짐 보관",
                actionSfx = "* 띵—! 은빛 호출 벨 소리와 함께 친절한 지배인이 미소로 인사했다!",
                openingLine = "일본 호텔은 체크인 시간(보통 15:00)을 철저히 지키며, 일찍 도착했을 땐 프론트에 짐 보관(아즈케루)을 무료로 맡길 수 있어요.",
                fallbackTip = "일본 숙소는 별도 팁(봉사료) 문화가 전혀 없으므로 현금을 건네기보다 '아리가토 고자이마스' 인사가 가장 좋은 매너예요.",
                xFraction = 0.28f,
                yFraction = 0.48f,
                spotNameHint = "긴자 미쓰이 가든 호텔 라운지",
                categoryHint = "숙소",
                estimatedCostKrw = 165_000L
            ),
            PixelInteractiveObject(
                id = "hotel_key",
                room = PixelWalkRoom.HOTEL,
                emoji = "🪪",
                shortLabel = "카드키",
                title = "객실 카드키 & 슬리퍼",
                actionSfx = "* 철컥! 카드키 홀더와 함께 1회용 객실 슬리퍼 안내 카드가 보였다!",
                openingLine = "료칸과 달리 일반 시티·비즈니스 호텔에서는 객실용 흰색 슬리퍼나 잠옷(가운)을 입고 로비나 조식당으로 내려가면 안 돼요.",
                fallbackTip = "밤늦은 시간 체크인 시(22시 이후)에는 보안상 로비 문이 잠겨 카드키 태그나 인터폰 호출이 필요한 경우가 많으니 참고하세요.",
                xFraction = 0.56f,
                yFraction = 0.56f,
                spotNameHint = "시부야 스트림 엑셀 호텔 도큐",
                categoryHint = "숙소",
                estimatedCostKrw = 175_000L
            ),
            PixelInteractiveObject(
                id = "hotel_bath",
                room = PixelWalkRoom.HOTEL,
                emoji = "🛁",
                shortLabel = "유니트배스",
                title = "유니트 배스 샤워커튼",
                actionSfx = "* 샤아아~ 방수 커튼이 욕조 안쪽으로 쏙 들어가 물이 밖으로 튀지 않았다!",
                openingLine = "일본 호텔의 일체형 욕실(유니트 배스)에서는 반드시 샤워커튼을 욕조 안쪽에 넣고 씻어야 바닥 누수 배상 사고를 막을 수 있어요.",
                fallbackTip = "어메니티(칫솔·면도기·차 티백)를 로비 어메니티 바에서 필요한 만큼만 직접 가져가는 친환경 호텔이 늘어나고 있어요.",
                xFraction = 0.79f,
                yFraction = 0.62f,
                spotNameHint = "신주쿠 프린스 호텔 & 가부키초",
                categoryHint = "숙소",
                estimatedCostKrw = 155_000L
            ),
            PixelInteractiveObject(
                id = "hotel_breakfast",
                room = PixelWalkRoom.HOTEL,
                emoji = "🥐",
                shortLabel = "조식",
                title = "조식 라운지 & 쟁반 반납",
                actionSfx = "* 따끈한 크루아상과 드립 커피 향이 로비 라운지에 은은하게 퍼졌다!",
                openingLine = "조식 뷔페에서는 음식 식권/룸넘버를 먼저 확인하고, 먹을 만큼만 조금씩 담으며 외부로 음식을 싸 가는 것은 금지되어 있어요.",
                fallbackTip = "조식 후 트레이(쟁반)를 셀프 반납대에 두는 호텔이 많으니 다른 테이블 정리 방식을 가볍게 살펴보면 좋아요.",
                xFraction = 0.25f,
                yFraction = 0.78f,
                spotNameHint = "마루노우치 모닝 카페 & 베이커리",
                categoryHint = "카페·바",
                estimatedCostKrw = 24_000L
            )
        ),
        PixelWalkRoom.RESTAURANT to listOf(
            PixelInteractiveObject(
                id = "restaurant_ticket",
                room = PixelWalkRoom.RESTAURANT,
                emoji = "🎫",
                shortLabel = "식권기",
                title = "식권 자판기 (쇼쿠켄키)",
                actionSfx = "* 철컹! 따끈한 돈코츠 라멘 식권 1장이 자판기 출구로 쏙 나왔다!",
                openingLine = "라멘집이나 규동집 입구에 식권 자판기가 있다면 줄 서기 전 또는 안내에 따라 식권을 먼저 뽑아 직원에게 건네는 게 순서예요.",
                fallbackTip = "대부분의 식권기는 1만 엔권·5천 엔권을 못 받는 경우가 많으니 '료가에 오네가이시마스(잔돈 교환 부탁합니다)' 한마디면 OK!",
                xFraction = 0.22f,
                yFraction = 0.50f,
                spotNameHint = "신주쿠 라멘 나기 골목 본점",
                categoryHint = "식당",
                estimatedCostKrw = 16_000L
            ),
            PixelInteractiveObject(
                id = "restaurant_oshibori",
                room = PixelWalkRoom.RESTAURANT,
                emoji = "🧻",
                shortLabel = "물수건",
                title = "오시보리 (따뜻한 물수건)",
                actionSfx = "* 보들보들~ 김이 살짝 도는 오시보리 물수건으로 손을 깨끗이 닦았다!",
                openingLine = "자리에 앉으면 주는 물수건(오시보리)은 손만 가볍게 닦는 용도예요. 얼굴을 문지르거나 탁자를 닦지 않고 접어서 옆에 두세요.",
                fallbackTip = "식사 중 테이블 위에 젓가락 받침(하시토메)이 없다면 젓가락 종이 봉투를 작게 접어 받침으로 쓰는 것도 센스 있는 매너예요.",
                xFraction = 0.49f,
                yFraction = 0.57f,
                spotNameHint = "긴자 스시 카운터 체험",
                categoryHint = "식당",
                estimatedCostKrw = 48_000L
            ),
            PixelInteractiveObject(
                id = "restaurant_ramen",
                room = PixelWalkRoom.RESTAURANT,
                emoji = "🍜",
                shortLabel = "면치기",
                title = "라멘 카운터 & 면치기",
                actionSfx = "* 후루룩~! 진한 육수와 함께 쫄깃한 면발의 향기가 카운터를 채웠다!",
                openingLine = "일본에서 국수를 소리 내어 후루룩(스스루) 먹는 건 국물을 곁들여 맛있게 즐긴다는 자연스러운 칭찬 표현이랍니다.",
                fallbackTip = "점심 피크타임 회전이 빠른 라멘집·소바집에서는 다 먹은 뒤 오랜 시간 스마트폰을 보며 자리를 차지하지 않고 바로 일어나는 게 좋아요.",
                xFraction = 0.72f,
                yFraction = 0.58f,
                spotNameHint = "츠키지 장외시장 카이센동",
                categoryHint = "식당",
                estimatedCostKrw = 35_000L
            ),
            PixelInteractiveObject(
                id = "restaurant_tray",
                room = PixelWalkRoom.RESTAURANT,
                emoji = "🪙",
                shortLabel = "계산판",
                title = "카운터 현금 트레이 (카시톤)",
                actionSfx = "* 찰랑! 은색 작은 접시 위에 지폐와 동전이 단정하게 놓였다!",
                openingLine = "계산대 앞 작은 파란/은색 접시(카시톤)가 놓여 있으면 손에 직접 건네지 말고 접시 위에 현금이나 카드를 올려두는 것이 일본식 예절이에요.",
                fallbackTip = "일행과 함께 식사했을 때는 개별 더치페이(베츠베츠)가 어렵다는 가게도 많으므로 한 명이 계산하고 나중에 정산하는 게 매끄러워요.",
                xFraction = 0.65f,
                yFraction = 0.80f,
                spotNameHint = "도쿄역 라멘 스트리트",
                categoryHint = "식당",
                estimatedCostKrw = 18_000L
            )
        )
    )

    fun resolveSpotForCity(
        room: PixelWalkRoom,
        tappedObject: PixelInteractiveObject?,
        cityName: String
    ): ResolvedWalkSpot {
        val cleanCity = cityName.trim()
        return when {
            cleanCity.contains("오사카") -> when (room) {
                PixelWalkRoom.RYOKAN -> ResolvedWalkSpot(
                    title = tappedObject?.title?.let { "오사카 다다미 료칸 · $it" } ?: "오사카 야마토야 혼텐 료칸",
                    placeName = "도톤보리 야마토야 혼텐 료칸",
                    category = "숙소",
                    latitude = 34.6696,
                    longitude = 135.5056,
                    estimatedCostKrw = 175_000L
                )
                PixelWalkRoom.ONSEN -> ResolvedWalkSpot(
                    title = tappedObject?.title?.let { "소라니와 온천 · $it" } ?: "오사카 소라니와 온천",
                    placeName = "소라니와 온천 (오사카 베이타워)",
                    category = "액티비티",
                    latitude = 34.6687,
                    longitude = 135.4614,
                    estimatedCostKrw = 32_000L
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> ResolvedWalkSpot(
                    title = tappedObject?.title?.let { "호젠지 요코초 · $it" } ?: "도톤보리 호젠지 요코초",
                    placeName = "호젠지 요코초 (도톤보리)",
                    category = "식당",
                    latitude = 34.6681,
                    longitude = 135.5025,
                    estimatedCostKrw = 40_000L
                )
                PixelWalkRoom.AIRPORT -> ResolvedWalkSpot(
                    title = "간사이 공항 라피트 특급 환승",
                    placeName = "간사이 국제공항 & 난바 라피트역",
                    category = "교통",
                    latitude = 34.4347,
                    longitude = 135.2441,
                    estimatedCostKrw = 16_000L
                )
                PixelWalkRoom.HOTEL -> ResolvedWalkSpot(
                    title = "난바 시티 호텔 로비 체크인",
                    placeName = "스위소텔 난카이 오사카",
                    category = "숙소",
                    latitude = 34.6644,
                    longitude = 135.5015,
                    estimatedCostKrw = 190_000L
                )
                PixelWalkRoom.RESTAURANT -> ResolvedWalkSpot(
                    title = "쿠로몬 시장 & 도톤보리 라멘",
                    placeName = "오사카 쿠로몬 시장 로컬 식당",
                    category = "식당",
                    latitude = 34.6654,
                    longitude = 135.5064,
                    estimatedCostKrw = 28_000L
                )
            }
            cleanCity.contains("교토") -> when (room) {
                PixelWalkRoom.RYOKAN -> ResolvedWalkSpot(
                    title = "기온 마치야 전통 료칸 숙박",
                    placeName = "교토 기온 하나미코지 전통 료칸",
                    category = "숙소",
                    latitude = 35.0020,
                    longitude = 135.7751,
                    estimatedCostKrw = 220_000L
                )
                PixelWalkRoom.ONSEN -> ResolvedWalkSpot(
                    title = "아라시야마 온천 & 대나무 정원",
                    placeName = "아라시야마 온천 하나이카다",
                    category = "액티비티",
                    latitude = 35.0128,
                    longitude = 135.6775,
                    estimatedCostKrw = 38_000L
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> ResolvedWalkSpot(
                    title = "교토 폰토초 골목 이자카야",
                    placeName = "폰토초 골목 (기온)",
                    category = "식당",
                    latitude = 35.0046,
                    longitude = 135.7711,
                    estimatedCostKrw = 48_000L
                )
                PixelWalkRoom.AIRPORT -> ResolvedWalkSpot(
                    title = "교토역 하루카 공항 특급 플랫폼",
                    placeName = "JR 교토역 중앙 개찰구 & 라커",
                    category = "교통",
                    latitude = 34.9858,
                    longitude = 135.7588,
                    estimatedCostKrw = 22_000L
                )
                PixelWalkRoom.HOTEL -> ResolvedWalkSpot(
                    title = "가라스마 시티 부티크 호텔",
                    placeName = "더 사우전드 교토 호텔",
                    category = "숙소",
                    latitude = 34.9866,
                    longitude = 135.7615,
                    estimatedCostKrw = 185_000L
                )
                PixelWalkRoom.RESTAURANT -> ResolvedWalkSpot(
                    title = "니시키 시장 오반자이·우동 거리",
                    placeName = "니시키 시장 로컬 카운터 식당",
                    category = "식당",
                    latitude = 35.0050,
                    longitude = 135.7649,
                    estimatedCostKrw = 26_000L
                )
            }
            cleanCity.contains("후쿠오카") -> when (room) {
                PixelWalkRoom.RYOKAN -> ResolvedWalkSpot(
                    title = "하카타 다다미 온돌 료칸 체험",
                    placeName = "하카타 기온 전통 료칸 거리",
                    category = "숙소",
                    latitude = 33.5936,
                    longitude = 130.4139,
                    estimatedCostKrw = 160_000L
                )
                PixelWalkRoom.ONSEN -> ResolvedWalkSpot(
                    title = "나미하노유 천연 온천 힐링",
                    placeName = "하카타 온천 나미하노유",
                    category = "액티비티",
                    latitude = 33.6054,
                    longitude = 130.4021,
                    estimatedCostKrw = 25_000L
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> ResolvedWalkSpot(
                    title = "나카스 야타이 포장마차 거리",
                    placeName = "나카스 야타이 거리",
                    category = "식당",
                    latitude = 33.5919,
                    longitude = 130.4063,
                    estimatedCostKrw = 42_000L
                )
                PixelWalkRoom.AIRPORT -> ResolvedWalkSpot(
                    title = "후쿠오카 공항 지하철 5분 환승",
                    placeName = "후쿠오카 국제공항 터미널",
                    category = "교통",
                    latitude = 33.5859,
                    longitude = 130.4507,
                    estimatedCostKrw = 5_000L
                )
                PixelWalkRoom.HOTEL -> ResolvedWalkSpot(
                    title = "하카타역 직결 시티 호텔",
                    placeName = "JR 규슈 호텔 블로섬 하카타",
                    category = "숙소",
                    latitude = 33.5892,
                    longitude = 130.4178,
                    estimatedCostKrw = 145_000L
                )
                PixelWalkRoom.RESTAURANT -> ResolvedWalkSpot(
                    title = "텐진 원조 돈코츠 라멘 투어",
                    placeName = "하카타 이치란 본사 총본점",
                    category = "식당",
                    latitude = 33.5933,
                    longitude = 130.4071,
                    estimatedCostKrw = 15_000L
                )
            }
            else -> {
                val basePlace = tappedObject?.spotNameHint ?: room.defaultPlaceName
                val latLon = when {
                    basePlace.contains("아사쿠사") -> 35.7118 to 139.7963
                    basePlace.contains("도요스") -> 35.6458 to 139.7867
                    basePlace.contains("야나카") -> 35.7277 to 139.7654
                    basePlace.contains("골든가이") -> 35.6941 to 139.7047
                    basePlace.contains("아키하바라") -> 35.6984 to 139.7731
                    basePlace.contains("에비스") -> 35.6476 to 139.7115
                    basePlace.contains("우에노") -> 35.7138 to 139.7773
                    basePlace.contains("하네다") -> 35.5494 to 139.7798
                    basePlace.contains("나리타") -> 35.7720 to 140.3929
                    basePlace.contains("긴자") -> 35.6681 to 139.7646
                    basePlace.contains("시부야") -> 35.6572 to 139.7029
                    basePlace.contains("마루노우치") -> 35.6812 to 139.7671
                    basePlace.contains("츠키지") -> 35.6655 to 139.7707
                    basePlace.contains("도쿄역") -> 35.6805 to 139.7689
                    else -> room.defaultLat to room.defaultLon
                }
                ResolvedWalkSpot(
                    title = tappedObject?.let { "${it.title} 코스 · $basePlace" } ?: basePlace,
                    placeName = basePlace,
                    category = tappedObject?.categoryHint ?: room.defaultCategory,
                    latitude = latLon.first,
                    longitude = latLon.second,
                    estimatedCostKrw = tappedObject?.estimatedCostKrw ?: room.defaultCostKrw
                )
            }
        }
    }

    val npcsByRoom: Map<PixelWalkRoom, PixelTownNpc> = mapOf(
        PixelWalkRoom.RYOKAN to PixelTownNpc(
            id = "npc_ryokan_haruka",
            room = PixelWalkRoom.RYOKAN,
            name = "오카미 하루카",
            roleLabel = "전통 료칸 안주인",
            emoji = "🏯",
            style = NpcVisualStyle.HARUKA,
            baseXFraction = 0.67f,
            baseYFraction = 0.56f,
            patrolRadiusX = 0.042f,
            speechPuffs = listOf("다다미예절", "유카타👘", "오모테나시"),
            greetingLines = listOf(
                "오카에리나사이! 료칸 현관에서는 신발을 바깥 방향으로 돌려놓고, 다다미 위에서는 실내 슬리퍼까지 벗는답니다.",
                "유카타는 왼쪽 옷깃이 위에 오게 입는 것이 철칙! 아래 [예절 퀴즈]에서 다다미와 가이세키 매너를 직접 시험해 보세요."
            ),
            secretLoreLine = "멋져요! 료칸 4종 스탬프를 모두 모으셨군요. 고요한 다다미 정원이 아름다운 전통 찻집 히든 스팟을 열었어요!",
            spotTitle = "하루카 추천 전통 다다미 찻집",
            spotPlaceName = "아사쿠사 교쿠엔 전통 말차 다실",
            spotCategory = "카페·바",
            estimatedCostKrw = 22_000L
        ),
        PixelWalkRoom.ONSEN to PixelTownNpc(
            id = "npc_onsen_gen",
            room = PixelWalkRoom.ONSEN,
            name = "온천 관리인 겐",
            roleLabel = "노천탕 수질 지킴이",
            emoji = "♨",
            style = NpcVisualStyle.GEN,
            baseXFraction = 0.68f,
            baseYFraction = 0.56f,
            patrolRadiusX = 0.045f,
            speechPuffs = listOf("가케유♨", "수건위치", "문신규정"),
            greetingLines = listOf(
                "어서 오세요! 탕에 들어가기 전엔 가케유로 먼저 몸을 씻고, 작은 수건은 절대 탕 안에 넣지 않고 바위나 머리에 올리는 게 법도랍니다.",
                "등불·온천탕·물통·고양이 스탬프를 모으고 온천 예절 퀴즈까지 풀면 온천 마스터 배지를 드릴게요!"
            ),
            secretLoreLine = "훌륭해요! 온천 스탬프 4곳을 모두 둘러보셨군요. 현지인이 아끼는 히노끼 노천탕 히든 스팟을 추천해 드립니다!",
            spotTitle = "겐의 비밀 히노끼 노천탕",
            spotPlaceName = "도요스 센캬쿠반라이 노천 족욕탕",
            spotCategory = "액티비티",
            estimatedCostKrw = 36_000L
        ),
        PixelWalkRoom.NIGHT_IZAKAYA to PixelTownNpc(
            id = "npc_izakaya_kenji",
            room = PixelWalkRoom.NIGHT_IZAKAYA,
            name = "마스터 켄지",
            roleLabel = "야키토리 골목 장인",
            emoji = "🏮",
            style = NpcVisualStyle.KENJI,
            baseXFraction = 0.34f,
            baseYFraction = 0.65f,
            patrolRadiusX = 0.038f,
            speechPuffs = listOf("오토시🍢", "칸파이🍺", "계산매너"),
            greetingLines = listOf(
                "이랏샤이마세! 처음 나온 작은 안주 '오토시'는 우리 골목의 자릿세 문화니까 당황하지 말고 맥주와 함께 즐겨봐!",
                "음식 위에 젓가락을 세우지 않기, 다 함께 건배하기! [예절 퀴즈]를 통과하면 골목 단골 배지를 바로 달아줄게!"
            ),
            secretLoreLine = "오호! 밤골목 스탬프를 전부 모았구나! 메뉴판이 일본어뿐이어도 걱정 마, 내가 적어주는 비장탄 히든 술집으로 가보라고!",
            spotTitle = "켄지의 단골 히든 야키토리 바",
            spotPlaceName = "신주쿠 골든가이 비밀 2층 바",
            spotCategory = "식당",
            estimatedCostKrw = 39_000L
        ),
        PixelWalkRoom.AIRPORT to PixelTownNpc(
            id = "npc_airport_sakura",
            room = PixelWalkRoom.AIRPORT,
            name = "공항 직원 사쿠라",
            roleLabel = "국제선 안내 승무원",
            emoji = "✈️",
            style = NpcVisualStyle.SAKURA,
            baseXFraction = 0.64f,
            baseYFraction = 0.66f,
            patrolRadiusX = 0.050f,
            speechPuffs = listOf("촬영금지📵", "줄서기!", "매너모드"),
            greetingLines = listOf(
                "요코소(환영합니다)! 입국 심사대 사진 촬영 금지와 도쿄/오사카 에스컬레이터 방향 차이만 익혀도 첫인상이 완벽해져요.",
                "공항 4대 포인트 스탬프를 찍고 상황별 예절 퀴즈 3문제를 맞히면 스마트 공항 마스터 배지를 드려요!"
            ),
            secretLoreLine = "완벽한 입국 준비예요! 비행기와 도심 야경을 한눈에 볼 수 있는 공항 비밀 전망 데크 스팟을 열어드릴게요!",
            spotTitle = "사쿠라의 공항 비밀 전망 데크",
            spotPlaceName = "하네다 제3터미널 에도코지 전망대",
            spotCategory = "관광지",
            estimatedCostKrw = 14_000L
        ),
        PixelWalkRoom.HOTEL to PixelTownNpc(
            id = "npc_hotel_takumi",
            room = PixelWalkRoom.HOTEL,
            name = "지배인 타쿠미",
            roleLabel = "시그니처 호텔 컨시어지",
            emoji = "🛎️",
            style = NpcVisualStyle.TAKUMI,
            baseXFraction = 0.66f,
            baseYFraction = 0.62f,
            patrolRadiusX = 0.042f,
            speechPuffs = listOf("슬리퍼주의", "노팁매너", "샤워커튼"),
            greetingLines = listOf(
                "이랏샤이마세. 시티 호텔에서는 객실용 일회용 슬리퍼를 신고 조식당이나 로비로 내려오지 않는 것이 품격 있는 매너랍니다.",
                "팁 문화 없음, 유니트 배스 샤워커튼 사용법 등 일본 호텔 체크포인트를 지금 퀴즈로 연습해 보시겠어요?"
            ),
            secretLoreLine = "최고의 호텔 매너 손님이시군요! 체크인 후 야경을 즐기기 좋은 시크릿 루프탑 티 라운지를 소개해 드릴게요.",
            spotTitle = "타쿠미 추천 히든 라운지 카페",
            spotPlaceName = "도쿄 미드타운 히비야 전망 라운지",
            spotCategory = "카페·바",
            estimatedCostKrw = 26_000L
        ),
        PixelWalkRoom.RESTAURANT to PixelTownNpc(
            id = "npc_restaurant_hayato",
            room = PixelWalkRoom.RESTAURANT,
            name = "셰프 하야토",
            roleLabel = "로컬 카운터 오너 셰프",
            emoji = "🍜",
            style = NpcVisualStyle.HAYATO,
            baseXFraction = 0.36f,
            baseYFraction = 0.67f,
            patrolRadiusX = 0.040f,
            speechPuffs = listOf("식권먼저🎫", "오시보리", "트레이계산"),
            greetingLines = listOf(
                "오마타세! 일본 작은 식당은 입구 식권 자판기에서 먼저 티켓을 뽑고, 계산할 땐 카운터 은쟁반(카시톤)에 돈을 올려두는 게 예의야!",
                "오시보리 물수건 쓰임새와 면치기 문화를 퀴즈로 마스터하면 미식 매너 배지를 바로 발급해 줄게!"
            ),
            secretLoreLine = "진정한 일본 미식가 탄생이군! 관광객 줄이 적은 장인들의 숨은 심야 라멘·스시 골목을 열어주겠네!",
            spotTitle = "하야토의 시크릿 미식 골목",
            spotPlaceName = "신바시 SL광장 로컬 다찌 식당가",
            spotCategory = "식당",
            estimatedCostKrw = 34_000L
        )
    )

    val secretSpotsByRoom: Map<PixelWalkRoom, PixelRoomSecretSpot> = mapOf(
        PixelWalkRoom.RYOKAN to PixelRoomSecretSpot(
            room = PixelWalkRoom.RYOKAN,
            stampTitle = "전통 다다미 료칸 완주 인장",
            rewardTitle = "히든 스팟: 다다미 다실 & 정원 료칸",
            rewardDescription = "료칸의 4가지 문화 오브젝트를 모두 탐험해 고요한 전통 다실 스팟이 해금되었습니다!",
            spotPlaceName = "야나카 히구라시 다다미 찻집",
            category = "카페·바",
            latitude = 35.7277,
            longitude = 139.7654,
            estimatedCostKrw = 24_000L
        ),
        PixelWalkRoom.ONSEN to PixelRoomSecretSpot(
            room = PixelWalkRoom.ONSEN,
            stampTitle = "온천 힐링 완주 인장",
            rewardTitle = "히든 스팟: 편백숲 시크릿 노천탕",
            rewardDescription = "노천 온천의 4가지 오브젝트를 모두 탐험해 숨은 힐링 온천 스팟이 해금되었습니다!",
            spotPlaceName = "오다이바·도요스 프라이빗 온천 정원",
            category = "액티비티",
            latitude = 35.6458,
            longitude = 139.7867,
            estimatedCostKrw = 45_000L
        ),
        PixelWalkRoom.NIGHT_IZAKAYA to PixelRoomSecretSpot(
            room = PixelWalkRoom.NIGHT_IZAKAYA,
            stampTitle = "밤골목 미식 인장",
            rewardTitle = "히든 스팟: 비장탄 심야 카운터 요코초",
            rewardDescription = "밤의 이자카야 스탬프 4개를 모두 수집해 켄지 마스터의 단골 심야 골목이 열렸습니다!",
            spotPlaceName = "에비스 요코초 & 산겐자야 삼각지대 골목",
            category = "식당",
            latitude = 35.6435,
            longitude = 139.6708,
            estimatedCostKrw = 44_000L
        ),
        PixelWalkRoom.AIRPORT to PixelRoomSecretSpot(
            room = PixelWalkRoom.AIRPORT,
            stampTitle = "스마트 출입국 완주 인장",
            rewardTitle = "히든 스팟: 공항 에도코지 & 야간 활주로 전망대",
            rewardDescription = "공항 4대 포인트를 모두 탐험해 출국 전 마지막으로 들르기 좋은 숨은 명소가 해금되었습니다!",
            spotPlaceName = "하네다 제3터미널 에도코지 & 전망 덱",
            category = "관광지",
            latitude = 35.5446,
            longitude = 139.7679,
            estimatedCostKrw = 18_000L
        ),
        PixelWalkRoom.HOTEL to PixelRoomSecretSpot(
            room = PixelWalkRoom.HOTEL,
            stampTitle = "도쿄 호텔 매너 완주 인장",
            rewardTitle = "히든 스팟: 긴자 루프탑 스카이 가든",
            rewardDescription = "호텔 4대 매너 포인트를 모두 탐험해 야경 산책하기 좋은 시크릿 스팟이 열렸습니다!",
            spotPlaceName = "긴자 식스 (GINZA SIX) 옥상 가든",
            category = "관광지",
            latitude = 35.6696,
            longitude = 139.7640,
            estimatedCostKrw = 20_000L
        ),
        PixelWalkRoom.RESTAURANT to PixelRoomSecretSpot(
            room = PixelWalkRoom.RESTAURANT,
            stampTitle = "로컬 식당 매너 완주 인장",
            rewardTitle = "히든 스팟: 장인의 숨은 오마카세·라멘 거리",
            rewardDescription = "식당 4대 스탬프를 모두 수집해 하야토 셰프가 아끼는 현지 맛집 구역이 해금되었습니다!",
            spotPlaceName = "신바시 유락초 가드 아래 골목 식당가",
            category = "식당",
            latitude = 35.6725,
            longitude = 139.7615,
            estimatedCostKrw = 36_000L
        )
    )

    fun resolveSecretSpotForCity(room: PixelWalkRoom, cityName: String): PixelRoomSecretSpot {
        val base = secretSpotsByRoom.getValue(room)
        val clean = cityName.trim()
        return when {
            clean.contains("오사카") -> when (room) {
                PixelWalkRoom.RYOKAN -> base.copy(
                    spotPlaceName = "나카자키초 전통 목조 다실",
                    latitude = 34.7069,
                    longitude = 135.5055
                )
                PixelWalkRoom.ONSEN -> base.copy(
                    spotPlaceName = "미노오 폭포 산책길 & 유즈 온천",
                    latitude = 34.8536,
                    longitude = 135.4720
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> base.copy(
                    spotPlaceName = "우라난바 골목 히든 타치노미 바",
                    latitude = 34.6649,
                    longitude = 135.5047
                )
                PixelWalkRoom.AIRPORT -> base.copy(
                    spotPlaceName = "간사이 공항 스카이 뷰 전망 홀",
                    latitude = 34.4395,
                    longitude = 135.2528
                )
                PixelWalkRoom.HOTEL -> base.copy(
                    spotPlaceName = "우메다 공중정원 인근 테라스 라운지",
                    latitude = 34.7053,
                    longitude = 135.4906
                )
                PixelWalkRoom.RESTAURANT -> base.copy(
                    spotPlaceName = "신세카이 다찌 우동 & 쿠시카츠 골목",
                    latitude = 34.6525,
                    longitude = 135.5063
                )
            }
            clean.contains("교토") -> when (room) {
                PixelWalkRoom.RYOKAN -> base.copy(
                    spotPlaceName = "난젠지 정원 앞 전통 유두부·다실",
                    latitude = 35.0113,
                    longitude = 135.7937
                )
                PixelWalkRoom.ONSEN -> base.copy(
                    spotPlaceName = "쿠라마 온천 삼나무 노천탕",
                    latitude = 35.1189,
                    longitude = 135.7745
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> base.copy(
                    spotPlaceName = "기야마치 강변 히든 오반자이 골목",
                    latitude = 35.0061,
                    longitude = 135.7704
                )
                PixelWalkRoom.AIRPORT -> base.copy(
                    spotPlaceName = "교토역 공중 회랑 스카이웨이",
                    latitude = 34.9858,
                    longitude = 135.7588
                )
                PixelWalkRoom.HOTEL -> base.copy(
                    spotPlaceName = "히가시야마 루프탑 야경 티 라운지",
                    latitude = 35.0012,
                    longitude = 135.7785
                )
                PixelWalkRoom.RESTAURANT -> base.copy(
                    spotPlaceName = "이치조지 교토 라멘 장인 거리",
                    latitude = 35.0436,
                    longitude = 135.7885
                )
            }
            clean.contains("후쿠오카") -> when (room) {
                PixelWalkRoom.RYOKAN -> base.copy(
                    spotPlaceName = "오호리 공원 일본 정원 말차 다실",
                    latitude = 33.5844,
                    longitude = 130.3766
                )
                PixelWalkRoom.ONSEN -> base.copy(
                    spotPlaceName = "후쓰카이치 천연 유황 온천 마을",
                    latitude = 33.4926,
                    longitude = 130.5174
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> base.copy(
                    spotPlaceName = "다이묘 골목 로바타야키 히든 스팟",
                    latitude = 33.5881,
                    longitude = 130.3948
                )
                PixelWalkRoom.AIRPORT -> base.copy(
                    spotPlaceName = "후쿠오카 공항 국내선 전망 푸드홀",
                    latitude = 33.5966,
                    longitude = 130.4480
                )
                PixelWalkRoom.HOTEL -> base.copy(
                    spotPlaceName = "하카타역 옥상 츠바메노모리 정원",
                    latitude = 33.5897,
                    longitude = 130.4207
                )
                PixelWalkRoom.RESTAURANT -> base.copy(
                    spotPlaceName = "나가하마 어시장 새벽 라멘 골목",
                    latitude = 33.5947,
                    longitude = 130.3867
                )
            }
            else -> base
        }
    }
}
