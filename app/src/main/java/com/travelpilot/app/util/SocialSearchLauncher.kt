package com.travelpilot.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun openGoogleMapsPlace(
    context: Context,
    city: String,
    placeName: String,
    latitude: Double? = null,
    longitude: Double? = null
) {
    val cleanPlace = placeName.trim()
    val cleanCity = city.trim()
    val queryText = when {
        cleanPlace.isNotBlank() && cleanCity.isNotBlank() && !cleanPlace.contains(cleanCity, ignoreCase = true) ->
            "$cleanPlace $cleanCity"
        cleanPlace.isNotBlank() -> cleanPlace
        cleanCity.isNotBlank() -> cleanCity
        else -> if (latitude != null && longitude != null) "$latitude,$longitude" else ""
    }
    val encoded = Uri.encode(queryText)
    val url = if (queryText.isNotBlank()) {
        "https://www.google.com/maps/search/?api=1&query=$encoded"
    } else if (latitude != null && longitude != null) {
        "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
    } else {
        return
    }
    openExternalUrl(context, url, "Google 지도를 열 수 없습니다.")
}

fun openInstagramPlaceSearch(context: Context, city: String, placeName: String) {
    val cleanPlace = placeName.trim()
    val cleanCity = city.trim()
    val query = if (cleanCity.isNotBlank() && !cleanPlace.contains(cleanCity, ignoreCase = true)) {
        listOf(cleanCity, cleanPlace).filter { it.isNotBlank() }.joinToString(" ")
    } else {
        cleanPlace.ifBlank { cleanCity }
    }
    val encoded = Uri.encode(query)
    val url = "https://www.instagram.com/explore/search/keyword/?q=$encoded"
    openExternalUrl(context, url, "Instagram 검색을 열 수 없습니다.")
}

fun openXPlaceSearch(context: Context, city: String, placeName: String) {
    val cleanPlace = placeName.trim()
    val cleanCity = city.trim()
    val query = if (cleanCity.isNotBlank() && !cleanPlace.contains(cleanCity, ignoreCase = true)) {
        listOf(cleanCity, cleanPlace).filter { it.isNotBlank() }.joinToString(" ")
    } else {
        cleanPlace.ifBlank { cleanCity }
    }
    val encoded = Uri.encode(query)
    val url = "https://x.com/search?q=$encoded&f=top"
    openExternalUrl(context, url, "X 검색을 열 수 없습니다.")
}

fun openWikipediaUrl(context: Context, pageUrl: String) {
    if (pageUrl.isBlank()) return
    openExternalUrl(context, pageUrl, "위키백과 페이지를 열 수 없습니다.")
}

fun openExternalWebUrl(context: Context, url: String) {
    if (url.isBlank()) return
    openExternalUrl(context, url, "웹 페이지를 열 수 없습니다.")
}

fun openGoogleMapsTransitDirections(
    context: Context,
    destinationQuery: String,
    latitude: Double? = null,
    longitude: Double? = null
) {
    val dest = if (destinationQuery.isNotBlank()) {
        Uri.encode(destinationQuery.trim())
    } else if (latitude != null && longitude != null) {
        "$latitude,$longitude"
    } else {
        return
    }
    val url = "https://www.google.com/maps/dir/?api=1&destination=$dest&travelmode=transit"
    openExternalUrl(context, url, "Google 지도 대중교통 길찾기를 열 수 없습니다.")
}

private fun openExternalUrl(context: Context, url: String, errorToast: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, errorToast, Toast.LENGTH_SHORT).show()
    }
}
