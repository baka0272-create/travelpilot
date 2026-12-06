package com.travelpilot.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.travelpilot.app.data.local.TravelDatabase
import com.travelpilot.app.data.repository.LiveTelemetryRepository
import com.travelpilot.app.data.repository.OpenPlacesRepository
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.TravelPilotAuthenticatedContent
import com.travelpilot.app.ui.theme.TravelPilotTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class TravelPilotFlowUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: TravelDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TravelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun authenticatedApp_navigatesTabsAndExposesAssociationSearchSurfaces() {
        composeTestRule.setContent {
            TravelPilotTheme {
                TravelPilotAuthenticatedContent(
                    activeUser = null,
                    travelRepository = TravelRepository(db.travelDao()),
                    telemetryRepository = LiveTelemetryRepository(),
                    openPlacesRepository = OpenPlacesRepository(),
                    aiRepository = PlaceholderAiRepository(),
                    placeRecommendationRepository = null,
                    onSignOut = null
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("one_tap_prompt_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_tap_generate_button").assertIsDisplayed().assertIsEnabled()

        // Home OpenPlacesDiscoveryCard + specific-place association search box
        composeTestRule.onNodeWithTag("agent_lazy_list")
            .performScrollToNode(hasTestTag("open_places_discovery_card"))
        composeTestRule.onNodeWithTag("open_places_discovery_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_place_association_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_place_search_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_place_search_input").performTextInput("센소지")
        composeTestRule.onNodeWithTag("home_place_search_button").performScrollTo().assertIsEnabled()

        // Navigate to Itinerary tab & verify place search input + stop association trigger
        composeTestRule.onNodeWithTag("nav_itinerary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("segment_timeline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("itinerary_place_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("itinerary_place_search_button").assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("day_weather_header_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("itinerary_lazy_list")
            .performScrollToNode(hasTestTag("stop_assoc_button_1"))
        composeTestRule.onNodeWithTag("stop_assoc_button_1").assertIsDisplayed()

        // Switch to Map tab inside Itinerary
        composeTestRule.onNodeWithTag("segment_map").performClick()
        composeTestRule.waitForIdle()
        val hasMapView = composeTestRule.onAllNodesWithTag("route_preview_canvas").fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule.onAllNodesWithTag("google_map_view").fetchSemanticsNodes().isNotEmpty() ||
            composeTestRule.onAllNodesWithTag("mapbox_map_view").fetchSemanticsNodes().isNotEmpty()
        org.junit.Assert.assertTrue(hasMapView)
        composeTestRule.onNodeWithTag("map_stop_assoc_1").assertIsDisplayed()

        // Navigate to Budget tab
        composeTestRule.onNodeWithTag("nav_budget").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_expense_fab").assertIsDisplayed()

        // Navigate to Theme tab
        composeTestRule.onNodeWithTag("nav_theme").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_tab_맥주").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_quick_generate_button").assertIsDisplayed().assertIsEnabled()

        // Navigate to Community tab
        composeTestRule.onNodeWithTag("nav_community").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("community_new_post_button").assertIsDisplayed()

        // Navigate to Live dashboard tab
        composeTestRule.onNodeWithTag("nav_live").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_overview_matrix").assertIsDisplayed()

        // Navigate to Agent & Pixel Japan Walk
        composeTestRule.onNodeWithTag("nav_agent").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agent_lazy_list")
            .performScrollToNode(hasTestTag("pixel_japan_walk_entry_button"))
        composeTestRule.onNodeWithTag("pixel_japan_walk_entry_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("walk_tab_onsen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pixel_walk_back_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }
}
