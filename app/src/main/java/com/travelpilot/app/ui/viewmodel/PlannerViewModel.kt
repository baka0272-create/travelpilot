package com.travelpilot.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.travelpilot.app.data.local.BudgetExpenseEntity
import com.travelpilot.app.data.local.CommunityCommentEntity
import com.travelpilot.app.data.local.CommunityPostEntity
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import com.travelpilot.app.data.repository.AiCompleteTripDraft
import com.travelpilot.app.data.repository.GeneratedStopDraft
import com.travelpilot.app.data.repository.TravelRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(
    private val repository: TravelRepository
) : ViewModel() {

    val allTrips: StateFlow<List<TripEntity>> = repository.allTrips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeTrip: StateFlow<TripEntity?> = repository.activeTrip
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val itineraryItems: StateFlow<List<ItineraryItemEntity>> = activeTrip
        .flatMapLatest { trip ->
            if (trip == null) flowOf(emptyList()) else repository.observeItinerary(trip.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val expenses: StateFlow<List<BudgetExpenseEntity>> = activeTrip
        .flatMapLatest { trip ->
            if (trip == null) flowOf(emptyList()) else repository.observeExpenses(trip.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val watchedFlights: StateFlow<List<WatchedFlightEntity>> = activeTrip
        .flatMapLatest { trip ->
            if (trip == null) flowOf(emptyList()) else repository.observeWatchedFlights(trip.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communityPosts: StateFlow<List<CommunityPostEntity>> = repository.communityPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communityCommentsByPost: StateFlow<Map<Long, List<CommunityCommentEntity>>> =
        repository.communityComments
            .map { list -> list.groupBy { it.postId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private val _selectedDayFilter = MutableStateFlow<Int?>(null)
    val selectedDayFilter: StateFlow<Int?> = _selectedDayFilter.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureStarterTripIfEmpty()
            repository.ensureStarterCommunityIfEmpty()
        }
    }

    fun selectDayFilter(day: Int?) {
        _selectedDayFilter.value = day
    }

    fun selectTrip(tripId: Long) {
        viewModelScope.launch {
            _selectedDayFilter.value = null
            repository.selectActiveTrip(tripId)
        }
    }

    fun applyCompleteTripDraft(
        draft: AiCompleteTripDraft,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _selectedDayFilter.value = null
            val tripEntity = TripEntity(
                title = draft.title,
                destinationCity = draft.destinationCity,
                country = draft.country,
                latitude = draft.latitude,
                longitude = draft.longitude,
                startDate = draft.startDate,
                endDate = draft.endDate,
                totalDays = draft.totalDays,
                totalBudgetKrw = draft.totalBudgetKrw,
                bannerKey = draft.bannerKey,
                notes = draft.notes,
                isActive = true
            )
            val stopEntities = draft.stops.mapIndexed { index, stop ->
                ItineraryItemEntity(
                    tripId = 0L,
                    dayNumber = stop.dayNumber.coerceIn(1, draft.totalDays.coerceAtLeast(1)),
                    timeSlot = stop.timeSlot,
                    title = stop.title,
                    placeName = stop.placeName,
                    category = stop.category,
                    latitude = stop.latitude,
                    longitude = stop.longitude,
                    estimatedCostKrw = stop.estimatedCostKrw,
                    notes = stop.notes,
                    sortOrder = index + 1
                )
            }
            val expenseEntities = draft.initialExpenses.map { exp ->
                BudgetExpenseEntity(
                    tripId = 0L,
                    title = exp.title,
                    category = exp.category,
                    amountKrw = exp.amountKrw,
                    dayNumber = exp.dayNumber.coerceAtLeast(1),
                    note = exp.note
                )
            }
            val watchedFlight = if (draft.flightCallsign.isNotBlank()) {
                WatchedFlightEntity(
                    tripId = 0L,
                    callsign = draft.flightCallsign,
                    routeLabel = draft.flightRouteLabel
                )
            } else {
                null
            }
            repository.createCompleteTrip(
                trip = tripEntity,
                stops = stopEntities,
                expenses = expenseEntities,
                watchedFlight = watchedFlight
            )
            onCreated()
        }
    }

    fun createTrip(
        title: String,
        city: String,
        country: String,
        latitude: Double,
        longitude: Double,
        startDate: String,
        endDate: String,
        totalDays: Int,
        totalBudgetKrw: Long,
        bannerKey: String,
        notes: String
    ) {
        viewModelScope.launch {
            _selectedDayFilter.value = null
            repository.createTrip(
                TripEntity(
                    title = title.trim(),
                    destinationCity = city.trim(),
                    country = country.trim(),
                    latitude = latitude,
                    longitude = longitude,
                    startDate = startDate.trim(),
                    endDate = endDate.trim(),
                    totalDays = totalDays.coerceIn(1, 30),
                    totalBudgetKrw = totalBudgetKrw.coerceAtLeast(0L),
                    bannerKey = bannerKey,
                    notes = notes.trim(),
                    isActive = true
                )
            )
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            val remaining = allTrips.value.firstOrNull { it.id != tripId }
            if (remaining != null) {
                repository.selectActiveTrip(remaining.id)
            }
        }
    }

    fun addItineraryItem(
        dayNumber: Int,
        timeSlot: String,
        title: String,
        placeName: String,
        category: String,
        latitude: Double,
        longitude: Double,
        estimatedCostKrw: Long,
        notes: String
    ) {
        val trip = activeTrip.value ?: return
        viewModelScope.launch {
            repository.addItineraryItem(
                ItineraryItemEntity(
                    tripId = trip.id,
                    dayNumber = dayNumber.coerceIn(1, trip.totalDays.coerceAtLeast(1)),
                    timeSlot = timeSlot.trim(),
                    title = title.trim(),
                    placeName = placeName.trim(),
                    category = category,
                    latitude = latitude,
                    longitude = longitude,
                    estimatedCostKrw = estimatedCostKrw.coerceAtLeast(0L),
                    notes = notes.trim(),
                    sortOrder = itineraryItems.value.size + 1
                )
            )
        }
    }

    fun applyDisruptionProposal(
        proposal: com.travelpilot.app.data.model.AiDisruptionProposal,
        onApplied: () -> Unit = {}
    ) {
        val trip = activeTrip.value ?: return
        val existingById = itineraryItems.value.associateBy { it.id }
        viewModelScope.launch {
            val toUpdate = mutableListOf<ItineraryItemEntity>()
            val toInsert = mutableListOf<ItineraryItemEntity>()
            var nextSortOrder = (itineraryItems.value.maxOfOrNull { it.sortOrder } ?: 0) + 1

            proposal.replacementStops.forEach { replacement ->
                val target = replacement.targetOriginalStopId?.let { existingById[it] }
                if (target != null) {
                    toUpdate.add(
                        target.copy(
                            dayNumber = replacement.dayNumber.coerceIn(1, trip.totalDays.coerceAtLeast(1)),
                            timeSlot = replacement.timeSlot,
                            title = replacement.title,
                            placeName = replacement.placeName,
                            category = replacement.category,
                            latitude = replacement.latitude,
                            longitude = replacement.longitude,
                            estimatedCostKrw = replacement.estimatedCostKrw,
                            notes = "AI 대안 적용: ${replacement.reason}",
                            isCompleted = false
                        )
                    )
                } else {
                    toInsert.add(
                        ItineraryItemEntity(
                            tripId = trip.id,
                            dayNumber = replacement.dayNumber.coerceIn(1, trip.totalDays.coerceAtLeast(1)),
                            timeSlot = replacement.timeSlot,
                            title = replacement.title,
                            placeName = replacement.placeName,
                            category = replacement.category,
                            latitude = replacement.latitude,
                            longitude = replacement.longitude,
                            estimatedCostKrw = replacement.estimatedCostKrw,
                            notes = "AI 대안 추가: ${replacement.reason}",
                            sortOrder = nextSortOrder++
                        )
                    )
                }
            }
            repository.applyAlternativeStops(toUpdate, toInsert)
            onApplied()
        }
    }

    fun applyAiDraftStops(drafts: List<GeneratedStopDraft>) {
        val trip = activeTrip.value ?: return
        viewModelScope.launch {
            val baseOrder = itineraryItems.value.size
            val entities = drafts.mapIndexed { index, draft ->
                ItineraryItemEntity(
                    tripId = trip.id,
                    dayNumber = draft.dayNumber.coerceIn(1, trip.totalDays.coerceAtLeast(1)),
                    timeSlot = draft.timeSlot,
                    title = draft.title,
                    placeName = draft.placeName,
                    category = draft.category,
                    latitude = draft.latitude,
                    longitude = draft.longitude,
                    estimatedCostKrw = draft.estimatedCostKrw,
                    notes = draft.notes,
                    sortOrder = baseOrder + index + 1
                )
            }
            repository.addItineraryItems(entities)
        }
    }

    fun toggleItineraryCompleted(itemId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleItineraryCompleted(itemId, completed)
        }
    }

    fun deleteItineraryItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteItineraryItem(itemId)
        }
    }

    fun addExpense(
        title: String,
        category: String,
        amountKrw: Long,
        dayNumber: Int,
        note: String
    ) {
        val trip = activeTrip.value ?: return
        viewModelScope.launch {
            repository.addExpense(
                BudgetExpenseEntity(
                    tripId = trip.id,
                    title = title.trim(),
                    category = category,
                    amountKrw = amountKrw.coerceAtLeast(0L),
                    dayNumber = dayNumber.coerceAtLeast(1),
                    note = note.trim()
                )
            )
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
        }
    }

    fun addWatchedFlight(callsign: String, routeLabel: String) {
        val trip = activeTrip.value ?: return
        val clean = callsign.trim().uppercase()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.addWatchedFlight(
                WatchedFlightEntity(
                    tripId = trip.id,
                    callsign = clean,
                    routeLabel = routeLabel.trim().ifBlank { "${trip.destinationCity} 노선" }
                )
            )
        }
    }

    fun deleteWatchedFlight(flightId: Long) {
        viewModelScope.launch {
            repository.deleteWatchedFlight(flightId)
        }
    }

    fun publishCommunityPost(
        category: String,
        destinationCity: String,
        title: String,
        content: String,
        includeActiveTripRoute: Boolean = false
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isBlank() || cleanContent.isBlank()) return

        val city = destinationCity.trim().ifBlank { activeTrip.value?.destinationCity ?: "도쿄" }
        val bannerKey = when {
            city.contains("파리") || city.contains("유럽") || city.contains("런던") -> "paris"
            city.contains("제주") || city.contains("방콕") || city.contains("발리") || city.contains("오키나와") -> "island"
            else -> "tokyo"
        }
        val currentTrip = activeTrip.value
        val days = currentTrip?.totalDays ?: 3
        val budget = currentTrip?.totalBudgetKrw ?: 1_200_000L
        val sharedPrompt = if (includeActiveTripRoute) {
            "$city ${days}일 ${budget / 10_000L}만원"
        } else null

        viewModelScope.launch {
            repository.addCommunityPost(
                CommunityPostEntity(
                    authorName = "나 (트래블러)",
                    authorBadge = city.take(4),
                    category = category,
                    destinationCity = city,
                    bannerKey = bannerKey,
                    title = cleanTitle,
                    content = cleanContent,
                    sharedPrompt = sharedPrompt,
                    tripDays = days,
                    tripBudgetKrw = budget,
                    likeCount = 1,
                    isLiked = true,
                    isMine = true
                )
            )
        }
    }

    fun shareActiveTripToCommunity() {
        val trip = activeTrip.value ?: return
        val stops = itineraryItems.value
        val highlight = stops.take(3).joinToString(" → ") { it.placeName }
        val body = buildString {
            append("${trip.destinationCity} ${trip.totalDays}일 여정 (${stops.size}개 스팟) 공유합니다!")
            if (highlight.isNotBlank()) {
                append("\n주요 동선: $highlight")
            }
        }
        viewModelScope.launch {
            repository.addCommunityPost(
                CommunityPostEntity(
                    authorName = "나 (트래블러)",
                    authorBadge = trip.destinationCity.take(4),
                    category = "일정공유",
                    destinationCity = trip.destinationCity,
                    bannerKey = trip.bannerKey,
                    title = "${trip.title} 코스 공유",
                    content = body,
                    sharedPrompt = "${trip.destinationCity} ${trip.totalDays}일 ${trip.totalBudgetKrw / 10_000L}만원",
                    tripDays = trip.totalDays,
                    tripBudgetKrw = trip.totalBudgetKrw,
                    likeCount = 1,
                    isLiked = true,
                    isMine = true
                )
            )
        }
    }

    fun toggleCommunityLike(post: CommunityPostEntity) {
        viewModelScope.launch {
            repository.toggleCommunityLike(post)
        }
    }

    fun deleteCommunityPost(postId: Long) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
        }
    }

    fun addCommunityComment(postId: Long, content: String) {
        val clean = content.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.addCommunityComment(
                CommunityCommentEntity(
                    postId = postId,
                    authorName = "나 (트래블러)",
                    content = clean,
                    isMine = true
                )
            )
        }
    }

    companion object {
        fun factory(repository: TravelRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PlannerViewModel(repository) as T
                }
            }
    }
}
