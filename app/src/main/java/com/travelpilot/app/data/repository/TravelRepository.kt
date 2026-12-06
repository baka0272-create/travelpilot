package com.travelpilot.app.data.repository

import com.travelpilot.app.data.local.BudgetExpenseEntity
import com.travelpilot.app.data.local.CommunityCommentEntity
import com.travelpilot.app.data.local.CommunityPostEntity
import com.travelpilot.app.data.local.EtiquetteProgressEntity
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.PixelWalkStampEntity
import com.travelpilot.app.data.local.TravelDao
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import kotlinx.coroutines.flow.Flow

class TravelRepository(private val dao: TravelDao) {

    val allTrips: Flow<List<TripEntity>> = dao.observeAllTrips()
    val activeTrip: Flow<TripEntity?> = dao.observeActiveTrip()
    val communityPosts: Flow<List<CommunityPostEntity>> = dao.observeCommunityPosts()
    val communityComments: Flow<List<CommunityCommentEntity>> = dao.observeAllCommunityComments()
    val pixelWalkStamps: Flow<List<PixelWalkStampEntity>> = dao.observeAllStamps()
    val etiquetteProgress: Flow<List<EtiquetteProgressEntity>> = dao.observeAllEtiquetteProgress()

    fun observeItinerary(tripId: Long): Flow<List<ItineraryItemEntity>> =
        dao.observeItineraryForTrip(tripId)

    fun observeExpenses(tripId: Long): Flow<List<BudgetExpenseEntity>> =
        dao.observeExpensesForTrip(tripId)

    fun observeWatchedFlights(tripId: Long): Flow<List<WatchedFlightEntity>> =
        dao.observeWatchedFlights(tripId)

    suspend fun ensureStarterCommunityIfEmpty() {
        if (dao.getCommunityPostCount() > 0) return

        val now = System.currentTimeMillis()
        val post1Id = dao.insertCommunityPost(
            CommunityPostEntity(
                authorName = "[샘플] 라멘모험가",
                authorBadge = "도쿄",
                category = "일정공유",
                destinationCity = "도쿄",
                bannerKey = "tokyo",
                title = "아사쿠사~츠키지 도쿄 3박4일 먹방 코스 공유!",
                content = "오전 일찍 츠키지 시장 카이센동 먹고 오후에 센소지 산책하면 동선이 딱 맞아요. 스카이트리는 일몰 30분 전에 올라가는 걸 추천합니다!",
                sharedPrompt = "도쿄 3박4일 150만원 미식",
                tripDays = 4,
                tripBudgetKrw = 1_500_000L,
                likeCount = 24,
                isLiked = false,
                isMine = false,
                createdAt = now - 3_600_000L
            )
        )
        dao.insertCommunityComment(
            CommunityCommentEntity(
                postId = post1Id,
                authorName = "[샘플] 여행초보",
                content = "동선이 진짜 깔끔하네요! 바로 '내 일정에 담기' 해갑니다 :)",
                createdAt = now - 2_400_000L
            )
        )
        dao.insertCommunityComment(
            CommunityCommentEntity(
                postId = post1Id,
                authorName = "[샘플] 스카이라이너",
                content = "스이카 모바일 카드 미리 등록하면 지하철 갈아탈 때 훨씬 편해요.",
                createdAt = now - 1_200_000L
            )
        )

        val post2Id = dao.insertCommunityPost(
            CommunityPostEntity(
                authorName = "[샘플] 몽마르트화가",
                authorBadge = "파리",
                category = "꿀팁",
                destinationCity = "파리",
                bannerKey = "paris",
                title = "파리 비 올 때 실내 미술관 위주 루트 추천",
                content = "루브르 → 오랑주리 → 오르세 순서로 묶으면 비를 거의 안 맞고 인상파 명작까지 하루에 싹 둘러볼 수 있어요.",
                sharedPrompt = "파리 4박5일 280만원 감성",
                tripDays = 5,
                tripBudgetKrw = 2_800_000L,
                likeCount = 18,
                isLiked = false,
                isMine = false,
                createdAt = now - 7_200_000L
            )
        )
        dao.insertCommunityComment(
            CommunityCommentEntity(
                postId = post2Id,
                authorName = "[샘플] 에펠야경",
                content = "실시간 날씨 탭에서 비 소식 뜨면 이 루트로 바꾸면 되겠네요!",
                createdAt = now - 5_000_000L
            )
        )

        dao.insertCommunityPost(
            CommunityPostEntity(
                authorName = "[샘플] 한라봉산책",
                authorBadge = "제주",
                category = "맛집·카페",
                destinationCity = "제주",
                bannerKey = "island",
                title = "애월 해안도로 브런치 + 협재 비양도 노을 스팟",
                content = "16비트 바다 감성 제대로 느낄 수 있는 애월 카페거리! 오후 5시쯤 협재 해수욕장 가면 노을이 정말 예뻐요.",
                sharedPrompt = "제주 2박3일 75만원 힐링",
                tripDays = 3,
                tripBudgetKrw = 750_000L,
                likeCount = 31,
                isLiked = false,
                isMine = false,
                createdAt = now - 14_400_000L
            )
        )
    }

