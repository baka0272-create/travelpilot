package com.travelpilot.app.data.model

data class EtiquetteChoice(
    val label: String,
    val isCorrect: Boolean,
    val npcReactionLine: String,
    val points: Int
)

data class EtiquetteScenario(
    val id: String,
    val room: PixelWalkRoom,
    val orderIndex: Int,
    val situationTitle: String,
    val situationPrompt: String,
    val choices: List<EtiquetteChoice>,
    val culturalReason: String,
    val keyPhraseJapanese: String,
    val keyPhrasePronunciation: String,
    val keyPhraseMeaning: String,
    val suggestedAiQuestions: List<String>
)

data class EtiquetteBadgeSpec(
    val room: PixelWalkRoom,
    val badgeTitle: String,
    val badgeEmoji: String,
    val badgeDescription: String
)

data class EtiquetteAiFollowUpReply(
    val question: String,
    val answer: String,
    val recommendedSpotName: String,
    val recommendedSpotCategory: String,
    val recommendedLat: Double,
    val recommendedLon: Double,
    val recommendedCostKrw: Long,
    val usefulPhraseJp: String,
    val usefulPhraseKo: String,
    val isSampleMode: Boolean = false
)

object EtiquetteCatalog {

    const val SCENARIOS_PER_ROOM = 3
    const val TOTAL_SCENARIO_COUNT = 18
    const val TOTAL_BADGE_COUNT = 6
    const val GRAND_MASTER_TITLE = "일본 문화·예절 그랜드 마스터"

    val badgesByRoom: Map<PixelWalkRoom, EtiquetteBadgeSpec> = mapOf(
        PixelWalkRoom.RYOKAN to EtiquetteBadgeSpec(
            room = PixelWalkRoom.RYOKAN,
            badgeTitle = "다다미·유카타 예절 마스터",
            badgeEmoji = "🏯",
            badgeDescription = "현관 신발 정돈, 다다미·유카타 여밈, 가이세키 예법을 모두 정복했어요!"
        ),
        PixelWalkRoom.ONSEN to EtiquetteBadgeSpec(
            room = PixelWalkRoom.ONSEN,
            badgeTitle = "히노끼 노천탕 매너 마스터",
            badgeEmoji = "♨",
            badgeDescription = "가케유·수건 위치·탈의실 물기 닦기까지 완벽한 온천 여행자가 되었어요!"
        ),
        PixelWalkRoom.NIGHT_IZAKAYA to EtiquetteBadgeSpec(
            room = PixelWalkRoom.NIGHT_IZAKAYA,
            badgeTitle = "요코초 이자카야 고수",
            badgeEmoji = "🏮",
            badgeDescription = "오토시 자릿세와 건배, 계산 예절까지 현지 단골처럼 능숙해졌어요!"
        ),
        PixelWalkRoom.AIRPORT to EtiquetteBadgeSpec(
            room = PixelWalkRoom.AIRPORT,
            badgeTitle = "스마트 공항·환승 마스터",
            badgeEmoji = "✈️",
            badgeDescription = "입국 심사, 에스컬레이터 좌·우, 대중교통 매너모드를 완벽 숙지했어요!"
        ),
        PixelWalkRoom.HOTEL to EtiquetteBadgeSpec(
            room = PixelWalkRoom.HOTEL,
            badgeTitle = "도쿄 시티 호텔 매너 마스터",
            badgeEmoji = "🛎️",
            badgeDescription = "슬리퍼 구역 구분, 노팁 문화, 샤워커튼 에티켓을 모두 익혔어요!"
        ),
        PixelWalkRoom.RESTAURANT to EtiquetteBadgeSpec(
            room = PixelWalkRoom.RESTAURANT,
            badgeTitle = "일본 로컬 미식가 마스터",
            badgeEmoji = "🍜",
            badgeDescription = "식권 자판기, 오시보리 물수건, 카운터 계산 접시까지 완벽해요!"
        )
    )

