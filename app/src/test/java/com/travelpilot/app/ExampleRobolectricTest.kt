package com.travelpilot.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.travelpilot.app.data.remote.OpenSkyParser
import com.travelpilot.app.data.repository.DiscoveredPlace
import com.travelpilot.app.data.repository.OpenPlacesRepository
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("트래블파일럿", appName)
    }

    @Test
    fun `mainActivity launches directly without mandatory Google Sign-In and allows optional login`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("one_tap_prompt_input")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("agent_sign_in_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `normalizeItineraryCategory maps legacy and subdivided labels`() {
        assertEquals("숙소", normalizeItineraryCategory("숙박"))
        assertEquals("식당", normalizeItineraryCategory("식사"))
        assertEquals("관광지", normalizeItineraryCategory("관광"))
        assertEquals("카페·바", normalizeItineraryCategory("카페·바"))
    }

    @Test
    fun `openSkyParser parses state vector correctly`() {
        val sampleJson = """
            {
              "time": 1763250000,
              "states": [
                ["71bf01", "KAL703  ", "Republic of Korea", 1763249990, 1763249995, 139.75, 35.68, 9500.0, false, 230.0, 92.5, 0.0]
              ]
            }
        """.trimIndent()
        val snapshot = OpenSkyParser.parseStates(sampleJson)
        assertEquals(1, snapshot.flights.size)
        val flight = snapshot.flights.first()
        assertEquals("KAL703", flight.callsign)
        assertEquals("71BF01", flight.icao24)
        assertFalse(flight.onGround)
        assertEquals(9500, flight.altitudeMetersInt)
        assertEquals(828, flight.speedKmh)
    }

    @Test
    fun `destinationOverview provides landmarks foods and cultural summary`() = runBlocking {
        val placesRepo = OpenPlacesRepository()
        val tokyoOverview = placesRepo.buildDestinationOverview("도쿄")
        assertTrue(tokyoOverview.keyLandmarks.contains("센소지"))
        assertTrue(tokyoOverview.signatureFoods.isNotBlank())
        assertTrue(tokyoOverview.culturalFeatures.isNotBlank())

        val samplePlaces = listOf(
            DiscoveredPlace(
                id = "1",
                name = "벨렝 탑",
                category = "관광지",
                summary = "리스본을 대표하는 마누엘 양식 요새",
                latitude = 38.6916,
                longitude = -9.2160,
                sourceLabel = "Wikipedia"
            ),
            DiscoveredPlace(
                id = "2",
                name = "파스테이스 드 벨렝",
                category = "카페·바",
                summary = "에그타르트 원조 베이커리",
                latitude = 38.6975,
                longitude = -9.2032,
                sourceLabel = "OSM 검증"
            )
        )
        val customOverview = placesRepo.buildDestinationOverview("리스본", samplePlaces)
        assertTrue(customOverview.keyLandmarks.contains("벨렝 탑"))
        assertTrue(customOverview.signatureFoods.contains("파스테이스 드 벨렝"))
        assertTrue(customOverview.culturalFeatures.contains("리스본"))

        val aiDraft = PlaceholderAiRepository().generateOneTapTrip("파리 4박5일 감성 여행")
        assertNotNull(aiDraft.destinationOverview)
        assertTrue(aiDraft.destinationOverview!!.keyLandmarks.contains("에펠탑"))
    }

    @Test
    fun `tokyo landmark filter keeps real spots ending in gu and filters wards`() {
        val repo = OpenPlacesRepository()
        assertFalse(
            repo.isAdministrativeOrNoiseTitle(
                title = "메이지 진구",
                extract = "도쿄도 시부야구에 있는 신사로 관광 명소로 유명하다.",
                cityName = "도쿄"
            )
        )
        assertTrue(
            repo.isAdministrativeOrNoiseTitle(
                title = "시부야구",
                extract = "시부야구는 일본 도쿄도에 있는 특별구 중 하나이다.",
                cityName = "도쿄"
            )
        )
    }

    @Test
    fun `wikipedia and nominatim DTOs deserialize cleanly with Moshi`() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val wikiAdapter = moshi.adapter(com.travelpilot.app.data.remote.WikiGeoSearchResponse::class.java)
        val wikiJson = """
            {
              "query": {
                "pages": {
                  "12345": {
                    "pageid": 12345,
                    "title": "센소지",
                    "extract": "도쿄 다이토구 아사쿠사에 위치한 불교 사찰이다.",
                    "fullurl": "https://ko.wikipedia.org/wiki/%EC%84%BC%EC%86%8C%EC%A7%80",
                    "coordinates": [{"lat": 35.7148, "lon": 139.7967}]
                  }
                }
              }
            }
        """.trimIndent()
        val wikiParsed = wikiAdapter.fromJson(wikiJson)
        val page = wikiParsed?.query?.pages?.get("12345")
        assertNotNull(page)
        assertEquals("센소지", page?.title)
        assertEquals(35.7148, page?.coordinates?.firstOrNull()?.lat ?: 0.0, 0.0001)

        val nomAdapter = moshi.adapter(com.travelpilot.app.data.remote.NominatimPlaceDto::class.java)
        val nomJson = """
            {
              "place_id": 998877,
              "lat": "35.6586",
              "lon": "139.7454",
              "name": "도쿄 타워",
              "display_name": "도쿄 타워, 미나토구, 도쿄도, 일본",
              "category": "tourism",
              "type": "attraction",
              "importance": 0.72
            }
        """.trimIndent()
        val nomParsed = nomAdapter.fromJson(nomJson)
        assertEquals(998877L, nomParsed?.placeId)
        assertEquals("도쿄 타워", nomParsed?.name)
        assertEquals("tourism", nomParsed?.category)
    }

    @Test
    fun `disruptionDetector flags severe weather and flight delays on itinerary`() {
        val trip = com.travelpilot.app.data.local.TripEntity(
            id = 1L,
            title = "도쿄 여행",
            destinationCity = "도쿄",
            country = "일본",
            latitude = 35.6762,
            longitude = 139.6503,
            startDate = "2027-11-20",
            endDate = "2027-11-22",
            totalDays = 3,
            totalBudgetKrw = 1_500_000L,
            isActive = true
        )
        val items = listOf(
            com.travelpilot.app.data.local.ItineraryItemEntity(
                id = 10L,
                tripId = 1L,
                dayNumber = 1,
                timeSlot = "09:30",
                title = "나리타 공항 도착",
                placeName = "나리타 공항",
                category = "항공",
                latitude = 35.7720,
                longitude = 140.3929
            ),
            com.travelpilot.app.data.local.ItineraryItemEntity(
                id = 11L,
                tripId = 1L,
                dayNumber = 1,
                timeSlot = "17:30",
                title = "시부야 스카이 전망대",
                placeName = "시부야 스카이",
                category = "관광지",
                latitude = 35.6585,
                longitude = 139.7023
            )
        )
        val stormWeather = com.travelpilot.app.data.repository.CityWeatherBundle(
            cityName = "도쿄",
            countryLabel = "일본",
            forecast = com.travelpilot.app.data.remote.WeatherForecastResponse(
                current = com.travelpilot.app.data.remote.CurrentWeatherDto(
                    temperature2m = 14.0,
                    relativeHumidity2m = 90,
                    apparentTemperature = 11.0,
                    weatherCode = 65,
                    windSpeed10m = 45.0
                )
            )
        )
        val delayedFlight = listOf(
            com.travelpilot.app.data.model.TrackedFlightStatus(
                callsign = "KAL703",
                routeLabel = "ICN → NRT",
                status = com.travelpilot.app.data.model.FlightScheduleStatus.DELAYED,
                delayMinutes = 120
            )
        )

        val combined = com.travelpilot.app.domain.DisruptionDetector.evaluate(
            trip = trip,
            itineraryItems = items,
            weatherBundle = stormWeather,
            flightStatuses = delayedFlight,
            simulationScenario = com.travelpilot.app.data.model.SimulationScenario.NONE
        )
        assertEquals(com.travelpilot.app.data.model.DisruptionType.COMBINED, combined.type)
        assertTrue(combined.affectedStopIds.contains(10L))
        assertTrue(combined.affectedStopIds.contains(11L))
        assertFalse(combined.isSimulated)
    }

    @Test
    fun `exchangeAndTransitRepository resolves currency and parses Overpass stations`() {
        val repo = com.travelpilot.app.data.repository.ExchangeAndTransitRepository()
        assertEquals("JPY", repo.resolveCurrencySpec("일본", "도쿄").code)
        assertEquals("EUR", repo.resolveCurrencySpec("프랑스", "파리").code)
        assertEquals("THB", repo.resolveCurrencySpec("태국", "방콕").code)

        val overpassSample = """
            {
              "elements": [
                {
                  "id": 5001,
                  "lat": 35.6580,
                  "lon": 139.7016,
                  "tags": {
                    "name": "渋谷駅",
                    "name:ko": "시부야역",
                    "railway": "station",
                    "operator": "JR East"
                  }
                }
              ]
            }
        """.trimIndent()
        val stations = repo.parseOverpassTransitStations(overpassSample, 35.6585, 139.7023)
        assertEquals(1, stations.size)
        assertEquals("시부야역", stations.first().name)
        assertTrue(stations.first().lineLabel.contains("JR East"))
    }

    @Test
    fun `pixelWalkCatalog exposes 6 rooms with 4 interactive objects each and city spots`() = runBlocking {
        assertEquals(6, com.travelpilot.app.data.model.PixelWalkRoom.entries.size)
        com.travelpilot.app.data.model.PixelWalkRoom.entries.forEach { room ->
            val objs = com.travelpilot.app.data.model.PixelWalkCatalog.objectsByRoom[room].orEmpty()
            assertEquals("Expected 4 objects in $room", 4, objs.size)
        }
        val osakaIzakaya = com.travelpilot.app.data.model.PixelWalkCatalog.resolveSpotForCity(
            room = com.travelpilot.app.data.model.PixelWalkRoom.NIGHT_IZAKAYA,
            tappedObject = null,
            cityName = "오사카"
        )
        assertTrue(osakaIzakaya.placeName.contains("호젠지"))

        val reply = PlaceholderAiRepository().generatePixelWalkGuideLine(
            room = com.travelpilot.app.data.model.PixelWalkRoom.AIRPORT,
            tappedObject = com.travelpilot.app.data.model.PixelWalkCatalog.objectsByRoom[com.travelpilot.app.data.model.PixelWalkRoom.AIRPORT]?.first(),
            tripCity = "도쿄",
            tripTitle = "도쿄 감성 여행",
            existingStopTitles = listOf("센소지 산책"),
            weatherSummary = "도쿄 14° · 비",
            isRaining = true
        )
        assertTrue(reply.isSampleMode)
        assertTrue(reply.message.contains("빗방울"))
        assertTrue(reply.placeName.isNotBlank())
    }

    @Test
    fun `aiErrorClassifier detects prepayment credit depletion and formats Korean message`() {
        val depletedEx = IllegalStateException(
            "AI 대체 일정 생성 오류",
            RuntimeException(
                "Your prepayment credits are depleted. Please go to AI Studio at https://ai.studio/projects to manage your project and billing."
            )
        )
        assertTrue(com.travelpilot.app.data.repository.AiErrorClassifier.isQuotaOrBillingDepleted(depletedEx))

        val quotaEx = RuntimeException("429 RESOURCE_EXHAUSTED: Quota exceeded for quota metric")
        assertTrue(com.travelpilot.app.data.repository.AiErrorClassifier.isQuotaOrBillingDepleted(quotaEx))

        val normalEx = IllegalStateException("Temporary DNS failure")
        assertFalse(com.travelpilot.app.data.repository.AiErrorClassifier.isQuotaOrBillingDepleted(normalEx))

        val friendlyMsg = com.travelpilot.app.data.repository.AiErrorClassifier.toUserFriendlyMessage(
            depletedEx,
            "픽셀 일본 산책"
        )
        assertTrue(friendlyMsg.contains("선불 크레딧"))
        assertFalse(friendlyMsg.contains("ai.studio/projects"))
    }

    @Test
    fun `pixelWalkCatalog defines 6 living NPCs and resolves room secret spots by city`() {
        com.travelpilot.app.data.model.PixelWalkRoom.entries.forEach { room ->
            assertNotNull("Missing NPC for $room", com.travelpilot.app.data.model.PixelWalkCatalog.npcsByRoom[room])
            assertNotNull("Missing secret spot for $room", com.travelpilot.app.data.model.PixelWalkCatalog.secretSpotsByRoom[room])
        }
        val kyotoSecret = com.travelpilot.app.data.model.PixelWalkCatalog.resolveSecretSpotForCity(
            com.travelpilot.app.data.model.PixelWalkRoom.ONSEN,
            "교토"
        )
        assertTrue(kyotoSecret.spotPlaceName.contains("쿠라마"))
    }

    @Test
    fun `pixelWalkViewModel uses zero AI quota on exploration and caches manual AI tips`() = runBlocking {
        var walkAiCalls = 0
        val delegate = PlaceholderAiRepository()
        val countingAiRepo = object : com.travelpilot.app.data.repository.AiRepository by delegate {
            override val isSampleMode: Boolean = false
            override suspend fun generatePixelWalkGuideLine(
                room: com.travelpilot.app.data.model.PixelWalkRoom,
                tappedObject: com.travelpilot.app.data.model.PixelInteractiveObject?,
                tripCity: String,
                tripTitle: String,
                existingStopTitles: List<String>,
                weatherSummary: String?,
                isRaining: Boolean
            ): com.travelpilot.app.data.model.PixelWalkGuideReply {
                walkAiCalls++
                return delegate.generatePixelWalkGuideLine(
                    room, tappedObject, tripCity, tripTitle, existingStopTitles, weatherSummary, isRaining
                ).copy(isSampleMode = false)
            }
        }

        val vm = com.travelpilot.app.ui.viewmodel.PixelWalkViewModel(countingAiRepo)
        val ctx = com.travelpilot.app.ui.viewmodel.PixelWalkTripContext(
            tripCity = "도쿄",
            tripTitle = "도쿄 3박4일",
            existingStopTitles = listOf("센소지"),
            weatherSummary = "도쿄 18° · 맑음",
            isLiveRaining = false
        )

        vm.ensureInitialGreeting(ctx)
        vm.selectRoom(com.travelpilot.app.data.model.PixelWalkRoom.NIGHT_IZAKAYA, ctx)
        val vending = com.travelpilot.app.data.model.PixelWalkCatalog.objectsByRoom[com.travelpilot.app.data.model.PixelWalkRoom.NIGHT_IZAKAYA]!!.first()
        vm.tapObject(vending, ctx)
        val kenji = com.travelpilot.app.data.model.PixelWalkCatalog.npcsByRoom[com.travelpilot.app.data.model.PixelWalkRoom.NIGHT_IZAKAYA]!!
        vm.tapNpc(kenji, ctx)
        assertEquals(0, walkAiCalls)
        assertTrue(vending.id in vm.stampedObjectIds.value)

        // Manual AI button call invokes AI once, then hits cache on repeat
        vm.requestManualAiTip(ctx)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        kotlinx.coroutines.delay(100L)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, walkAiCalls)

        vm.requestManualAiTip(ctx)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, walkAiCalls)
    }

    @Test
    fun `liveRadarViewModel defers disruption AI proposal until manual trigger`() = runBlocking {
        var proposalCalls = 0
        val delegate = PlaceholderAiRepository()
        val countingAiRepo = object : com.travelpilot.app.data.repository.AiRepository by delegate {
            override val isSampleMode: Boolean = false
            override suspend fun proposeDisruptionAlternatives(
                tripTitle: String,
                cityName: String,
                countryLabel: String,
                remainingBudgetKrw: Long,
                disruption: com.travelpilot.app.data.model.DetectedDisruption,
                affectedStops: List<com.travelpilot.app.data.local.ItineraryItemEntity>,
                nearbyTransit: List<com.travelpilot.app.data.model.LocalTransitStation>
            ): com.travelpilot.app.data.model.AiDisruptionProposal {
                proposalCalls++
                return delegate.proposeDisruptionAlternatives(
                    tripTitle, cityName, countryLabel, remainingBudgetKrw, disruption, affectedStops, nearbyTransit
                )
            }
        }

        val liveVm = com.travelpilot.app.ui.viewmodel.LiveRadarViewModel(
            telemetryRepository = com.travelpilot.app.data.repository.LiveTelemetryRepository(),
            aiRepository = countingAiRepo
        )
        val trip = com.travelpilot.app.data.local.TripEntity(
            id = 1L,
            title = "도쿄 테스트",
            destinationCity = "도쿄",
            country = "일본",
            latitude = 35.6762,
            longitude = 139.6503,
            startDate = "2027-11-20",
            endDate = "2027-11-23",
            totalDays = 4,
            totalBudgetKrw = 1_500_000L,
            isActive = true
        )
        liveVm.syncDashboardContext(trip, emptyList(), emptyList(), 0L)
        liveVm.setSimulationScenario(com.travelpilot.app.data.model.SimulationScenario.SEVERE_WEATHER)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(com.travelpilot.app.data.model.DisruptionType.SEVERE_WEATHER, liveVm.detectedDisruption.value.type)
        assertTrue(liveVm.aiProposalState.value is com.travelpilot.app.ui.state.UiState.Idle)
        assertEquals(0, proposalCalls)

        liveVm.regenerateDisruptionProposal()
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        kotlinx.coroutines.delay(100L)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, proposalCalls)
        assertTrue(liveVm.aiProposalState.value is com.travelpilot.app.ui.state.UiState.Success)
    }

    @Test
    fun `travelDatabase persists pixelWalkStamps cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.travelpilot.app.data.local.TravelDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = com.travelpilot.app.data.repository.TravelRepository(db.travelDao())
            repo.recordPixelWalkStamp("onsen_lantern", "onsen")
            repo.recordPixelWalkStamp("onsen_lantern", "onsen") // duplicate ignored
            repo.recordPixelWalkStamp("station_furin", "station")

            val stamps = db.travelDao().observeAllStamps().first()
            assertEquals(2, stamps.size)
            assertTrue(stamps.any { it.objectId == "onsen_lantern" })
            assertTrue(stamps.any { it.objectId == "station_furin" })
        } finally {
            db.close()
        }
    }
}