    suspend fun ensureStarterTripIfEmpty() {
        if (dao.getTripCount() > 0) return

        val starterTripId = dao.insertAndActivateTrip(
            TripEntity(
                title = "도쿄 미식 & 아트 3박 4일",
                destinationCity = "도쿄",
                country = "일본",
                latitude = 35.6762,
                longitude = 139.6503,
                startDate = "2027-11-20",
                endDate = "2027-11-23",
                totalDays = 4,
                totalBudgetKrw = 1_600_000L,
                bannerKey = "tokyo",
                notes = "시부야·아사쿠사·츠키지 중심 동선 및 미술관 투어",
                isActive = true
            )
        )

        dao.insertItineraryItems(
            listOf(
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 1,
                    timeSlot = "09:30",
                    title = "나리타 국제공항 도착 및 스카이라이너 탑승",
                    placeName = "나리타 국제공항 (NRT)",
                    category = "항공",
                    latitude = 35.7720,
                    longitude = 140.3929,
                    estimatedCostKrw = 25000L,
                    notes = "스카이라이너 우에노행 티켓 교환",
                    isCompleted = true,
                    sortOrder = 1
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 1,
                    timeSlot = "12:30",
                    title = "긴자 호텔 체크인 & 짐 보관",
                    placeName = "긴자 미쓰이 가든 호텔",
                    category = "숙소",
                    latitude = 35.6681,
                    longitude = 139.7646,
                    estimatedCostKrw = 165000L,
                    notes = "체크인 전 프론트 짐 보관 가능",
                    sortOrder = 2
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 1,
                    timeSlot = "14:00",
                    title = "센소지 & 나카미세 도리 산책",
                    placeName = "아사쿠사 센소지",
                    category = "관광지",
                    latitude = 35.7148,
                    longitude = 139.7967,
                    estimatedCostKrw = 18000L,
                    notes = "오미쿠지 체험 및 말차 디저트",
                    sortOrder = 3
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 1,
                    timeSlot = "18:30",
                    title = "도쿄 스카이트리 야경 감상",
                    placeName = "도쿄 스카이트리",
                    category = "관광지",
                    latitude = 35.7101,
                    longitude = 139.8107,
                    estimatedCostKrw = 32000L,
                    notes = "일몰 30분 전 입장 추천",
                    sortOrder = 4
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 2,
                    timeSlot = "08:30",
                    title = "츠키지 장외시장 아침 해산물 덮밥",
                    placeName = "츠키지 장외시장",
                    category = "식당",
                    latitude = 35.6655,
                    longitude = 139.7707,
                    estimatedCostKrw = 45000L,
                    notes = "현금 소액 준비",
                    sortOrder = 1
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 2,
                    timeSlot = "13:00",
                    title = "모리 미술관 & 롯폰기 힐즈 전망대",
                    placeName = "모리 미술관",
                    category = "액티비티",
                    latitude = 35.6605,
                    longitude = 139.7292,
                    estimatedCostKrw = 24000L,
                    notes = "사전 온라인 예매 확인",
                    sortOrder = 2
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 2,
                    timeSlot = "17:30",
                    title = "시부야 스카이 루프탑 전망",
                    placeName = "시부야 스카이",
                    category = "관광지",
                    latitude = 35.6585,
                    longitude = 139.7023,
                    estimatedCostKrw = 28000L,
                    notes = "강풍 시 루프탑 폐쇄 여부 실시간 날씨 탭 확인",
                    sortOrder = 3
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 3,
                    timeSlot = "10:00",
                    title = "메이지 신궁 & 하라주쿠 오모테산도",
                    placeName = "메이지 신궁",
                    category = "관광지",
                    latitude = 35.6764,
                    longitude = 139.6993,
                    estimatedCostKrw = 15000L,
                    notes = "숲길 산책 후 오모테산도 카페",
                    sortOrder = 1
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 3,
                    timeSlot = "15:00",
                    title = "오모테산도 스페셜티 로스터리 카페",
                    placeName = "키츠네 카페 오모테산도",
                    category = "카페·바",
                    latitude = 35.6645,
                    longitude = 139.7124,
                    estimatedCostKrw = 16000L,
                    notes = "시그니처 라떼 & 말차 디저트",
                    sortOrder = 2
                ),
                ItineraryItemEntity(
                    tripId = starterTripId,
                    dayNumber = 3,
                    timeSlot = "19:00",
                    title = "신주쿠 오모이데 요코초 저녁",
                    placeName = "신주쿠 오모이데 요코초",
                    category = "식당",
                    latitude = 35.6930,
                    longitude = 139.6996,
                    estimatedCostKrw = 55000L,
                    notes = "야키토리 및 로컬 이자카야",
                    sortOrder = 3
                )
            )
        )

