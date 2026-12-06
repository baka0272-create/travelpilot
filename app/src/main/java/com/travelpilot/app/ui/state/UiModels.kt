package com.travelpilot.app.ui.state

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isSampleMode: Boolean = false
)

data class CityPreset(
    val cityKo: String,
    val countryKo: String,
    val latitude: Double,
    val longitude: Double,
    val bannerKey: String,
    val sampleCallsign: String
)

object TravelPresets {
    val cities = listOf(
        CityPreset("도쿄", "일본", 35.6762, 139.6503, "tokyo", "KAL703"),
        CityPreset("파리", "프랑스", 48.8566, 2.3522, "paris", "AFR267"),
        CityPreset("서울", "대한민국", 37.5665, 126.9780, "tokyo", "KAL081"),
        CityPreset("오사카", "일본", 34.6937, 135.5023, "tokyo", "AAR112"),
        CityPreset("방콕", "태국", 13.7563, 100.5018, "tokyo", "THA657"),
        CityPreset("런던", "영국", 51.5072, -0.1276, "paris", "BAW018"),
        CityPreset("뉴욕", "미국", 40.7128, -74.0060, "paris", "KAL081"),
        CityPreset("제주", "대한민국", 33.4996, 126.5312, "tokyo", "KAL1201")
    )

    val itineraryCategories = listOf("숙소", "관광지", "식당", "카페·바", "액티비티", "쇼핑", "교통", "항공")
    val budgetCategories = listOf("항공", "숙박", "식비", "관광", "교통", "쇼핑", "기타")
    val travelStyles = listOf("미식 & 로컬", "아트 & 박물관", "힐링 & 자연", "쇼핑 & 야경", "효율 알뜰")
}
