package com.travelpilot.app.data.repository

import android.content.Context
import com.travelpilot.app.R
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.model.AssociatedPlaceRecommendation
import com.travelpilot.app.data.model.PlaceAssociationBundle
import com.travelpilot.app.data.model.PlaceKeyUtils
import com.travelpilot.app.data.model.PlaceTransitionEdge
import com.travelpilot.app.data.model.PlaceTransitionType
import com.travelpilot.app.data.model.RecommendationOrigin
import com.travelpilot.app.util.OperationType
import com.travelpilot.app.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class PlaceRecommendationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val openPlacesRepository: OpenPlacesRepository? = null
) {
    constructor(
        context: Context,
        openPlacesRepository: OpenPlacesRepository? = null
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        openPlacesRepository = openPlacesRepository
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google 로그인 후 이용할 수 있습니다.")

    suspend fun syncUserProfile(displayName: String?): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = displayName?.trim()?.take(80).orEmpty().ifBlank { "여행자" }
        val docRef = db.collection("users").document(uid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        docRef,
                        mapOf(
                            "displayName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordNextVisitTransition(
        city: String,
        fromPlaceName: String,
        toPlaceName: String,
        toCategory: String,
        toDistrict: String,
        toSummary: String,
        toLatitude: Double,
        toLongitude: Double
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanCity = city.trim().take(60).ifBlank { "도쿄" }
        val cleanFrom = PlaceKeyUtils.normalizeDisplayName(fromPlaceName).take(100)
        val cleanTo = PlaceKeyUtils.normalizeDisplayName(toPlaceName).take(100)
        val fromKey = PlaceKeyUtils.canonicalPlaceKey(cleanFrom)
        val toKey = PlaceKeyUtils.canonicalPlaceKey(cleanTo)
        if (cleanFrom.isBlank() || cleanTo.isBlank() || fromKey == toKey) {
            return Result.failure(IllegalArgumentException("출발 장소와 다음 장소가 같거나 비어 있습니다."))
        }

        val edgeId = PlaceKeyUtils.canonicalEdgeId(
            city = cleanCity,
            type = PlaceTransitionType.NEXT_VISIT,
            fromKey = fromKey,
            toKey = toKey
        )
        val edgeRef = db.collection("place_transitions").document(edgeId)
        val logId = "vl_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        val logRef = db.collection("users").document(uid).collection("visit_logs").document(logId)

        val safeCategory = toCategory.trim().take(30).ifBlank { "관광지" }
        val safeDistrict = toDistrict.trim().take(60)
        val safeSummary = toSummary.trim().take(240)
        val safeLat = toLatitude.coerceIn(-90.0, 90.0)
        val safeLon = toLongitude.coerceIn(-180.0, 180.0)

        return try {
            upsertTransitionEdge(
                edgeRef = edgeRef,
                uid = uid,
                city = cleanCity,
                type = PlaceTransitionType.NEXT_VISIT,
                fromKey = fromKey,
                fromName = cleanFrom,
                toKey = toKey,
                toName = cleanTo,
                toCategory = safeCategory,
                toDistrict = safeDistrict,
                toSummary = safeSummary,
                toLatitude = safeLat,
                toLongitude = safeLon
            )

            logRef.set(
                mapOf(
                    "userId" to uid,
                    "city" to cleanCity,
                    "fromPlaceKey" to fromKey,
                    "fromPlaceName" to cleanFrom,
                    "toPlaceKey" to toKey,
                    "toPlaceName" to cleanTo,
                    "category" to safeCategory,
                    "latitude" to safeLat,
                    "longitude" to safeLon,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(edgeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, edgeRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordCoSearchPair(
        city: String,
        anchorPlaceName: String,
        searchedPlaceName: String,
        searchedCategory: String,
        searchedDistrict: String,
        searchedSummary: String,
        searchedLatitude: Double,
        searchedLongitude: Double,
        anchorCategory: String = "관광지",
        anchorDistrict: String = "",
        anchorSummary: String = "",
        anchorLatitude: Double = searchedLatitude,
        anchorLongitude: Double = searchedLongitude
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanCity = city.trim().take(60).ifBlank { "도쿄" }
        val cleanAnchor = PlaceKeyUtils.normalizeDisplayName(anchorPlaceName).take(100)
        val cleanSearched = PlaceKeyUtils.normalizeDisplayName(searchedPlaceName).take(100)
        val anchorKey = PlaceKeyUtils.canonicalPlaceKey(cleanAnchor)
        val searchedKey = PlaceKeyUtils.canonicalPlaceKey(cleanSearched)
        if (cleanAnchor.isBlank() || cleanSearched.isBlank() || anchorKey == searchedKey) {
            return Result.failure(IllegalArgumentException("검색 페어링 대상 장소가 유효하지 않습니다."))
        }

        val forwardEdgeId = PlaceKeyUtils.canonicalEdgeId(
            city = cleanCity,
            type = PlaceTransitionType.CO_SEARCHED,
            fromKey = anchorKey,
            toKey = searchedKey
        )
        val reverseEdgeId = PlaceKeyUtils.canonicalEdgeId(
            city = cleanCity,
            type = PlaceTransitionType.CO_SEARCHED,
            fromKey = searchedKey,
            toKey = anchorKey
        )
        val logId = "sl_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        val logRef = db.collection("users").document(uid).collection("search_logs").document(logId)

        return try {
            upsertTransitionEdge(
                edgeRef = db.collection("place_transitions").document(forwardEdgeId),
                uid = uid,
                city = cleanCity,
                type = PlaceTransitionType.CO_SEARCHED,
                fromKey = anchorKey,
                fromName = cleanAnchor,
                toKey = searchedKey,
                toName = cleanSearched,
                toCategory = searchedCategory.trim().take(30).ifBlank { "관광지" },
                toDistrict = searchedDistrict.trim().take(60),
                toSummary = searchedSummary.trim().take(240),
                toLatitude = searchedLatitude.coerceIn(-90.0, 90.0),
                toLongitude = searchedLongitude.coerceIn(-180.0, 180.0)
            )
            upsertTransitionEdge(
                edgeRef = db.collection("place_transitions").document(reverseEdgeId),
                uid = uid,
                city = cleanCity,
                type = PlaceTransitionType.CO_SEARCHED,
                fromKey = searchedKey,
                fromName = cleanSearched,
                toKey = anchorKey,
                toName = cleanAnchor,
                toCategory = anchorCategory.trim().take(30).ifBlank { "관광지" },
                toDistrict = anchorDistrict.trim().take(60),
                toSummary = anchorSummary.trim().take(240),
                toLatitude = anchorLatitude.coerceIn(-90.0, 90.0),
                toLongitude = anchorLongitude.coerceIn(-180.0, 180.0)
            )

            logRef.set(
                mapOf(
                    "userId" to uid,
                    "city" to cleanCity,
                    "anchorPlaceKey" to anchorKey,
                    "anchorPlaceName" to cleanAnchor,
                    "searchedPlaceKey" to searchedKey,
                    "searchedPlaceName" to cleanSearched,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(forwardEdgeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "place_transitions/$forwardEdgeId")
            Result.failure(e)
        }
    }

    private suspend fun upsertTransitionEdge(
        edgeRef: com.google.firebase.firestore.DocumentReference,
        uid: String,
        city: String,
        type: PlaceTransitionType,
        fromKey: String,
        fromName: String,
        toKey: String,
        toName: String,
        toCategory: String,
        toDistrict: String,
        toSummary: String,
        toLatitude: Double,
        toLongitude: Double
    ) {
        db.runTransaction { tx ->
            val snap = tx.get(edgeRef)
            if (!snap.exists()) {
                val payload = mapOf(
                    "city" to city,
                    "transitionType" to type.wireValue,
                    "fromPlaceKey" to fromKey,
                    "fromPlaceName" to fromName,
                    "toPlaceKey" to toKey,
                    "toPlaceName" to toName,
                    "toCategory" to toCategory,
                    "toDistrict" to toDistrict,
                    "toSummary" to toSummary,
                    "toLatitude" to toLatitude,
                    "toLongitude" to toLongitude,
                    "count" to 1L,
                    "isPublic" to true,
                    "lastContributorUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(edgeRef, payload)
            } else {
                val currentCount = snap.getLong("count") ?: 1L
                val existingSummary = snap.getString("toSummary").orEmpty()
                val existingDistrict = snap.getString("toDistrict").orEmpty()
                val resolvedSummary = toSummary.ifBlank { existingSummary }
                val resolvedDistrict = toDistrict.ifBlank { existingDistrict }
                tx.update(
                    edgeRef,
                    mapOf(
                        "count" to (currentCount + 1L),
                        "lastContributorUid" to uid,
                        "toCategory" to toCategory,
                        "toDistrict" to resolvedDistrict,
                        "toSummary" to resolvedSummary,
                        "toLatitude" to toLatitude,
                        "toLongitude" to toLongitude,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun getCommunityEdgesForPlace(placeName: String): Result<List<PlaceTransitionEdge>> {
        val cleanName = PlaceKeyUtils.normalizeDisplayName(placeName)
        if (cleanName.isBlank()) return Result.success(emptyList())
        val anchorKey = PlaceKeyUtils.canonicalPlaceKey(cleanName)
        val collectionPath = "place_transitions"
        return try {
            val snapshot = db.collection(collectionPath)
                .whereEqualTo("isPublic", true)
                .whereEqualTo("fromPlaceKey", anchorKey)
                .limit(40)
                .get()
                .await()
            val edges = snapshot.toObjects(
                PlaceTransitionEdge::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.count }
            Result.success(edges)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collectionPath)
            Result.failure(e)
        }
    }

    fun observeCommunityEdgesForPlace(placeName: String): Flow<List<PlaceTransitionEdge>> {
        val anchorKey = PlaceKeyUtils.canonicalPlaceKey(placeName)
        val collectionPath = "place_transitions"
        return db.collection(collectionPath)
            .whereEqualTo("isPublic", true)
            .whereEqualTo("fromPlaceKey", anchorKey)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PlaceTransitionEdge::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.count }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                }
                throw error
            }
    }

    suspend fun fetchPlaceAssociationBundle(
        city: String,
        placeName: String,
        anchorCategory: String,
        cityLatitude: Double,
        cityLongitude: Double,
        anchorLatitude: Double? = null,
        anchorLongitude: Double? = null,
        knownPlaces: List<DiscoveredPlace> = emptyList(),
        existingItinerary: List<ItineraryItemEntity> = emptyList()
    ): Result<PlaceAssociationBundle> {
        val cleanName = PlaceKeyUtils.normalizeDisplayName(placeName).ifBlank { placeName.trim() }
        val anchorKey = PlaceKeyUtils.canonicalPlaceKey(cleanName)

        // When running unauthenticated in dev mode, skip Firestore query cleanly and populate nearby OpenData spots
        val edges = if (auth.currentUser == null) {
            emptyList()
        } else {
            getCommunityEdgesForPlace(cleanName).getOrElse { emptyList() }
        }

        val communityNext = edges
            .filter { it.transitionType == PlaceTransitionType.NEXT_VISIT.wireValue }
            .sortedByDescending { it.count }
            .map { edge ->
                AssociatedPlaceRecommendation(
                    id = edge.id,
                    name = edge.toPlaceName,
                    category = edge.toCategory,
                    district = edge.toDistrict,
                    summary = edge.toSummary.ifBlank { "${edge.city} 여행자들이 다음 코스로 이동한 스팟" },
                    latitude = edge.toLatitude,
                    longitude = edge.toLongitude,
                    count = edge.count,
                    relationType = PlaceTransitionType.NEXT_VISIT,
                    origin = RecommendationOrigin.FIRESTORE_COMMUNITY,
                    reasonLabel = "${edge.count}명이 이어서 방문"
                )
            }

        val communityCoSearch = edges
            .filter { it.transitionType == PlaceTransitionType.CO_SEARCHED.wireValue }
            .sortedByDescending { it.count }
            .map { edge ->
                AssociatedPlaceRecommendation(
                    id = edge.id,
                    name = edge.toPlaceName,
                    category = edge.toCategory,
                    district = edge.toDistrict,
                    summary = edge.toSummary.ifBlank { "'$cleanName' 조회자가 함께 검색한 인기 장소" },
                    latitude = edge.toLatitude,
                    longitude = edge.toLongitude,
                    count = edge.count,
                    relationType = PlaceTransitionType.CO_SEARCHED,
                    origin = RecommendationOrigin.FIRESTORE_COMMUNITY,
                    reasonLabel = "${edge.count}명이 함께 검색"
                )
            }

        // Enrich sparse slots with verified OpenPlaces coordinates nearby (never fabricates fake user counts)
        val needFallbackNext = communityNext.size < 4
        val needFallbackCo = communityCoSearch.size < 4
        val fallbackPool = if (needFallbackNext || needFallbackCo) {
            buildNearbyOpenDataCandidates(
                city = city,
                anchorName = cleanName,
                anchorKey = anchorKey,
                cityLat = cityLatitude,
                cityLon = cityLongitude,
                anchorLat = anchorLatitude,
                anchorLon = anchorLongitude,
                knownPlaces = knownPlaces,
                existingItinerary = existingItinerary
            )
        } else {
            emptyList()
        }

        val existingNextKeys = communityNext.map { PlaceKeyUtils.canonicalPlaceKey(it.name) }.toMutableSet()
        val enrichedNext = communityNext + fallbackPool
            .filter { PlaceKeyUtils.canonicalPlaceKey(it.place.name) !in existingNextKeys }
            .filter { it.place.category in listOf("관광지", "식당", "카페·바", "액티비티") }
            .take((4 - communityNext.size).coerceAtLeast(0))
            .map { candidate ->
                AssociatedPlaceRecommendation(
                    id = "open_next_${candidate.place.id}",
                    name = candidate.place.name,
                    category = candidate.place.category,
                    district = candidate.place.districtLabel,
                    summary = candidate.place.summary,
                    latitude = candidate.place.latitude,
                    longitude = candidate.place.longitude,
                    count = 0L,
                    relationType = PlaceTransitionType.NEXT_VISIT,
                    origin = RecommendationOrigin.NEARBY_OPENDATA,
                    reasonLabel = "주변 동선 추천 · ${candidate.distanceLabel}",
                    estimatedCostKrw = candidate.place.estimatedCostKrw
                )
            }

        val existingCoKeys = communityCoSearch.map { PlaceKeyUtils.canonicalPlaceKey(it.name) }.toMutableSet()
        val enrichedCoSearch = communityCoSearch + fallbackPool
            .filter { PlaceKeyUtils.canonicalPlaceKey(it.place.name) !in existingCoKeys }
            .sortedByDescending { it.place.prominenceScore }
            .take((4 - communityCoSearch.size).coerceAtLeast(0))
            .map { candidate ->
                AssociatedPlaceRecommendation(
                    id = "open_co_${candidate.place.id}",
                    name = candidate.place.name,
                    category = candidate.place.category,
                    district = candidate.place.districtLabel,
                    summary = candidate.place.summary,
                    latitude = candidate.place.latitude,
                    longitude = candidate.place.longitude,
                    count = 0L,
                    relationType = PlaceTransitionType.CO_SEARCHED,
                    origin = RecommendationOrigin.NEARBY_OPENDATA,
                    reasonLabel = "주변 연관 스팟 · ${candidate.place.category}",
                    estimatedCostKrw = candidate.place.estimatedCostKrw
                )
            }

        return Result.success(
            PlaceAssociationBundle(
                anchorPlaceName = cleanName,
                anchorCategory = anchorCategory,
                city = city,
                nextVisitedPlaces = enrichedNext,
                coSearchedPlaces = enrichedCoSearch
            )
        )
    }

    private data class ScoredCandidate(
        val place: DiscoveredPlace,
        val distanceMeters: Int
    ) {
        val distanceLabel: String
            get() = if (distanceMeters < 1000) "${distanceMeters}m" else String.format("%.1fkm", distanceMeters / 1000.0)
    }

    private suspend fun buildNearbyOpenDataCandidates(
        city: String,
        anchorName: String,
        anchorKey: String,
        cityLat: Double,
        cityLon: Double,
        anchorLat: Double?,
        anchorLon: Double?,
        knownPlaces: List<DiscoveredPlace>,
        existingItinerary: List<ItineraryItemEntity>
    ): List<ScoredCandidate> {
        val resolvedCoords = if (anchorLat != null && anchorLon != null) {
            anchorLat to anchorLon
        } else {
            openPlacesRepository?.verifySpotCoordinates(city, anchorName) ?: (cityLat to cityLon)
        }
        val (baseLat, baseLon) = resolvedCoords

        val fetchedNear = if (knownPlaces.size < 6 && openPlacesRepository != null) {
            openPlacesRepository.fetchOpenPlacesNear(city, baseLat, baseLon).getOrElse { emptyList() }
        } else {
            emptyList()
        }

        val itineraryAsPlaces = existingItinerary.map { stop ->
            DiscoveredPlace(
                id = "stop_${stop.id}",
                name = stop.placeName,
                category = stop.category,
                summary = stop.notes.ifBlank { stop.title },
                latitude = stop.latitude,
                longitude = stop.longitude,
                sourceLabel = "내 일정",
                estimatedCostKrw = stop.estimatedCostKrw,
                districtLabel = city,
                prominenceScore = 60
            )
        }

        val merged = (knownPlaces + fetchedNear + itineraryAsPlaces)
            .distinctBy { PlaceKeyUtils.canonicalPlaceKey(it.name) }
            .filter {
                val candidateKey = PlaceKeyUtils.canonicalPlaceKey(it.name)
                candidateKey != anchorKey &&
                    !it.name.equals(anchorName, ignoreCase = true)
            }

        return merged.map { place ->
            val dist = haversineMeters(baseLat, baseLon, place.latitude, place.longitude)
            ScoredCandidate(place = place, distanceMeters = dist.coerceAtLeast(120))
        }.sortedWith(compareBy<ScoredCandidate> { it.distanceMeters }.thenByDescending { it.place.prominenceScore })
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadius * c).roundToInt()
    }

    suspend fun syncEtiquetteRoomProgress(
        roomId: String,
        passedScenarioIds: List<String>,
        mannerScore: Int,
        badgeUnlocked: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanRoomId = roomId.trim().take(40)
        if (cleanRoomId.isBlank()) {
            return Result.failure(IllegalArgumentException("roomId가 비어 있습니다."))
        }
        val docRef = db.collection("users")
            .document(uid)
            .collection("etiquette_progress")
            .document(cleanRoomId)

        return try {
            val payload = mapOf(
                "userId" to uid,
                "roomId" to cleanRoomId,
                "passedScenarioIds" to passedScenarioIds.distinct().take(10),
                "mannerScore" to mannerScore.coerceIn(0, 200),
                "badgeUnlocked" to badgeUnlocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchEtiquetteProgressFromCloud(): Result<Map<String, List<String>>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val colRef = db.collection("users").document(uid).collection("etiquette_progress")
        return try {
            val snap = colRef.get().await()
            val mapped = snap.documents.associate { doc ->
                val roomId = doc.getString("roomId") ?: doc.id
                val passed = (doc.get("passedScenarioIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                roomId to passed
            }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colRef.path)
            Result.failure(e)
        }
    }
}