        dao.insertExpense(
            BudgetExpenseEntity(
                tripId = starterTripId,
                title = "인천-나리타 왕복 항공권 (KAL703)",
                category = "항공",
                amountKrw = 420_000L,
                dayNumber = 1,
                note = "사전 좌석 지정 포함"
            )
        )
        dao.insertExpense(
            BudgetExpenseEntity(
                tripId = starterTripId,
                title = "시부야 부티크 호텔 3박",
                category = "숙박",
                amountKrw = 540_000L,
                dayNumber = 1,
                note = "조식 불포함, 역 도보 5분"
            )
        )
        dao.insertExpense(
            BudgetExpenseEntity(
                tripId = starterTripId,
                title = "나리타 스카이라이너 & 스이카 충전",
                category = "교통",
                amountKrw = 65_000L,
                dayNumber = 1,
                note = "공항 이동 및 시내 전철"
            )
        )
        dao.insertExpense(
            BudgetExpenseEntity(
                tripId = starterTripId,
                title = "츠키지 시장 카이센동",
                category = "식비",
                amountKrw = 48_000L,
                dayNumber = 2,
                note = "2인 기준 점심"
            )
        )

        dao.insertWatchedFlight(
            WatchedFlightEntity(
                tripId = starterTripId,
                callsign = "KAL703",
                routeLabel = "ICN → NRT"
            )
        )
    }

    suspend fun createTrip(trip: TripEntity): Long = dao.insertAndActivateTrip(trip)

    suspend fun createCompleteTrip(
        trip: TripEntity,
        stops: List<ItineraryItemEntity>,
        expenses: List<BudgetExpenseEntity>,
        watchedFlight: WatchedFlightEntity?
    ): Long = dao.insertCompleteTrip(trip, stops, expenses, watchedFlight)

    suspend fun selectActiveTrip(tripId: Long) = dao.setActiveTrip(tripId)

    suspend fun deleteTrip(tripId: Long) = dao.deleteTrip(tripId)

    suspend fun addItineraryItem(item: ItineraryItemEntity) = dao.insertItineraryItem(item)

    suspend fun addItineraryItems(items: List<ItineraryItemEntity>) = dao.insertItineraryItems(items)

    suspend fun applyAlternativeStops(
        toUpdate: List<ItineraryItemEntity>,
        toInsert: List<ItineraryItemEntity>
    ) = dao.applyAlternativeStops(toUpdate, toInsert)

    suspend fun toggleItineraryCompleted(itemId: Long, completed: Boolean) =
        dao.updateItineraryCompleted(itemId, completed)

    suspend fun deleteItineraryItem(itemId: Long) = dao.deleteItineraryItem(itemId)

    suspend fun addExpense(expense: BudgetExpenseEntity) = dao.insertExpense(expense)

    suspend fun deleteExpense(expenseId: Long) = dao.deleteExpense(expenseId)

    suspend fun addWatchedFlight(flight: WatchedFlightEntity) = dao.insertWatchedFlight(flight)

    suspend fun deleteWatchedFlight(flightId: Long) = dao.deleteWatchedFlight(flightId)

    suspend fun addCommunityPost(post: CommunityPostEntity): Long = dao.insertCommunityPost(post)

    suspend fun toggleCommunityLike(post: CommunityPostEntity) {
        val nextLiked = !post.isLiked
        val nextCount = (post.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        dao.updateCommunityPostLike(post.id, nextLiked, nextCount)
    }

    suspend fun deleteCommunityPost(postId: Long) = dao.deleteCommunityPost(postId)

    suspend fun addCommunityComment(comment: CommunityCommentEntity): Long =
        dao.insertCommunityComment(comment)

    suspend fun recordPixelWalkStamp(objectId: String, roomId: String) {
        dao.insertStamp(PixelWalkStampEntity(objectId = objectId, roomId = roomId))
    }

    suspend fun recordEtiquetteProgress(
        scenarioId: String,
        roomId: String,
        isPassed: Boolean,
        bestScore: Int
    ) {
        dao.upsertEtiquetteProgress(
            EtiquetteProgressEntity(
                scenarioId = scenarioId,
                roomId = roomId,
                isPassed = isPassed,
                bestScore = bestScore
            )
        )
    }
}
