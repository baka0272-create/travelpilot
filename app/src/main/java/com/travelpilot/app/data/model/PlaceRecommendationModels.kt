package com.travelpilot.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Locale

enum class PlaceTransitionType(val wireValue: String, val koreanTitle: String) {
    NEXT_VISIT("NEXT_VISIT", "이곳 다녀간 사람이 이어서 간 곳"),
    CO_SEARCHED("CO_SEARCHED", "이 장소를 검색한 사람이 함께 검색한 곳")
}

enum class RecommendationOrigin {
    FIRESTORE_COMMUNITY,
    NEARBY_OPENDATA,
    AI_MANUAL
}

@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PlaceTransitionEdge(
    @DocumentId val id: String = "",
    val city: String = "",
    val transitionType: String = PlaceTransitionType.NEXT_VISIT.wireValue,
    val fromPlaceKey: String = "",
    val fromPlaceName: String = "",
    val toPlaceKey: String = "",
    val toPlaceName: String = "",
    val toCategory: String = "관광지",
    val toDistrict: String = "",
    val toSummary: String = "",
    val toLatitude: Double = 0.0,
    val toLongitude: Double = 0.0,
    val count: Long = 1L,
    val isPublic: Boolean = true,
    val lastContributorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AssociatedPlaceRecommendation(
    val id: String,
    val name: String,
    val category: String,
    val district: String,
    val summary: String,
    val latitude: Double,
    val longitude: Double,
    val count: Long,
    val relationType: PlaceTransitionType,
    val origin: RecommendationOrigin,
    val reasonLabel: String,
    val estimatedCostKrw: Long = 20_000L
)

data class PlaceAssociationBundle(
    val anchorPlaceName: String,
    val anchorCategory: String,
    val city: String,
    val nextVisitedPlaces: List<AssociatedPlaceRecommendation> = emptyList(),
    val coSearchedPlaces: List<AssociatedPlaceRecommendation> = emptyList(),
    val aiChainedCourseTip: String? = null,
    val isAiBusy: Boolean = false
)

object PlaceKeyUtils {
    private val parensRegex = Regex("""\s*\([^)]*\)""")
    private val stripPunctuationRegex = Regex("""[\s·・\-_.,/\\'"!?:;]+""")

    fun normalizeDisplayName(rawName: String): String =
        rawName.trim()
            .replace(parensRegex, "")
            .trim()
            .ifBlank { rawName.trim() }

    fun canonicalPlaceKey(rawName: String): String {
        val base = normalizeDisplayName(rawName)
            .lowercase(Locale.ROOT)
            .replace(stripPunctuationRegex, "")
            .ifBlank { "place" }
        val digest = sha256Hex(base).take(20)
        return "pl_$digest"
    }

    fun canonicalCityKey(city: String): String {
        val clean = city.trim().lowercase(Locale.ROOT).replace(stripPunctuationRegex, "")
            .ifBlank { "city" }
        return "ct_${sha256Hex(clean).take(10)}"
    }

    fun canonicalEdgeId(
        city: String,
        type: PlaceTransitionType,
        fromKey: String,
        toKey: String
    ): String {
        val raw = "${canonicalCityKey(city)}|${type.wireValue}|$fromKey|$toKey"
        return "ed_${sha256Hex(raw).take(36)}"
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
