package com.travelpilot.app.data.repository

import com.travelpilot.app.base.FirestoreEmulatorTestBase
import com.travelpilot.app.data.model.PlaceKeyUtils
import com.travelpilot.app.data.model.PlaceTransitionType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class PlaceRecommendationRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun recordNextVisitTransition_authenticatedUsers_incrementsSharedEdgeAndLogsPrivateVisit() = runBlocking {
        val uniqueSuffix = UUID.randomUUID().toString().take(8)
        val anchorPlace = "센소지_$uniqueSuffix"
        val nextPlace = "도쿄 스카이트리_$uniqueSuffix"

        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PlaceRecommendationRepository(firestore, auth)

        val firstResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.recordNextVisitTransition(
                city = "도쿄",
                fromPlaceName = anchorPlace,
                toPlaceName = nextPlace,
                toCategory = "관광지",
                toDistrict = "스미다구",
                toSummary = "전망대 야경 코스",
                toLatitude = 35.7101,
                toLongitude = 139.8107
            )
        }
        assertTrue(
            "Alice transition write failed: ${firstResult.exceptionOrNull()}",
            firstResult.isSuccess
        )
        val edgeId = firstResult.getOrThrow()
        assertTrue(edgeId.isNotEmpty())

        // Second traveler increments the same edge to count = 2
        signInTestUser(BOB_EMAIL)
        val bobRepo = PlaceRecommendationRepository(firestore, auth)
        val secondResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.recordNextVisitTransition(
                city = "도쿄",
                fromPlaceName = anchorPlace,
                toPlaceName = nextPlace,
                toCategory = "관광지",
                toDistrict = "스미다구",
                toSummary = "전망대 야경 코스",
                toLatitude = 35.7101,
                toLongitude = 139.8107
            )
        }
        assertTrue("Bob transition increment should succeed", secondResult.isSuccess)

        val edges = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getCommunityEdgesForPlace(anchorPlace).getOrThrow()
        }
        val targetEdge = edges.firstOrNull { it.toPlaceName == nextPlace }
        assertTrue("Expected shared edge to appear in query", targetEdge != null)
        assertEquals(2L, targetEdge!!.count)
        assertEquals(PlaceTransitionType.NEXT_VISIT.wireValue, targetEdge.transitionType)

        // Verify realtime Flow emission returns the edge too
        val streamed = withTimeout(FLOW_TIMEOUT_MS) {
            bobRepo.observeCommunityEdgesForPlace(anchorPlace).first { list ->
                list.any { it.toPlaceName == nextPlace && it.count >= 2L }
            }
        }
        assertTrue(streamed.any { it.id == edgeId })
        assertTrue(aliceUid.isNotEmpty())
    }

    @Test
    fun recordCoSearchPair_writesBidirectionalEdgesReadableByAnotherUser() = runBlocking {
        val uniqueSuffix = UUID.randomUUID().toString().take(8)
        val anchor = "도톤보리_$uniqueSuffix"
        val sibling = "구로몬 시장_$uniqueSuffix"

        signInTestUser(ALICE_EMAIL)
        val aliceRepo = PlaceRecommendationRepository(firestore, auth)

        val coResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.recordCoSearchPair(
                city = "오사카",
                anchorPlaceName = anchor,
                searchedPlaceName = sibling,
                searchedCategory = "식당",
                searchedDistrict = "주오구",
                searchedSummary = "오사카 대표 먹거리 시장",
                searchedLatitude = 34.6654,
                searchedLongitude = 135.5064
            )
        }
        assertTrue("Co-search write should succeed", coResult.isSuccess)

        signInTestUser(BOB_EMAIL)
        val bobRepo = PlaceRecommendationRepository(firestore, auth)
        val bundle = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.fetchPlaceAssociationBundle(
                city = "오사카",
                placeName = anchor,
                anchorCategory = "관광지",
                cityLatitude = 34.6937,
                cityLongitude = 135.5023
            ).getOrThrow()
        }
        assertTrue(
            "Bob should see Alice's co-searched recommendation",
            bundle.coSearchedPlaces.any { it.name == sibling && it.count >= 1L }
        )

        // Reverse lookup from sibling should also discover anchor
        val reverseEdges = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getCommunityEdgesForPlace(sibling).getOrThrow()
        }
        assertTrue(
            reverseEdges.any {
                it.toPlaceKey == PlaceKeyUtils.canonicalPlaceKey(anchor) &&
                    it.transitionType == PlaceTransitionType.CO_SEARCHED.wireValue
            }
        )
    }

    @Test
    fun getCommunityEdges_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = PlaceRecommendationRepository(firestore, auth)

        val res = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.getCommunityEdgesForPlace("센소지")
        }
        assertTrue("Unauthenticated read must fail", res.isFailure)
        val ex = res.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, ex?.code)
    }

    @Test
    fun observeCommunityEdges_unauthenticatedUser_flowCancelsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = PlaceRecommendationRepository(firestore, auth)

        var caught: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeCommunityEdgesForPlace("센소지").first()
            }
        } catch (t: Throwable) {
            caught = t
        }
        val firestoreException = checkNotNull(caught?.unwrapFirestoreException()) {
            "Expected nested FirebaseFirestoreException, got $caught"
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_travel@test.com"
        const val BOB_EMAIL = "bob_travel@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