    val scenariosByRoom: Map<PixelWalkRoom, List<EtiquetteScenario>> = mapOf(
        PixelWalkRoom.RYOKAN to listOf(
            EtiquetteScenario(
                id = "ryokan_1",
                room = PixelWalkRoom.RYOKAN,
                orderIndex = 1,
                situationTitle = "다다미 객실 입장 & 캐리어 다루기",
                situationPrompt = "료칸 직원이 객실 문 앞까지 바퀴 달린 큰 캐리어를 끌고 오려 합니다. 다다미방에 막 들어서려는 순간, 어떤 행동이 맞을까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "실내 슬리퍼를 현관(토콘마/마루)에 벗어두고 양말 차림으로 올라간다",
                        isCorrect = true,
                        npcReactionLine = "정답이에요! 다다미는 왕골 소재라 슬리퍼나 캐리어 바퀴가 닿으면 쉽게 상하기 때문에 마루에서 꼭 벗고 올라간답니다.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "복도에서 신던 실내 슬리퍼를 신은 채 그대로 다다미 위로 걸어 들어간다",
                        isCorrect = false,
                        npcReactionLine = "앗, 조심! 다다미방은 맨발이나 양말만 허용돼요. 화장실 앞 전용 슬리퍼와도 구분해서 신어야 한답니다.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "캐리어를 다다미 한가운데까지 바퀴로 굴려서 끌고 간다",
                        isCorrect = false,
                        npcReactionLine = "어머, 다다미가 눌리거나 긁힐 수 있어요! 보통 마루(엔가와) 공간에 세우거나 살짝 들어 옮겨주세요.",
                        points = 0
                    )
                ),
                culturalReason = "다다미는 천연 왕골(이구사)을 촘촘히 엮어 만들어 습기와 마찰에 민감합니다. 테두리의 천 장식(헤리) 또한 문중의 문양이 들어갔던 전통 때문에 밟지 않는 것이 예의입니다.",
                keyPhraseJapanese = "お部屋、失礼いたします",
                keyPhrasePronunciation = "오헤야, 시츠레이 이타시마스",
                keyPhraseMeaning = "실례하겠습니다 (방에 들어설 때 / 인사할 때)",
                suggestedAiQuestions = listOf(
                    "다다미방 화장실 전용 슬리퍼를 그대로 신고 나와버렸을 땐?",
                    "무거운 캐리어를 다다미 위에 두어야 할 때 보호 방법이 있나요?"
                )
            ),
            EtiquetteScenario(
                id = "ryokan_2",
                room = PixelWalkRoom.RYOKAN,
                orderIndex = 2,
                situationTitle = "유카타(浴衣) 올바른 여밈 방향",
                situationPrompt = "온천을 마치고 객실에 준비된 유카타를 입으려 거울 앞에 섰습니다. 료칸 밖 마당이나 식당에 갈 때 유카타 옷깃은 어느 쪽이 위로 오게 여며야 할까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "내 몸 기준 왼쪽 옷깃이 바깥(위)으로 오도록 여미고 오비(띠)를 묶는다",
                        isCorrect = true,
                        npcReactionLine = "완벽해요! '좌앞(히다리마에)'이라고 해서 상대방이 봤을 때 'y'자 형태가 되도록 왼쪽 옷깃을 위로 올리는 게 정석이에요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "오른손이 들어가기 편하게 오른쪽 옷깃이 위로 오도록 여민다",
                        isCorrect = false,
                        npcReactionLine = "큰일 날 뻔했어요! 오른쪽 옷깃이 위로 오는 '우마에(미기마에)'는 고인에게 입히는 수의 착용법이라 살아있는 사람은 절대 피해야 해요.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "허리띠 없이 오픈 가디건처럼 앞을 풀어헤치고 나간다",
                        isCorrect = false,
                        npcReactionLine = "유카타는 허리띠(오비)를 허리 아래 골반 쪽에 단정히 둘러야 헐렁하게 풀리지 않는답니다!",
                        points = 0
                    )
                ),
                culturalReason = "전통 기모노·유카타는 본인 기준 왼쪽 옷깃이 위에 오게(상대가 보면 'y' 모양) 입습니다. 반대로 여미면 장례식 수의가 되므로 료칸 직원이 정중히 고쳐 입혀주기도 합니다.",
                keyPhraseJapanese = "浴衣の着方はこれで合っていますか？",
                keyPhrasePronunciation = "유카타노 키카타와 코레데 앗테이마스카?",
                keyPhraseMeaning = "유카타 이렇게 입는 게 맞나요?",
                suggestedAiQuestions = listOf(
                    "남녀 유카타 오비(허리띠) 매듭 위치 차이가 있나요?",
                    "유카타 위에 추울 때 걸치는 겉옷(하오리)을 입을 때 예절은?"
                )
            ),
            EtiquetteScenario(
                id = "ryokan_3",
                room = PixelWalkRoom.RYOKAN,
                orderIndex = 3,
                situationTitle = "가이세키 식사 & 젓가락 예절",
                situationPrompt = "정갈한 가이세키 저녁 자리에서 일행과 맛있는 생선 구이를 나눠 먹으려 합니다. 일본 식탁에서 절대 피해야 할 행동은 무엇을 피하는 선택일까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "내 젓가락으로 음식을 집어 작은 개인 접시에 내려놓은 뒤 건네준다",
                        isCorrect = true,
                        npcReactionLine = "아주 센스 있는 예절이에요! 젓가락끼리 직접 음식을 넘기는 행동(하시와타시)은 장례 의식을 떠올리게 해서 작은 접시를 거쳐 건네야 합니다.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "일행의 젓가락에 내 젓가락으로 생선 한 점을 공중에서 바로 넘겨준다",
                        isCorrect = false,
                        npcReactionLine = "어머, 조심하세요! 젓가락에서 젓가락으로 직접 음식을 건네는 건 일본에서 가장 엄격히 피하는 식사 금기예요.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "잠깐 자리를 비우며 밥그릇 한가운데 젓가락을 수직으로 꽂아둔다",
                        isCorrect = false,
                        npcReactionLine = "밥에 젓가락을 꽂는 '타테바시' 역시 제사상 의미가 있어 젓가락 받침(하시토메)에 가로로 내려두어야 해요!",
                        points = 0
                    )
                ),
                culturalReason = "일본 식사 예절에서 젓가락끼리 음식을 옮기거나(하시와타시) 밥에 세워 꽂는 것(타테바시)은 불교 장례 의식에서 유래한 금기입니다. 나눌 땐 개인 접시(토리자라)에 내려주세요.",
                keyPhraseJapanese = "取り皿をもう一枚いただけますか？",
                keyPhrasePronunciation = "토리자라오 모우 이치마이 이타다케마스카?",
                keyPhraseMeaning = "앞접시 하나만 더 주실 수 있나요?",
                suggestedAiQuestions = listOf(
                    "료칸 직원이 이부자리를 펴줄 때 방에 계속 있어야 하나요?",
                    "가이세키에서 못 먹는 해산물이 있으면 체크인 때 말해도 되나요?"
                )
            )
        ),
        PixelWalkRoom.ONSEN to listOf(
            EtiquetteScenario(
                id = "onsen_1",
                room = PixelWalkRoom.ONSEN,
                orderIndex = 1,
                situationTitle = "온천탕 입욕 전 필수 절차 (가케유)",
                situationPrompt = "탈의실에서 옷을 모두 벗고 공용 노천 온천탕 안으로 들어왔습니다. 뜨거운 온천수가 눈앞에 보이는데, 가장 먼저 무엇을 해야 할까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "샤워 부스에서 몸을 깨끗이 씻은 뒤, 발끝부터 가케유(온수 끼얹기)를 하고 입욕한다",
                        isCorrect = true,
                        npcReactionLine = "모범 답안입니다! 비누 거품을 깨끗이 헹군 후 심장에서 먼 발·손부터 따뜻한 물을 적시면 혈압 쇼크도 막고 모두의 수질도 깨끗해지죠.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "차가우니 씻지 않고 바로 온천탕에 몸을 담가 먼저 몸을 녹인다",
                        isCorrect = false,
                        npcReactionLine = "잠깐만요! 땀과 화장품이 남아있는 채로 공용탕에 바로 들어가는 건 가장 큰 매너 위반이에요. 꼭 먼저 씻어주세요!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "수영장처럼 가볍게 수영복이나 속옷을 입은 채 조용히 들어간다",
                        isCorrect = false,
                        npcReactionLine = "일반 일본 대중 온천은 위생상 수영복이나 속옷 착용이 금지되어 있답니다. (혼욕 특구 등 수영복 지정 구역 제외)",
                        points = 0
                    )
                ),
                culturalReason = "일본 온천은 '다 함께 맑은 물을 나누는 휴식 공간'입니다. 세척 구역에서 땀과 화장·기름기를 깨끗이 씻고 '가케유'로 체온을 적응시킨 뒤 입욕하는 것이 기본입니다.",
                keyPhraseJapanese = "かかり湯をしてから入ります",
                keyPhrasePronunciation = "카카리유오 시테카라 하이리마스",
                keyPhraseMeaning = "따뜻한 물로 먼저 헹군 뒤 들어가겠습니다",
                suggestedAiQuestions = listOf(
                    "서서 샤워할 때 물이 옆 사람에게 튀지 않게 앉아서 씻어야 하나요?",
                    "온천욕 후 물로 다시 씻어내지 않는 게 좋다고 하던데 맞나요?"
                )
            ),
            EtiquetteScenario(
                id = "onsen_2",
                room = PixelWalkRoom.ONSEN,
                orderIndex = 2,
                situationTitle = "온천 내 작은 수건(타월) 보관 위치",
                situationPrompt = "샤워 후 작은 세면 수건을 들고 온천 탕 안으로 들어가려 합니다. 입욕하는 동안 이 작은 수건은 어디에 두어야 예의에 어긋나지 않을까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "탕 밖 돌선반이나 머리 위에 곱게 접어 올려두고 탕 물에는 닿지 않게 한다",
                        isCorrect = true,
                        npcReactionLine = "정확해요! 수건이 온천수에 닿지 않도록 머리 위에 올리거나 탕 테두리 돌 위에 올려두는 것이 일본 온천의 상징적인 에티켓이죠.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "뜨거운 탕 안에서 수건을 물에 적셔 몸을 살짝 문지른다",
                        isCorrect = false,
                        npcReactionLine = "노노! 세제나 땀이 묻었을 수 있는 수건을 공용 탕에 담그면 수질이 오염된다고 여겨 크게 눈총을 받게 됩니다.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "가슴과 주요 부위를 가리기 위해 수건을 두른 채 물속에 함께 잠긴다",
                        isCorrect = false,
                        npcReactionLine = "이동할 때 살짝 가리는 건 괜찮지만, 물속에 들어갈 땐 수건이 물에 잠기지 않도록 반드시 탕 밖이나 머리 위로 빼주세요.",
                        points = 0
                    )
                ),
                culturalReason = "탕 안에 수건을 넣으면 세균이나 세제 잔여물이 온천수에 풀릴 수 있어 금지됩니다. 긴 머리카락 역시 물에 닿지 않게 머리끈으로 묶어 올려주세요.",
                keyPhraseJapanese = "タオルはお湯に入れないでください",
                keyPhrasePronunciation = "타오루와 오유니 이레나이데 쿠다사이",
                keyPhraseMeaning = "수건은 온천탕 물에 넣지 말아 주세요",
                suggestedAiQuestions = listOf(
                    "타투/문신이 작게 있는데 공용 온천에서 스티커로 가리면 입욕 가능한가요?",
                    "여성 생리 중이거나 문신이 클 때 대안인 가족탕(카시키리부로) 예약 팁은?"
                )
            ),
            EtiquetteScenario(
                id = "onsen_3",
                room = PixelWalkRoom.ONSEN,
                orderIndex = 3,
                situationTitle = "탈의실 복귀 & 스마트폰 촬영 규정",
                situationPrompt = "노천탕의 멋진 대나무 정원 풍경이 너무 예쁘고, 이제 물놀이를 마치고 탈의실로 나가려는 참입니다. 어떤 행동이 올바를까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "탈의실 입장 전 욕장 출구에서 작은 수건으로 물기를 최대한 닦고 들어간다",
                        isCorrect = true,
                        npcReactionLine = "베테랑 온천 여행자시네요! 물기를 대충 털고 탈의실 바닥을 흥건히 적시지 않도록 꼼꼼히 닦고 나가는 배려가 핵심이에요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "아무도 없을 때 1초만 노천탕 정원 풍경을 스마트폰으로 몰래 찍는다",
                        isCorrect = false,
                        npcReactionLine = "절대 안 돼요! 사람이 없더라도 욕장·탈의실 내 카메라 사용은 불법 촬영 오해와 즉시 퇴장 조치를 받을 수 있습니다.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "물기가 줄줄 흐르는 채로 바로 탈의실 매트 위로 걸어가 선풍기 바람을 쐰다",
                        isCorrect = false,
                        npcReactionLine = "그렇게 나가면 다음 사람이 양말을 신다가 탈의실 바닥 물기에 젖어 미끄러질 수 있답니다!",
                        points = 0
                    )
                ),
                culturalReason = "탈의실은 다른 손님이 옷과 양말을 갈아입는 마른 공간입니다. 욕실 경계선에서 수건을 짜가며 물기를 닦고 들어가는 것이 일본 목욕탕의 아름다운 배려입니다.",
                keyPhraseJapanese = "貸切風呂の予約はできますか？",
                keyPhrasePronunciation = "카시키리부로노 요야쿠와 데키마스카?",
                keyPhraseMeaning = "프라이빗 전세탕 예약이 가능한가요?",
                suggestedAiQuestions = listOf(
                    "온천 탈의실 로커 100엔 동전 환급 방식 주의점이 있나요?",
                    "아이나 어르신과 함께 갈 때 온천 물 온도 확인 팁을 알려주세요."
                )
            )
        ),
        PixelWalkRoom.NIGHT_IZAKAYA to listOf(
            EtiquetteScenario(
                id = "izakaya_1",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                orderIndex = 1,
                situationTitle = "주문 안 한 기본 안주 '오토시(お通し)'",
                situationPrompt = "이자카야 카운터에 앉자마자 내가 주문하지도 않은 작은 콩요리 접시가 먼저 나왔고, 나중에 영수증에 인당 400엔이 찍혀 있습니다. 어떻게 대처할까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "일본 정통 이자카야의 자릿세 겸 웰컴 에피타이저 문화로 이해하고 맛있게 먹는다",
                        isCorrect = true,
                        npcReactionLine = "바로 그거야! 오토시(간사이에서는 '츠키다시')는 음식이 나오기 전 허기를 달래주는 정식 테이블 차지 문화랍니다.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "'주문한 적 없으니 바가지 같다'며 화를 내고 접시를 밀어낸다",
                        isCorrect = false,
                        npcReactionLine = "이봐요 손님, 바가지가 아니라 일본 선술집의 수백 년 된 자릿세 문화라 거절이 어려운 경우가 대부분이야!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "무료 서비스(공짜)인 줄 알고 3번 이상 공짜 리필을 요구한다",
                        isCorrect = false,
                        npcReactionLine = "리필하면 비용이 추가되거나 가게 주인이 곤란해할 수 있어! 알레르기가 있을 때만 미리 말해주면 센스 만점이지.",
                        points = 0
                    )
                ),
                culturalReason = "이자카야는 테이블·공간 이용료 개념으로 자리에 앉으면 첫 음료와 함께 소량의 전채 요리 '오토시(お通し)'를 제공하며, 보통 1인당 300~600엔이 청구됩니다.",
                keyPhraseJapanese = "お通しはいくらですか？",
                keyPhrasePronunciation = "오토시와 이쿠라데스카?",
                keyPhraseMeaning = "기본 자릿세(오토시)는 얼마인가요?",
                suggestedAiQuestions = listOf(
                    "오토시 재료에 못 먹는 알레르기가 있을 땐 거절이나 변경이 가능한가요?",
                    "술을 못 마시는데 이자카야에서 소프트드링크만 시켜도 되나요?"
                )
            ),
            EtiquetteScenario(
                id = "izakaya_2",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                orderIndex = 2,
                situationTitle = "첫 잔 건배(칸파이) & 꼬치 빼먹기",
                situationPrompt = "일행 3명이 각자 생맥주와 하이볼을 주문했고, 내 음료만 먼저 나왔습니다. 또한 야키토리 닭꼬치도 함께 도착했네요. 가장 일본식 매너에 맞는 행동은?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "일행 음료가 모두 나올 때까지 잠깐 기다렸다가 '칸파이!' 함께 외친 뒤 한 모금 마신다",
                        isCorrect = true,
                        npcReactionLine = "하하, 최고야! 일본에서는 모두 잔을 들고 다 같이 첫 잔을 부딪치는 '칸파이(乾杯)' 문화가 정말 중요하거든!",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "김 빠지기 전에 혼자 먼저 원샷해버리고 일행에게 나중에 마시라고 한다",
                        isCorrect = false,
                        npcReactionLine = "아이구, 술꾼처럼 보이지만 일본 회식·모임 자리에선 다 같이 건배를 기다리는 게 기본 예의야!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "야키토리 꼬치를 먹다가 다 쓴 나무 꼬치를 탁자 바닥에 어지럽게 흩뿌린다",
                        isCorrect = false,
                        npcReactionLine = "테이블 위에 작은 대나무 통(쿠시이레)이 준비돼 있어! 다 먹은 꼬치는 꼬치 통에 쏙 꽂아두면 깔끔해!",
                        points = 0
                    )
                ),
                culturalReason = "일본 이자카야에서는 첫 음료로 '토리아에즈 나마(우선 생맥주)'처럼 모두 잔이 모일 때까지 기다렸다 함께 건배합니다. 다 먹은 야키토리 꼬치는 탁자의 원통에 정리하세요.",
                keyPhraseJapanese = "とりあえず生ビールをお願いします",
                keyPhrasePronunciation = "토리아에즈 나마비루오 오네가이시마스",
                keyPhraseMeaning = "우선 생맥주 한 잔 부탁드려요",
                suggestedAiQuestions = listOf(
                    "야키토리 꼬치를 나무에서 다 빼놓고 나눠 먹는 게 실례인가요?",
                    "오토시 외에 1인 1드링크 필수 규정이 있는지 어떻게 확인하나요?"
                )
            ),
            EtiquetteScenario(
                id = "izakaya_3",
                room = PixelWalkRoom.NIGHT_IZAKAYA,
                orderIndex = 3,
                situationTitle = "이자카야 흡연석 확인 & 계산 요청",
                situationPrompt = "즐겁게 저녁을 마치고 이제 계산을 하고 일어나려 합니다. 종업원이 주방에서 바쁘게 움직일 때 어떻게 계산을 요청하는 게 좋을까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "'스미마센, 오카이케이 오네가이시마스'라고 정중히 말하거나 테이블 계산표를 들고 카운터로 간다",
                        isCorrect = true,
                        npcReactionLine = "멋져! 자리 계산인지 카운터 계산인지 헷갈릴 때도 '오카이케이(계산)' 한마디면 직원이 미소 지으며 바로 안내해 줄 거야.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "자리에 그냥 1만 엔 지폐를 던져두고 직원에게 말도 없이 바로 나간다",
                        isCorrect = false,
                        npcReactionLine = "위험해! 일본은 팁 문화가 없어서 주인 없는 돈을 그냥 두고 나가면 미결제나 분실로 오해받아 쫓아올 수 있어.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "한국처럼 큰 소리로 '여기요 이모!' 외치며 손가락을 튕겨 부른다",
                        isCorrect = false,
                        npcReactionLine = "손가락을 튕기거나 과하게 부르는 건 무례하게 느껴질 수 있어. 눈을 마주치고 '스미마센!' 하는 게 깔끔해.",
                        points = 0
                    )
                ),
                culturalReason = "작은 이자카야는 자리에서 '오카이케이(お会計)'를 요청해 정산하는 경우가 많고, 대형 프랜차이즈는 테이블의 전표 클립을 들고 출입구 카운터로 가져가 계산합니다.",
                keyPhraseJapanese = "お会計をお願いいたします",
                keyPhrasePronunciation = "오카이케이오 오네가이이타시마스",
                keyPhraseMeaning = "계산 부탁드립니다",
                suggestedAiQuestions = listOf(
                    "이자카야 입장 전 전 좌석 흡연 가능 매장인지 피하는 표현이 있을까요?",
                    "오래된 현금 전용 골목 바에서 카드 결제가 될지 물어보는 법은?"
                )
            )
        ),
        PixelWalkRoom.AIRPORT to listOf(
            EtiquetteScenario(
                id = "airport_1",
                room = PixelWalkRoom.AIRPORT,
                orderIndex = 1,
                situationTitle = "일본 공항 입국 심사대 스마트폰 매너",
                situationPrompt = "일본 공항 입국 심사 대기 줄에 서 있습니다. 마침 한국에 있는 가족에게 도착 인증 사진을 찍어 보내고 싶은데 어떻게 해야 할까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "입국 심사·세관 구역은 촬영·통화 금지이므로 Visit Japan QR만 띄워두고 세관 통과 후 로비에서 찍는다",
                        isCorrect = true,
                        npcReactionLine = "정답입니다! 입국 심사대와 수하물 수취 구역, 세관 검사대는 보안 구역이라 사진·영상 촬영 시 직원이 즉시 삭제를 요청한답니다.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "심사대 부스가 잘 나오도록 줄 서 있는 상태로 인증 셀카를 찍는다",
                        isCorrect = false,
                        npcReactionLine = "앗! 카메라 금지 표지판이 곳곳에 붙어 있어요. 보안 구역 촬영은 법적 문제나 심사 지연의 원인이 될 수 있어요.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "입국 심사관 앞에서 큰 목소리로 영상 통화를 하며 순서를 기다린다",
                        isCorrect = false,
                        npcReactionLine = "심사 대기 라인에서는 통화 자제와 모자·선글라스·마스크 미리 벗기가 원활한 입국 에티켓이에요.",
                        points = 0
                    )
                ),
                culturalReason = "일본 공항의 출입국 심사 구역과 세관 검사 구역은 국가 보안 시설로 분류되어 사진·동영상 촬영 및 통화가 엄격히 제한됩니다.",
                keyPhraseJapanese = "入国審査のQRコードはこちらです",
                keyPhrasePronunciation = "뉴우코쿠신사노 QR코도와 코치라데스",
                keyPhraseMeaning = "입국심사 QR 코드는 여기 있습니다",
                suggestedAiQuestions = listOf(
                    "반입 금지 품목(육가공품·과일·일부 감기약) 세관 주의사항이 궁금해요",
                    "공항에서 시내로 가는 막차를 놓쳤을 때 심야 리무진 매너가 있나요?"
                )
            ),
            EtiquetteScenario(
                id = "airport_2",
                room = PixelWalkRoom.AIRPORT,
                orderIndex = 2,
                situationTitle = "도쿄·오사카 에스컬레이터 & 캐리어 예절",
                situationPrompt = "나리타/하네다 공항에서 큰 28인치 캐리어를 끌고 전철 환승역 에스컬레이터를 타려 합니다. 가장 안전하고 예의 바른 선택은?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "큰 캐리어를 끌 땐 엘리베이터를 우선 이용하고, 에스컬레이터에서는 한 손에 짐을 꼭 잡고 걷지 않는다",
                        isCorrect = true,
                        npcReactionLine = "최고의 매너예요! 참고로 도쿄는 왼쪽에 서고, 오사카는 오른쪽에 서지만 큰 캐리어는 추락 사고 방지를 위해 엘리베이터가 가장 안전해요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "큰 캐리어 두 개를 양옆으로 나란히 세워 에스컬레이터 통로를 완전히 막고 수다를 떤다",
                        isCorrect = false,
                        npcReactionLine = "보통 비워두는 추월 방향을 캐리어가 막거나, 캐리어가 경사에서 미끄러질 수 있어 매우 위험하답니다.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "뒤 사람이 빠르게 올라올 수 있도록 28인치 캐리어를 한 손으로 끌고 에스컬레이터를 뛰어 올라간다",
                        isCorrect = false,
                        npcReactionLine = "무거운 캐리어를 들고 에스컬레이터를 걸어 오르내리면 대형 낙하 사고 위험이 있어 역무원이 크게 주의 준답니다.",
                        points = 0
                    )
                ),
                culturalReason = "지역마다 에스컬레이터 줄 서는 방향이 다르며(도쿄: 좌측 대기 / 오사카: 우측 대기), 최근 일본 철도사들은 대형 수하물 소지 시 반드시 엘리베이터 이용을 권장합니다.",
                keyPhraseJapanese = "エレベーターはどちらですか？",
                keyPhrasePronunciation = "에레베타와 도치라데스카?",
                keyPhraseMeaning = "엘리베이터는 어느 쪽인가요?",
                suggestedAiQuestions = listOf(
                    "신칸센 특대 수하물(세 변 합 160cm 초과) 사전 예약 규정이 어떻게 되나요?",
                    "도쿄역처럼 복잡한 역에서 코인 라커 빈자리 찾는 팁이 있을까요?"
                )
            ),
            EtiquetteScenario(
                id = "airport_3",
                room = PixelWalkRoom.AIRPORT,
                orderIndex = 3,
                situationTitle = "공항 리무진·전철 내 탑승 에티켓",
                situationPrompt = "공항을 출발해 도심으로 향하는 공항 철도(스카이라이너·JR)에 탑승했습니다. 주변 승객들을 배려하는 올바른 행동은 무엇일까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "휴대폰을 매너모드(무음)로 두고, 큰 백팩은 앞으로 메거나 선반에 올린다",
                        isCorrect = true,
                        npcReactionLine = "완벽합니다! 일본 대중교통에서는 전화 통화를 피하고, 백팩이 뒤 사람 몸에 닿지 않게 앞으로 메는 것이 생활화된 매너예요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "큰 백팩을 멘 채 객실 문 바로 앞 통로에 우뚝 서서 내리는 사람 앞을 막는다",
                        isCorrect = false,
                        npcReactionLine = "문 앞 통로는 승하차 시 잠시 비켜주고, 백팩을 앞으로 메거나 손에 들면 좁은 열차 안에서도 부딪히지 않아요!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "지인에게 도착했다고 스피커폰으로 크게 10분간 통화한다",
                        isCorrect = false,
                        npcReactionLine = "일본 전철 내부에서는 작은 목소리라도 음성 통화를 자제하고 텍스트 메시지로 연락하는 게 철칙이에요.",
                        points = 0
                    )
                ),
                culturalReason = "일본 지하철·공항 열차 안에는 '매너모드 설정 및 통화 자제', '가방은 앞으로(前は抱える)' 안내가 항상 방송되며 조용한 이동 문화를 중시합니다.",
                keyPhraseJapanese = "降りる人が先ですので、一度降ります",
                keyPhrasePronunciation = "오리루 히토가 사키데스노데, 이치도 오리마스",
                keyPhraseMeaning = "내리는 분이 먼저라 잠시 비켜서 내리겠습니다",
                suggestedAiQuestions = listOf(
                    "일본 공항에서 시내 호텔로 캐리어를 당일 배송(택배) 보내는 법이 궁금해요",
                    "우선석(노약자석) 주변에서는 휴대폰 전원까지 꺼야 하나요?"
                )
            )
        ),
        PixelWalkRoom.HOTEL to listOf(
            EtiquetteScenario(
                id = "hotel_1",
                room = PixelWalkRoom.HOTEL,
                orderIndex = 1,
                situationTitle = "시티 호텔 vs 료칸 슬리퍼 착용 구역",
                situationPrompt = "도심 시티 호텔 객실에서 1회용 흰색 실내 슬리퍼를 신었습니다. 이제 1층 로비 편의점이나 조식 레스토랑에 가려는데 그대로 내려가도 될까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "시티 호텔의 실내 슬리퍼·가운은 객실 내부 전용이므로 외출용 신발과 옷으로 갈아입고 내려간다",
                        isCorrect = true,
                        npcReactionLine = "정확하십니다! 료칸에서는 유카타와 게타 차림으로 관내를 돌아다닐 수 있지만, 일반 서양식 시티·비즈니스 호텔은 객실 밖 착용이 금지돼 있어요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "잠깐 커피만 마시고 올라올 거니 호텔 객실 잠옷과 일회용 슬리퍼 차림으로 로비에 내려간다",
                        isCorrect = false,
                        npcReactionLine = "잠시만요 손님! 일반 호텔 로비나 조식당에서는 안전과 품격을 위해 실내 슬리퍼와 잠옷 차림 출입을 제한한답니다.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "밖에 비가 오니 객실 일회용 슬리퍼를 신고 호텔 밖 길거리 편의점까지 다녀온다",
                        isCorrect = false,
                        npcReactionLine = "얇은 종이·부직포 소재의 객실 슬리퍼는 금세 젖어 미끄러지고 위생상 객실 밖 사용이 불가합니다!",
                        points = 0
                    )
                ),
                culturalReason = "전통 료칸(관내 슬리퍼·유카타 허용)과 일반 호텔(객실 전용)의 복장 기준은 정반대입니다. 단, 대욕장이 있는 비즈니스 호텔(도미인 등)은 관내복 허용 구역을 안내문에 별도로 표시합니다.",
                keyPhraseJapanese = "チェックイン前ですが、荷物を預かっていただけますか？",
                keyPhrasePronunciation = "체크인 마에데스가, 니모츠오 아즈캇테 이타다케마스카?",
                keyPhraseMeaning = "체크인 전인데 짐을 잠시 맡아주시겠어요?",
                suggestedAiQuestions = listOf(
                    "체크아웃 후에도 밤 비행기 시간 전까지 호텔에 짐 보관이 가능한가요?",
                    "도쿄 비즈니스 호텔 방이 작을 때 캐리어 펼치는 공간 팁이 있나요?"
                )
            ),
            EtiquetteScenario(
                id = "hotel_2",
                room = PixelWalkRoom.HOTEL,
                orderIndex = 2,
                situationTitle = "일본 호텔 팁(봉사료) & 욕실 샤워커튼",
                situationPrompt = "일본 호텔에서 벨보이가 짐을 올려다 주었고, 이제 객실 일체형 욕실(유니트 배스)에서 샤워를 하려고 합니다. 올바른 행동은?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "팁 대신 진심 어린 감사 인사를 전하고, 샤워 시 방수 커튼을 욕조 안쪽으로 넣고 씻는다",
                        isCorrect = true,
                        npcReactionLine = "완벽합니다! 일본은 팁 문화가 없어 별도 팁을 주면 오히려 당황하고, 샤워커튼을 욕조 안에 넣어야 바닥 침수 사고를 막을 수 있어요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "샤워커튼을 욕조 바깥쪽으로 빼둔 채 씻어서 욕실 전체에 물이 찰랑이게 만든다",
                        isCorrect = false,
                        npcReactionLine = "큰일 납니다! 유니트 배스 바닥은 방수 한계가 있어 물이 문턱을 넘어가 카펫이 젖으면 수리비 청구가 될 수도 있어요.",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "침대 머리맡에 팁을 놓아두면 다음 날 룸클리닝 직원이 알아서 챙겨갈 것이라 생각한다",
                        isCorrect = false,
                        npcReactionLine = "일본 호텔 메이드들은 손님의 분실물·현금으로 여겨 손대지 않고 그대로 두거나 프론트에 분실물 신고를 하는 경우가 대부분이에요.",
                        points = 0
                    )
                ),
                culturalReason = "일본은 서비스 요금(사비스료)이 숙박료에 이미 포함되어 있어 팁을 주지 않는 것이 원칙이며, 침대에 현금을 두면 분실물로 보관합니다. 유니트 배스에서는 커튼을 반드시 욕조 안으로 넣으세요.",
                keyPhraseJapanese = "タオルをもう一枚お願いできますか？",
                keyPhrasePronunciation = "타오루오 모우 이치마이 오네가이 데키마스카?",
                keyPhraseMeaning = "수건을 한 장 더 부탁드릴 수 있을까요?",
                suggestedAiQuestions = listOf(
                    "연박할 때 친환경 청소를 위해 문에 붙이는 자석(에코 청소) 매너가 궁금해요",
                    "객실에 없는 다리미나 멀티 어댑터를 프론트에서 빌릴 수 있나요?"
                )
            ),
            EtiquetteScenario(
                id = "hotel_3",
                room = PixelWalkRoom.HOTEL,
                orderIndex = 3,
                situationTitle = "호텔 조식 뷔페 & 야간 정숙 매너",
                situationPrompt = "아침 조식 뷔페에 입장했는데 크루아상과 일본 가정식 반찬이 아주 푸짐하게 차려져 있습니다. 가장 바람직한 조식 이용 매너는?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "먹을 수 있는 만큼만 조금씩 담고, 남은 음식을 종이컵이나 가방에 싸 가지 않는다",
                        isCorrect = true,
                        npcReactionLine = "품격 있는 투숙객이시네요! 일본 조식당은 식중독 안전상 음식 외부 반출을 엄격히 금지하며, 조금씩 여러 번 가져다 드시는 것이 좋아요.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "점심 도시락으로 쓰려고 지퍼백을 꺼내 빵과 삶은 계란을 가방에 잔뜩 담는다",
                        isCorrect = false,
                        npcReactionLine = "죄송하지만 조식 뷔페 음식의 외부 반출은 식중독 예방 규정으로 모든 일본 호텔에서 금지되어 있답니다!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "밤 11시 복도와 얇은 벽 너머로 들릴 정도로 스피커 음악을 크게 틀고 파티를 한다",
                        isCorrect = false,
                        npcReactionLine = "일본 도심 호텔은 컴팩트한 구조라 야간에는 복도와 객실 소음을 조용히 유지해 주셔야 서로 편안히 쉴 수 있어요.",
                        points = 0
                    )
                ),
                culturalReason = "일본 호텔은 식위생 법규상 테이크아웃 전용 커피 컵 제공 구역 외에 뷔페 음식 외부 반출을 불허하며, '모타이나이(아깝다)' 정신으로 먹을 양만 덜어 먹습니다.",
                keyPhraseJapanese = "朝食は何時から何時までですか？",
                keyPhrasePronunciation = "초쇼쿠와 난지카라 난지마데 데스카?",
                keyPhraseMeaning = "조식은 몇 시부터 몇 시까지인가요?",
                suggestedAiQuestions = listOf(
                    "늦은 밤 호텔로 배달(우버이츠 등)을 시켰을 때 1층 로비에서 받아야 하나요?",
                    "체크아웃 시간 10시가 너무 빠른데 레이트 체크아웃 요청 팁이 있나요?"
                )
            )
        ),
        PixelWalkRoom.RESTAURANT to listOf(
            EtiquetteScenario(
                id = "restaurant_1",
                room = PixelWalkRoom.RESTAURANT,
                orderIndex = 1,
                situationTitle = "식권 자판기(쇼쿠켄키) & 잔돈 교환",
                situationPrompt = "유명한 일본 라멘집에 들어가려는데 문 옆에 식권 자판기가 있고 지갑엔 1만 엔권 한 장뿐인데 기계가 고액권을 거부합니다. 어떻게 할까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "자판기에서 1만 엔권이 안 들어가면 주방 직원에게 '료가에(잔돈 교환)'를 정중히 부탁해 천 엔권으로 바꾼다",
                        isCorrect = true,
                        npcReactionLine = "딱 맞는 대처야! 식권기가 있는 식당은 티켓을 먼저 뽑아야 주문이 들어가며, 큰 돈은 직원에게 말하면 웃으며 바로 천 엔짜리로 바꿔준단다.",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "식권 기계를 무시하고 일단 빈자리에 앉아 큰 소리로 라멘 한 그릇 달라고 외친다",
                        isCorrect = false,
                        npcReactionLine = "자판기 식당은 티켓 번호로 조리 순서와 정산이 돌아가서 꼭 입구에서 식권을 먼저 사서 건네줘야 해!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "옆에서 줄 서 있는 일본인 손님 지갑을 가리키며 잔돈을 억지로 바꾸려 든다",
                        isCorrect = false,
                        npcReactionLine = "다른 손님보다 가게 카운터 직원에게 '스미마센, 료가에 오네가이시마스' 하면 바로 해결될 일이지!",
                        points = 0
                    )
                ),
                culturalReason = "혼자서도 운영할 수 있도록 효율화한 일본 라멘·소바·돈까스 매장은 '식권기(食券機)'가 주문을 대신합니다. 대개 1,000엔권과 동전만 인식하므로 직원이 잔돈 교환(両替)을 도와줍니다.",
                keyPhraseJapanese = "すみません、両替をお願いできますか？",
                keyPhrasePronunciation = "스미마센, 료가에오 오네가이 데키마스카?",
                keyPhraseMeaning = "실례지만 잔돈(천 엔권) 교환 부탁드려도 될까요?",
                suggestedAiQuestions = listOf(
                    "줄이 긴 식당에서 식권을 먼저 뽑고 줄을 서야 하나요, 순서가 와서 뽑나요?",
                    "라멘집에서 마늘이나 파 토핑 빼달라고 요청하는 일본어 표현은?"
                )
            ),
            EtiquetteScenario(
                id = "restaurant_2",
                room = PixelWalkRoom.RESTAURANT,
                orderIndex = 2,
                situationTitle = "오시보리(물수건) 사용 & 면치기 매너",
                situationPrompt = "식당 카운터 자리에 앉자 따뜻한 물수건(오시보리)이 나왔고, 곧 김이 모락모락 나는 뜨거운 소바·라멘 그릇이 놓였습니다. 가장 자연스러운 행동은?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "오시보리로 손만 가볍게 닦고, 면을 후루룩(스스루) 소리 내며 맛있게 즐긴다",
                        isCorrect = true,
                        npcReactionLine = "이야~ 일본 미식 고수 다 됐네! 물수건으로 얼굴이나 식탁을 닦지 않고 손만 닦는 것, 그리고 면을 공기와 함께 호로록 마시는 건 멋진 로컬 스타일이야!",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "땀을 식히려고 따뜻한 오시보리로 얼굴과 목 뒤를 문지른 뒤 테이블 국물까지 닦는다",
                        isCorrect = false,
                        npcReactionLine = "허허, 아저씨들 간혹 얼굴 닦는 분도 있지만 원래는 손 닦는 전용이고, 탁자는 티슈로 닦아야 깔끔하단다!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "파스타처럼 면을 숟가락 위에 빙글빙글 돌돌 말아 포크 없이 조용히 끊어 먹는다",
                        isCorrect = false,
                        npcReactionLine = "소리 안 내도 예의 어긋난 건 아니지만, 일본 면 요리는 면발을 끊지 않고 공기와 함께 후루룩 들이켜야 향이 배가된단다!",
                        points = 0
                    )
                ),
                culturalReason = "오시보리는 식전 손을 정결히 닦는 물수건입니다. 또한 일본에서 면 요리(라멘·소바·우동)를 소리 내어 먹는 것은 뜨거운 면을 식히고 육수 풍미를 높이는 자연스러운 식문화입니다.",
                keyPhraseJapanese = "ごちそうさまでした！とても美味しかったです",
                keyPhrasePronunciation = "고치소우사마데시타! 토테모 오이시캇타데스",
                keyPhraseMeaning = "잘 먹었습니다! 정말 맛있었어요",
                suggestedAiQuestions = listOf(
                    "일본 식당에서 1인 1메뉴 주문 원칙 때문에 아이랑 나눠 먹으면 안 되나요?",
                    "다 먹은 그릇을 카운터 위 높은 선반에 올려두고 내려가야 하나요?"
                )
            ),
            EtiquetteScenario(
                id = "restaurant_3",
                room = PixelWalkRoom.RESTAURANT,
                orderIndex = 3,
                situationTitle = "카운터 계산 접시(카시톤) & 자리 매너",
                situationPrompt = "식사를 마치고 계산대에 섰는데 점원 앞에 작은 파란색 현금 트레이(접시)가 놓여 있습니다. 현금이나 카드를 어떻게 건네는 게 일본식 에티켓일까요?",
                choices = listOf(
                    EtiquetteChoice(
                        label = "직원 손에 직접 쥐여주지 않고 계산대 위 작은 트레이(접시) 위에 가지런히 올려둔다",
                        isCorrect = true,
                        npcReactionLine = "정답! 트레이(카시톤) 위에 돈을 두면 서로 금액을 정확히 눈으로 확인하고 위생도 지킬 수 있어 가장 배려 깊은 계산법이란다!",
                        points = 20
                    ),
                    EtiquetteChoice(
                        label = "직원이 트레이를 내밀고 있는데도 무시하고 직원 손바닥 위에 돈을 꽉 쥐여준다",
                        isCorrect = false,
                        npcReactionLine = "일본에서는 돈과 영수증 금액 확인·위생을 위해 점원이 접시로 받고 접시로 거스름돈을 돌려주는 게 기본이랍니다!",
                        points = 0
                    ),
                    EtiquetteChoice(
                        label = "뒤에 대기 줄이 10명 넘게 서 있는데 식사를 다 하고도 1시간 동안 차를 안 시킨 채 계속 폰만 본다",
                        isCorrect = false,
                        npcReactionLine = "웨이팅이 긴 회전식 라멘·스시집에서는 식사 후 빠르게 자리를 비워주는 것이 다른 손님과 가게를 위한 배려랍니다!",
                        points = 0
                    )
                ),
                culturalReason = "일본 거의 모든 상점과 식당 계산대에는 '카시톤(カルトン/코인트레이)'이 놓여 있습니다. 금액 오차를 줄이고 위생을 지키기 위해 돈·카드를 트레이 위에 놓는 것이 표준 매너입니다.",
                keyPhraseJapanese = "別々でお会計できますか？",
                keyPhrasePronunciation = "베츠베츠데 오카이케이 데키마스카?",
                keyPhraseMeaning = "각자 따로 계산할 수 있을까요?",
                suggestedAiQuestions = listOf(
                    "일본 식당에 입장할 때 빈자리가 보여도 직원이 안내할 때까지 기다려야 하나요?",
                    "점심(런치) 메뉴만 현금 결제고 디너엔 카드가 되는 이유와 확인 팁은?"
                )
            )
        )
    )
}
