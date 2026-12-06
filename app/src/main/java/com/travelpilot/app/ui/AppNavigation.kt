package com.travelpilot.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.LiveTelemetryRepository
import com.travelpilot.app.data.repository.OpenPlacesRepository
import com.travelpilot.app.data.repository.PlaceRecommendationRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.components.AddExpenseDialog
import com.travelpilot.app.ui.components.AddItineraryItemDialog
import com.travelpilot.app.ui.components.CreateTripDialog
import com.travelpilot.app.ui.components.PlaceChainBottomSheet
import com.travelpilot.app.ui.screens.AgentScreen
import com.travelpilot.app.ui.screens.AuthScreen
import com.travelpilot.app.ui.screens.BudgetScreen
import com.travelpilot.app.ui.screens.CommunityScreen
import com.travelpilot.app.ui.screens.ItineraryScreen
import com.travelpilot.app.ui.screens.LiveScreen
import com.travelpilot.app.ui.screens.PixelJapanWalkScreen
import com.travelpilot.app.ui.screens.ThemeScreen
import com.travelpilot.app.ui.viewmodel.AiAgentViewModel
import com.travelpilot.app.ui.viewmodel.LiveRadarViewModel
import com.travelpilot.app.ui.viewmodel.PixelWalkViewModel
import com.travelpilot.app.ui.viewmodel.PlannerViewModel
import com.travelpilot.app.util.GoogleAuthHelper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object AppRoutes {
    const val AGENT = "agent"
    const val THEME = "theme"
    const val ITINERARY = "itinerary"
    const val BUDGET = "budget"
    const val LIVE = "live"
    const val COMMUNITY = "community"
    const val PIXEL_WALK = "pixel_walk"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabItem(AppRoutes.AGENT, "딸깍", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_agent"),
    NavTabItem(AppRoutes.LIVE, "실시간", Icons.Rounded.Cloud, Icons.Outlined.Cloud, "nav_live"),
    NavTabItem(AppRoutes.ITINERARY, "일정", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_itinerary"),
    NavTabItem(AppRoutes.BUDGET, "예산", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budget"),
    NavTabItem(AppRoutes.THEME, "테마", Icons.Rounded.LocalBar, Icons.Outlined.LocalBar, "nav_theme"),
    NavTabItem(AppRoutes.COMMUNITY, "모임", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_community")
)

@Composable
fun TravelPilotApp(
    travelRepository: TravelRepository,
    telemetryRepository: LiveTelemetryRepository,
    openPlacesRepository: OpenPlacesRepository,
    aiRepository: AiRepository,
    placeRecommendationRepository: PlaceRecommendationRepository? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasFirebaseApp = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }

    if (hasFirebaseApp) {
        val firebaseAuth = remember { Firebase.auth }
        var currentUser by remember { mutableStateOf<FirebaseUser?>(firebaseAuth.currentUser) }
        var showAuthScreen by remember { mutableStateOf(false) }

        DisposableEffect(firebaseAuth) {
            val listener = FirebaseAuth.AuthStateListener { authState ->
                currentUser = authState.currentUser
                if (authState.currentUser != null) {
                    showAuthScreen = false
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose {
                firebaseAuth.removeAuthStateListener(listener)
            }
        }

        val activeUser = currentUser
        if (showAuthScreen && activeUser == null) {
            AuthScreen(
                onSignedIn = { signedInUser ->
                    currentUser = signedInUser
                    showAuthScreen = false
                },
                onContinueWithoutLogin = {
                    showAuthScreen = false
                }
            )
            return
        }

        key(activeUser?.uid ?: "guest_dev_mode") {
            TravelPilotAuthenticatedContent(
                activeUser = activeUser,
                travelRepository = travelRepository,
                telemetryRepository = telemetryRepository,
                openPlacesRepository = openPlacesRepository,
                aiRepository = aiRepository,
                placeRecommendationRepository = placeRecommendationRepository,
                onSignOut = if (activeUser != null) {
                    {
                        scope.launch {
                            GoogleAuthHelper.signOutWithCredentialClear(context)
                        }
                    }
                } else null,
                onRequestSignIn = if (activeUser == null) {
                    { showAuthScreen = true }
                } else null
            )
        }
    } else {
        TravelPilotAuthenticatedContent(
            activeUser = null,
            travelRepository = travelRepository,
            telemetryRepository = telemetryRepository,
            openPlacesRepository = openPlacesRepository,
            aiRepository = aiRepository,
            placeRecommendationRepository = placeRecommendationRepository,
            onSignOut = null,
            onRequestSignIn = null
        )
    }
}

@androidx.annotation.VisibleForTesting
@Composable
internal fun TravelPilotAuthenticatedContent(
    activeUser: FirebaseUser?,
    travelRepository: TravelRepository,
    telemetryRepository: LiveTelemetryRepository,
    openPlacesRepository: OpenPlacesRepository,
    aiRepository: AiRepository,
    placeRecommendationRepository: PlaceRecommendationRepository?,
    onSignOut: (() -> Unit)?,
    onRequestSignIn: (() -> Unit)? = null
) {
    val plannerViewModel: PlannerViewModel = viewModel(
        factory = PlannerViewModel.factory(travelRepository)
    )
    val liveRadarViewModel: LiveRadarViewModel = viewModel(
        factory = LiveRadarViewModel.factory(
            repository = telemetryRepository,
            openPlacesRepository = openPlacesRepository,
            aiRepository = aiRepository,
            placeRecommendationRepository = placeRecommendationRepository
        )
    )
    val aiAgentViewModel: AiAgentViewModel = viewModel(
        factory = AiAgentViewModel.factory(aiRepository)
    )
    val pixelWalkViewModel: PixelWalkViewModel = viewModel(
        factory = PixelWalkViewModel.factory(
            aiRepository = aiRepository,
            travelRepository = travelRepository,
            cloudSyncRepository = placeRecommendationRepository
        )
    )

    LaunchedEffect(activeUser?.uid) {
        if (activeUser != null) {
            liveRadarViewModel.syncUserProfile(activeUser.displayName)
            pixelWalkViewModel.syncCloudEtiquetteProgress()
        }
    }

    val allTrips by plannerViewModel.allTrips.collectAsStateWithLifecycle()
    val activeTrip by plannerViewModel.activeTrip.collectAsStateWithLifecycle()
    val itineraryItems by plannerViewModel.itineraryItems.collectAsStateWithLifecycle()
    val expenses by plannerViewModel.expenses.collectAsStateWithLifecycle()
    val watchedFlights by plannerViewModel.watchedFlights.collectAsStateWithLifecycle()
    val communityPosts by plannerViewModel.communityPosts.collectAsStateWithLifecycle()
    val communityCommentsByPost by plannerViewModel.communityCommentsByPost.collectAsStateWithLifecycle()
    val selectedDayFilter by plannerViewModel.selectedDayFilter.collectAsStateWithLifecycle()

    val weatherState by liveRadarViewModel.weatherState.collectAsStateWithLifecycle()
    val flightsState by liveRadarViewModel.flightsState.collectAsStateWithLifecycle()
    val flightStatusesState by liveRadarViewModel.flightStatusesState.collectAsStateWithLifecycle()
    val transitState by liveRadarViewModel.transitState.collectAsStateWithLifecycle()
    val exchangeRateState by liveRadarViewModel.exchangeRateState.collectAsStateWithLifecycle()
    val openPlacesState by liveRadarViewModel.openPlacesState.collectAsStateWithLifecycle()
    val destinationOverview by liveRadarViewModel.destinationOverview.collectAsStateWithLifecycle()
    val simulationScenario by liveRadarViewModel.simulationScenario.collectAsStateWithLifecycle()
    val detectedDisruption by liveRadarViewModel.detectedDisruption.collectAsStateWithLifecycle()
    val aiProposalState by liveRadarViewModel.aiProposalState.collectAsStateWithLifecycle()
    val placeSearchQuery by liveRadarViewModel.placeSearchQuery.collectAsStateWithLifecycle()
    val inlineAssociationPreview by liveRadarViewModel.inlineAssociationPreview.collectAsStateWithLifecycle()
    val associationSheetState by liveRadarViewModel.associationSheetState.collectAsStateWithLifecycle()
    val manualAiChainTipState by liveRadarViewModel.manualAiChainTipState.collectAsStateWithLifecycle()

    val messages by aiAgentViewModel.messages.collectAsStateWithLifecycle()
    val isChatBusy by aiAgentViewModel.isChatBusy.collectAsStateWithLifecycle()
    val oneTapPlanState by aiAgentViewModel.oneTapPlanState.collectAsStateWithLifecycle()
    val themePlanState by aiAgentViewModel.themePlanState.collectAsStateWithLifecycle()
    val budgetAdviceState by aiAgentViewModel.budgetAdviceState.collectAsStateWithLifecycle()

    val spentKrw = expenses.sumOf { it.amountKrw }
    val remainingBudgetKrw = ((activeTrip?.totalBudgetKrw ?: 1_200_000L) - spentKrw).coerceAtLeast(0L)

    LaunchedEffect(activeTrip?.id, itineraryItems, watchedFlights, spentKrw) {
        activeTrip?.let { trip ->
            liveRadarViewModel.syncDashboardContext(
                trip = trip,
                itineraryItems = itineraryItems,
                watchedFlights = watchedFlights,
                spentKrw = spentKrw
            )
        }
    }

    var showCreateTripDialog by remember { mutableStateOf(false) }
    var showAddItineraryDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.AGENT

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val showChromeNav = currentRoute != AppRoutes.PIXEL_WALK

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail && showChromeNav) {
                    // Clean iOS-style Minimal Tab Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                navTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    val tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .testTag(tab.testTag)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { navigateToTab(tab.route) }
                                            ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = tint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && showChromeNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.AGENT,
                    enterTransition = { fadeIn(animationSpec = tween(160)) },
                    exitTransition = { fadeOut(animationSpec = tween(120)) },
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 920.dp)
                ) {
                    composable(AppRoutes.AGENT) {
                        AgentScreen(
                            allTrips = allTrips,
                            activeTrip = activeTrip,
                            itineraryItems = itineraryItems,
                            spentKrw = spentKrw,
                            weatherState = weatherState,
                            openPlacesState = openPlacesState,
                            destinationOverview = destinationOverview,
                            watchedFlightCount = watchedFlights.size,
                            messages = messages,
                            isChatBusy = isChatBusy,
                            oneTapPlanState = oneTapPlanState,
                            onSelectTrip = plannerViewModel::selectTrip,
                            onOpenNewTripDialog = { showCreateTripDialog = true },
                            onOneTapGenerate = { prompt, style ->
                                aiAgentViewModel.generateOneTapTrip(
                                    naturalPrompt = prompt,
                                    preferredStyle = style,
                                    onDraftReady = { draft ->
                                        liveRadarViewModel.applyExternalOverview(draft.destinationOverview)
                                        plannerViewModel.applyCompleteTripDraft(draft)
                                    }
                                )
                            },
                            onClearOneTapStatus = aiAgentViewModel::clearOneTapStatus,
                            onSendPrompt = aiAgentViewModel::sendChatPrompt,
                            onRefreshWeather = liveRadarViewModel::loadWeatherForCoordinates,
                            onRefreshOpenPlaces = {
                                val trip = activeTrip
                                liveRadarViewModel.loadOpenPlacesNear(
                                    cityName = trip?.destinationCity ?: "도쿄",
                                    latitude = trip?.latitude ?: 35.6762,
                                    longitude = trip?.longitude ?: 139.6503,
                                    countryLabel = trip?.country ?: "일본"
                                )
                            },
                            onDiscoverGoogleSnsHotspots = {
                                val trip = activeTrip
                                liveRadarViewModel.discoverGoogleSnsHotspots(
                                    cityName = trip?.destinationCity ?: "도쿄",
                                    countryLabel = trip?.country ?: "일본",
                                    latitude = trip?.latitude ?: 35.6762,
                                    longitude = trip?.longitude ?: 139.6503
                                )
                            },
                            onAddOpenPlaceToItinerary = { place ->
                                val noteText = buildString {
                                    append("${place.sourceLabel} 추천")
                                    if (place.districtLabel.isNotBlank()) append(" · ${place.districtLabel}")
                                    if (place.summary.isNotBlank()) append(" · ${place.summary}")
                                }
                                val prevStop = itineraryItems.filter { it.dayNumber == 1 }.maxByOrNull { it.sortOrder }
                                plannerViewModel.addItineraryItem(
                                    dayNumber = 1,
                                    timeSlot = "14:00",
                                    title = place.name,
                                    placeName = place.name,
                                    category = place.category,
                                    latitude = place.latitude,
                                    longitude = place.longitude,
                                    estimatedCostKrw = place.estimatedCostKrw,
                                    notes = noteText
                                )
                                if (prevStop != null) {
                                    liveRadarViewModel.recordNextVisitTransition(
                                        city = activeTrip?.destinationCity ?: "도쿄",
                                        fromPlaceName = prevStop.placeName,
                                        toPlaceName = place.name,
                                        toCategory = place.category,
                                        toDistrict = place.districtLabel,
                                        toSummary = place.summary,
                                        toLatitude = place.latitude,
                                        toLongitude = place.longitude
                                    )
                                }
                            },
                            onNavigateToLive = { navigateToTab(AppRoutes.LIVE) },
                            onNavigateToItinerary = { navigateToTab(AppRoutes.ITINERARY) },
                            onOpenPixelWalk = { navController.navigate(AppRoutes.PIXEL_WALK) },
                            flightStatusesState = flightStatusesState,
                            transitState = transitState,
                            exchangeRateState = exchangeRateState,
                            detectedDisruption = detectedDisruption,
                            placeSearchQuery = placeSearchQuery,
                            inlineAssociationPreview = inlineAssociationPreview,
                            onPlaceSearchQueryChange = liveRadarViewModel::updatePlaceSearchQuery,
                            onSearchPlaceAssociations = { query ->
                                val trip = activeTrip
                                liveRadarViewModel.explorePlaceAssociations(
                                    city = trip?.destinationCity ?: "도쿄",
                                    placeName = query,
                                    cityLat = trip?.latitude ?: 35.6762,
                                    cityLon = trip?.longitude ?: 139.6503,
                                    openSheet = true
                                )
                            },
                            onOpenPlaceAssociationSheet = { place ->
                                val trip = activeTrip
                                liveRadarViewModel.explorePlaceAssociations(
                                    city = trip?.destinationCity ?: "도쿄",
                                    placeName = place.name,
                                    anchorCategory = place.category,
                                    cityLat = trip?.latitude ?: 35.6762,
                                    cityLon = trip?.longitude ?: 139.6503,
                                    anchorLat = place.latitude,
                                    anchorLon = place.longitude,
                                    openSheet = true
                                )
                            },
                            onAddAssociatedPlace = { anchorPlaceName, rec ->
                                val targetDay = (selectedDayFilter ?: 1).coerceIn(1, (activeTrip?.totalDays ?: 1).coerceAtLeast(1))
                                plannerViewModel.addItineraryItem(
                                    dayNumber = targetDay,
                                    timeSlot = "15:30",
                                    title = rec.name,
                                    placeName = rec.name,
                                    category = rec.category,
                                    latitude = rec.latitude,
                                    longitude = rec.longitude,
                                    estimatedCostKrw = rec.estimatedCostKrw,
                                    notes = "${rec.reasonLabel} · ${rec.summary}"
                                )
                                liveRadarViewModel.recordNextVisitTransition(
                                    city = activeTrip?.destinationCity ?: "도쿄",
                                    fromPlaceName = anchorPlaceName,
                                    toPlaceName = rec.name,
                                    toCategory = rec.category,
                                    toDistrict = rec.district,
                                    toSummary = rec.summary,
                                    toLatitude = rec.latitude,
                                    toLongitude = rec.longitude
                                )
                                navigateToTab(AppRoutes.ITINERARY)
                            },
                            onSignOut = onSignOut,
                            onRequestSignIn = onRequestSignIn
                        )
                    }
                    composable(AppRoutes.THEME) {
                        ThemeScreen(
                            themePlanState = themePlanState,
                            onSelectCourse = { themeCategory, courseId ->
                                aiAgentViewModel.generateThemedTrip(
                                    themeCategory = themeCategory,
                                    courseId = courseId,
                                    onDraftReady = { draft ->
                                        liveRadarViewModel.applyExternalOverview(draft.destinationOverview)
                                        plannerViewModel.applyCompleteTripDraft(draft) {
                                            navigateToTab(AppRoutes.ITINERARY)
                                        }
                                    }
                                )
                            }
                        )
                    }
                    composable(AppRoutes.ITINERARY) {
                        ItineraryScreen(
                            activeTrip = activeTrip,
                            items = itineraryItems,
                            weatherState = weatherState,
                            selectedDayFilter = selectedDayFilter,
                            onSelectDayFilter = plannerViewModel::selectDayFilter,
                            onToggleComplete = { itemId, completed ->
                                plannerViewModel.toggleItineraryCompleted(itemId, completed)
                                if (completed) {
                                    val completedStop = itineraryItems.firstOrNull { it.id == itemId }
                                    val sameDayStops = completedStop?.let { target ->
                                        itineraryItems
                                            .filter { it.dayNumber == target.dayNumber }
                                            .sortedBy { it.sortOrder }
                                    }.orEmpty()
                                    val idx = sameDayStops.indexOfFirst { it.id == itemId }
                                    val prevStop = if (idx > 0) sameDayStops[idx - 1] else null
                                    if (completedStop != null && prevStop != null) {
                                        liveRadarViewModel.recordNextVisitTransition(
                                            city = activeTrip?.destinationCity ?: "도쿄",
                                            fromPlaceName = prevStop.placeName,
                                            toPlaceName = completedStop.placeName,
                                            toCategory = completedStop.category,
                                            toSummary = completedStop.notes,
                                            toLatitude = completedStop.latitude,
                                            toLongitude = completedStop.longitude
                                        )
                                    }
                                }
                            },
                            onDeleteItem = plannerViewModel::deleteItineraryItem,
                            onOpenAddDialog = { showAddItineraryDialog = true },
                            onRefreshWeather = {
                                activeTrip?.let { trip ->
                                    liveRadarViewModel.loadWeatherForCoordinates(
                                        cityName = trip.destinationCity,
                                        countryLabel = trip.country,
                                        latitude = trip.latitude,
                                        longitude = trip.longitude
                                    )
                                }
                            },
                            detectedDisruption = detectedDisruption,
                            onOpenDisruptionDashboard = { navigateToTab(AppRoutes.LIVE) },
                            onSearchPlaceAssociations = { query ->
                                val trip = activeTrip
                                liveRadarViewModel.explorePlaceAssociations(
                                    city = trip?.destinationCity ?: "도쿄",
                                    placeName = query,
                                    cityLat = trip?.latitude ?: 35.6762,
                                    cityLon = trip?.longitude ?: 139.6503,
                                    openSheet = true
                                )
                            },
                            onExploreStopAssociations = { stop ->
                                val trip = activeTrip
                                liveRadarViewModel.explorePlaceAssociations(
                                    city = trip?.destinationCity ?: "도쿄",
                                    placeName = stop.placeName,
                                    anchorCategory = stop.category,
                                    cityLat = trip?.latitude ?: 35.6762,
                                    cityLon = trip?.longitude ?: 139.6503,
                                    anchorLat = stop.latitude,
                                    anchorLon = stop.longitude,
                                    openSheet = true
                                )
                            }
                        )
                    }
                    composable(AppRoutes.BUDGET) {
                        BudgetScreen(
                            activeTrip = activeTrip,
                            expenses = expenses,
                            itineraryCount = itineraryItems.size,
                            budgetAdviceState = budgetAdviceState,
                            onRequestBudgetAdvice = aiAgentViewModel::refreshBudgetAdvice,
                            onQuickAddExpense = { title, category, amount ->
                                plannerViewModel.addExpense(
                                    title = title,
                                    category = category,
                                    amountKrw = amount,
                                    dayNumber = 1,
                                    note = "원탭 빠른 기록"
                                )
                            },
                            onDeleteExpense = plannerViewModel::deleteExpense,
                            onOpenAddExpenseDialog = { showAddExpenseDialog = true }
                        )
                    }
                    composable(AppRoutes.LIVE) {
                        LiveScreen(
                            activeTrip = activeTrip,
                            remainingBudgetKrw = remainingBudgetKrw,
                            weatherState = weatherState,
                            flightsState = flightsState,
                            flightStatusesState = flightStatusesState,
                            transitState = transitState,
                            exchangeRateState = exchangeRateState,
                            watchedFlights = watchedFlights,
                            simulationScenario = simulationScenario,
                            detectedDisruption = detectedDisruption,
                            aiProposalState = aiProposalState,
                            onRefreshAll = liveRadarViewModel::refreshAllDashboardData,
                            onSearchCityWeather = liveRadarViewModel::searchCityWeather,
                            onRefreshTripWeather = liveRadarViewModel::loadWeatherForCoordinates,
                            onRefreshFlightStatuses = {
                                activeTrip?.let { trip ->
                                    liveRadarViewModel.refreshWatchedFlightStatuses(
                                        trip.destinationCity,
                                        trip.country,
                                        watchedFlights
                                    )
                                }
                            },
                            onScanDestinationAirspace = liveRadarViewModel::scanAirspaceNear,
                            onSearchFlightCallsign = liveRadarViewModel::searchCallsign,
                            onAddWatchedFlight = plannerViewModel::addWatchedFlight,
                            onDeleteWatchedFlight = plannerViewModel::deleteWatchedFlight,
                            onRefreshTransit = {
                                activeTrip?.let { trip ->
                                    val anchor = itineraryItems.firstOrNull { it.category !in listOf("항공", "교통") }
                                        ?: itineraryItems.firstOrNull()
                                    liveRadarViewModel.loadNearbyTransit(
                                        trip.destinationCity,
                                        anchor?.latitude ?: trip.latitude,
                                        anchor?.longitude ?: trip.longitude
                                    )
                                }
                            },
                            onRefreshExchangeRate = {
                                activeTrip?.let { trip ->
                                    liveRadarViewModel.loadExchangeRates(trip.country, trip.destinationCity)
                                }
                            },
                            onSelectSimulationScenario = liveRadarViewModel::setSimulationScenario,
                            onApplyDisruptionProposal = { proposal ->
                                plannerViewModel.applyDisruptionProposal(proposal) {
                                    liveRadarViewModel.markProposalApplied()
                                    navigateToTab(AppRoutes.ITINERARY)
                                }
                            },
                            onRegenerateDisruptionProposal = liveRadarViewModel::regenerateDisruptionProposal,
                            onRequestAiFlightIntel = liveRadarViewModel::requestAiFlightTransitIntel
                        )
                    }
                    composable(AppRoutes.COMMUNITY) {
                        CommunityScreen(
                            activeTrip = activeTrip,
                            itineraryCount = itineraryItems.size,
                            posts = communityPosts,
                            commentsByPost = communityCommentsByPost,
                            onShareActiveTrip = plannerViewModel::shareActiveTripToCommunity,
                            onCreatePost = plannerViewModel::publishCommunityPost,
                            onToggleLike = plannerViewModel::toggleCommunityLike,
                            onDeletePost = plannerViewModel::deleteCommunityPost,
                            onAddComment = plannerViewModel::addCommunityComment,
                            onImportSharedTrip = { sharedPrompt ->
                                aiAgentViewModel.generateOneTapTrip(
                                    naturalPrompt = sharedPrompt,
                                    preferredStyle = null,
                                    onDraftReady = { draft ->
                                        liveRadarViewModel.applyExternalOverview(draft.destinationOverview)
                                        plannerViewModel.applyCompleteTripDraft(draft) {
                                            navigateToTab(AppRoutes.ITINERARY)
                                        }
                                    }
                                )
                            }
                        )
                    }
                    composable(AppRoutes.PIXEL_WALK) {
                        PixelJapanWalkScreen(
                            viewModel = pixelWalkViewModel,
                            activeTrip = activeTrip,
                            itineraryItems = itineraryItems,
                            weatherState = weatherState,
                            simulationScenario = simulationScenario,
                            onAddSpotToItinerary = { title, placeName, category, lat, lon, costKrw, notes ->
                                val nextDay = ((itineraryItems.maxOfOrNull { it.dayNumber } ?: 1))
                                    .coerceIn(1, (activeTrip?.totalDays ?: 1).coerceAtLeast(1))
                                plannerViewModel.addItineraryItem(
                                    dayNumber = nextDay,
                                    timeSlot = "19:00",
                                    title = title,
                                    placeName = placeName,
                                    category = category,
                                    latitude = lat,
                                    longitude = lon,
                                    estimatedCostKrw = costKrw,
                                    notes = notes
                                )
                            },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showCreateTripDialog) {
        CreateTripDialog(
            onDismiss = { showCreateTripDialog = false },
            onConfirm = { title, city, country, lat, lon, start, end, days, budget, bannerKey, notes ->
                plannerViewModel.createTrip(
                    title = title,
                    city = city,
                    country = country,
                    latitude = lat,
                    longitude = lon,
                    startDate = start,
                    endDate = end,
                    totalDays = days,
                    totalBudgetKrw = budget,
                    bannerKey = bannerKey,
                    notes = notes
                )
                showCreateTripDialog = false
            }
        )
    }

    if (showAddItineraryDialog && activeTrip != null) {
        AddItineraryItemDialog(
            totalDays = activeTrip!!.totalDays,
            defaultLatitude = activeTrip!!.latitude,
            defaultLongitude = activeTrip!!.longitude,
            initialDay = selectedDayFilter ?: 1,
            onDismiss = { showAddItineraryDialog = false },
            onConfirm = { day, time, title, place, category, lat, lon, cost, notes ->
                plannerViewModel.addItineraryItem(
                    dayNumber = day,
                    timeSlot = time,
                    title = title,
                    placeName = place,
                    category = category,
                    latitude = lat,
                    longitude = lon,
                    estimatedCostKrw = cost,
                    notes = notes
                )
                showAddItineraryDialog = false
            }
        )
    }

    if (showAddExpenseDialog && activeTrip != null) {
        AddExpenseDialog(
            totalDays = activeTrip!!.totalDays,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { title, category, amount, day, note ->
                plannerViewModel.addExpense(
                    title = title,
                    category = category,
                    amountKrw = amount,
                    dayNumber = day,
                    note = note
                )
                showAddExpenseDialog = false
            }
        )
    }

    val currentSheetState = associationSheetState
    if (currentSheetState != null) {
        PlaceChainBottomSheet(
            sheetState = currentSheetState,
            totalDays = activeTrip?.totalDays ?: 3,
            initialSelectedDay = selectedDayFilter ?: 1,
            manualAiTipState = manualAiChainTipState,
            onDismiss = liveRadarViewModel::dismissPlaceAssociationSheet,
            onSearchNewAnchor = { newQuery ->
                val trip = activeTrip
                liveRadarViewModel.explorePlaceAssociations(
                    city = trip?.destinationCity ?: "도쿄",
                    placeName = newQuery,
                    cityLat = trip?.latitude ?: 35.6762,
                    cityLon = trip?.longitude ?: 139.6503,
                    openSheet = true
                )
            },
            onAddRecommendationToDay = { anchorPlaceName, rec, dayNumber ->
                plannerViewModel.addItineraryItem(
                    dayNumber = dayNumber,
                    timeSlot = "15:30",
                    title = rec.name,
                    placeName = rec.name,
                    category = rec.category,
                    latitude = rec.latitude,
                    longitude = rec.longitude,
                    estimatedCostKrw = rec.estimatedCostKrw,
                    notes = "${rec.reasonLabel} · ${rec.summary}"
                )
                liveRadarViewModel.recordNextVisitTransition(
                    city = activeTrip?.destinationCity ?: "도쿄",
                    fromPlaceName = anchorPlaceName,
                    toPlaceName = rec.name,
                    toCategory = rec.category,
                    toDistrict = rec.district,
                    toSummary = rec.summary,
                    toLatitude = rec.latitude,
                    toLongitude = rec.longitude
                )
                liveRadarViewModel.dismissPlaceAssociationSheet()
            },
            onRequestManualAiTip = liveRadarViewModel::requestManualAiChainTip
        )
    }
}
