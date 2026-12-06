package com.travelpilot.app.ui.viewmodel

import com.travelpilot.app.base.FirestoreEmulatorTestBase
import com.travelpilot.app.data.model.PlaceKeyUtils
import com.travelpilot.app.data.model.PlaceTransitionType
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.LiveTelemetryRepository
import com.travelpilot.app.data.repository.PlaceRecommendationRepository
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.ui.state.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.shadows.ShadowLooper
import java.util.UUID

class PlaceAssociationViewModelTest : FirestoreEmulatorTestBase() {

    @Test
    fun placeKeyUtils_normalizesWhitespaceAndProducesDeterministicEdgeIds() {
        val k1 = PlaceKeyUtils.canonicalPlaceKey("아사쿠사 센소지")
        val k2 = PlaceKeyUtils.canonicalPlaceKey("  아사쿠사   센소지 ")
        assertEquals(k1, k2)
        assertTrue(k1.startsWith("pl_"))

        val edgeA = PlaceKeyUtils.canonicalEdgeId("도쿄", PlaceTransitionType.NEXT_VISIT, k1, "pl_skytree")
        val edgeB = PlaceKeyUtils.canonicalEdgeId("도쿄", PlaceTransitionType.NEXT_VISIT, "pl_skytree", k1)
        assertNotEquals(edgeA, edgeB)
        assertTrue(edgeA.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
    }

    @Test
    fun explorePlaceAssociations_recordsCoSearchPairsAndDefersManualAiTipToCache() = runBlocking {
        signInTestUser("cuj_tester@test.com")
        val repo = PlaceRecommendationRepository(firestore, auth)

        var expandCalls = 0
        val delegate = PlaceholderAiRepository()
        val countingAiRepo = object : AiRepository by delegate {
            override val isSampleMode: Boolean = false
            override suspend fun expandPlaceAssociations(
                city: String,
                anchorPlace: String,
                relatedPlaces: List<String>
            ): Result<String> {
                expandCalls++
                return Result.success("AI 동선 팁: $anchorPlace → ${relatedPlaces.firstOrNull().orEmpty()}")
            }
        }

        val vm = LiveRadarViewModel(
            telemetryRepository = LiveTelemetryRepository(),
            aiRepository = countingAiRepo,
            placeRecommendationRepository = repo
        )

        val suffix = UUID.randomUUID().toString().take(6)
        val firstPlace = "메이지신궁_$suffix"
        val secondPlace = "오모테산도_$suffix"

        // Record a real NEXT_VISIT transition first
        vm.recordNextVisitTransition(
            city = "도쿄",
            fromPlaceName = firstPlace,
            toPlaceName = "다케시타 거리_$suffix",
            toCategory = "쇼핑",
            toDistrict = "시부야구",
            toSummary = "도보 이동 코스",
            toLatitude = 35.6716,
            toLongitude = 139.7031
        )
        delay(250)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        // Search first place, then search second place -> triggers CO_SEARCHED edge pairing
        vm.explorePlaceAssociations(city = "도쿄", placeName = firstPlace, openSheet = true)
        delay(250)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        val firstBundle = (vm.associationSheetState.value as? UiState.Success)?.data
        assertTrue("Expected bundle for $firstPlace", firstBundle != null)
        assertTrue(firstBundle!!.nextVisitedPlaces.any { it.name == "다케시타 거리_$suffix" && it.count >= 1L })
        assertEquals(0, expandCalls) // ZERO AI calls on search or open!

        vm.explorePlaceAssociations(city = "도쿄", placeName = secondPlace, openSheet = true)
        delay(350)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        // Verify reverse co-search lookup from secondPlace finds firstPlace
        val edges = repo.getCommunityEdgesForPlace(secondPlace).getOrThrow()
        assertTrue(
            "Expected CO_SEARCHED link back to $firstPlace",
            edges.any {
                it.toPlaceName == firstPlace &&
                    it.transitionType == PlaceTransitionType.CO_SEARCHED.wireValue
            }
        )

        // Manual AI expand called once, then hits cache on repeat
        val secondBundle = (vm.associationSheetState.value as? UiState.Success)?.data!!
        vm.requestManualAiChainTip(secondBundle)
        delay(150)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, expandCalls)
        assertTrue(vm.manualAiChainTipState.value is UiState.Success)

        vm.requestManualAiChainTip(secondBundle)
        delay(50)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, expandCalls)
    }
}
