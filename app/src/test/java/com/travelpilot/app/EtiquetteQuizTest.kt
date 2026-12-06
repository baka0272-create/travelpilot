package com.travelpilot.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.travelpilot.app.data.local.TravelDatabase
import com.travelpilot.app.data.model.EtiquetteAiFollowUpReply
import com.travelpilot.app.data.model.EtiquetteCatalog
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.screens.PixelJapanWalkScreen
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.TravelPilotTheme
import com.travelpilot.app.ui.viewmodel.EtiquetteQuizModalState
import com.travelpilot.app.ui.viewmodel.PixelWalkViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class EtiquetteQuizTest {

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
    fun etiquetteCatalog_has6Rooms_18Scenarios_6Badges_andValidChoices() {
        assertEquals(6, PixelWalkRoom.entries.size)
        assertEquals(24, PixelWalkCatalog.TOTAL_STAMP_COUNT)
        assertEquals(18, EtiquetteCatalog.TOTAL_SCENARIO_COUNT)
        assertEquals(6, EtiquetteCatalog.TOTAL_BADGE_COUNT)

        var totalScenarios = 0
        PixelWalkRoom.entries.forEach { room ->
            assertNotNull("Missing badge for $room", EtiquetteCatalog.badgesByRoom[room])
            val scenarios = EtiquetteCatalog.scenariosByRoom[room].orEmpty()
            assertEquals("Expected 3 scenarios for $room", 3, scenarios.size)
            scenarios.forEach { sc ->
                totalScenarios++
                assertEquals(3, sc.choices.size)
                assertTrue("Scenario ${sc.id} needs >=1 correct choice", sc.choices.any { it.isCorrect })
                assertTrue(sc.culturalReason.isNotBlank())
                assertTrue(sc.keyPhraseJapanese.isNotBlank())
                assertTrue(sc.keyPhrasePronunciation.isNotBlank())
                assertTrue(sc.keyPhraseMeaning.isNotBlank())
                assertTrue(sc.suggestedAiQuestions.isNotEmpty())
            }
        }
        assertEquals(18, totalScenarios)
    }

    @Test
    fun travelDatabase_v4_persistsAndObservesEtiquetteProgress() = runBlocking {
        val repo = TravelRepository(db.travelDao())
        repo.recordEtiquetteProgress(
            scenarioId = "ryokan_1",
            roomId = PixelWalkRoom.RYOKAN.id,
            isPassed = true,
            bestScore = 20
        )
        val rows = repo.etiquetteProgress.first()
        assertEquals(1, rows.size)
        assertEquals("ryokan_1", rows.first().scenarioId)
        assertTrue(rows.first().isPassed)
        assertEquals(20, rows.first().bestScore)
    }

    @Test
    fun pixelWalkViewModel_awardsBadgeAndMannerScore_withZeroAutoAiCalls_andCachesManualFollowUp() = runBlocking {
        var deepAiCalls = 0
        val delegate = PlaceholderAiRepository()
        val countingAiRepo = object : AiRepository by delegate {
            override val isSampleMode: Boolean = false
            override suspend fun askEtiquetteDeepQuestion(
                room: PixelWalkRoom,
                scenarioTitle: String,
                userQuestion: String,
                tripCity: String
            ): EtiquetteAiFollowUpReply {
                deepAiCalls++
                return delegate.askEtiquetteDeepQuestion(room, scenarioTitle, userQuestion, tripCity)
                    .copy(isSampleMode = false)
            }
        }

        val repo = TravelRepository(db.travelDao())
        val vm = PixelWalkViewModel(aiRepository = countingAiRepo, travelRepository = repo)
        val scenarios = EtiquetteCatalog.scenariosByRoom.getValue(PixelWalkRoom.RYOKAN)

        vm.openEtiquetteQuiz(PixelWalkRoom.RYOKAN)
        assertTrue(vm.quizModalState.value is EtiquetteQuizModalState.Presenting)
        assertEquals(0, deepAiCalls)

        // Pass all 3 scenarios locally (0 AI calls)
        scenarios.forEach { sc ->
            vm.selectQuizScenario(sc)
            val correctIdx = sc.choices.indexOfFirst { it.isCorrect }
            vm.submitQuizChoice(correctIdx)
        }
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        delay(80L)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertEquals(0, deepAiCalls)
        assertEquals(60, vm.totalMannerScore.value)
        assertTrue(PixelWalkRoom.RYOKAN in vm.masteredRooms.value)
        assertNotNull(vm.newlyUnlockedBadge.value)

        // Re-submitting an already passed scenario should not double-award manner points
        vm.selectQuizScenario(scenarios.first())
        val firstCorrectIdx = scenarios.first().choices.indexOfFirst { it.isCorrect }
        vm.submitQuizChoice(firstCorrectIdx)
        val reAnswered = vm.quizModalState.value as EtiquetteQuizModalState.Answered
        assertEquals(0, reAnswered.earnedPoints)
        assertEquals(60, vm.totalMannerScore.value)

        // Manual AI follow-up question calls AI once, then hits session cache
        vm.askDeepEtiquetteQuestion(scenarios.first(), "다다미방 화장실 슬리퍼 실수 대처법은?", "도쿄")
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        delay(80L)
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, deepAiCalls)
        assertTrue(vm.deepAiState.value is UiState.Success)

        vm.askDeepEtiquetteQuestion(scenarios.first(), "다다미방 화장실 슬리퍼 실수 대처법은?", "도쿄")
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, deepAiCalls)
    }

    @Test
    fun pixelJapanWalkScreen_switchesAllNewSpacesAndCompletesEtiquetteQuiz() {
        val repo = TravelRepository(db.travelDao())
        val vm = PixelWalkViewModel(
            aiRepository = PlaceholderAiRepository(),
            travelRepository = repo
        )

        composeTestRule.setContent {
            TravelPilotTheme {
                PixelJapanWalkScreen(
                    viewModel = vm,
                    activeTrip = null,
                    itineraryItems = emptyList(),
                    weatherState = UiState.Idle,
                    simulationScenario = SimulationScenario.NONE,
                    onAddSpotToItinerary = { _, _, _, _, _, _, _ -> },
                    onNavigateBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // Switch across new space tabs: Airport -> Hotel -> Restaurant
        composeTestRule.onNodeWithTag("walk_tab_airport").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("walk_tab_hotel").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("walk_tab_restaurant").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Launch Cultural Etiquette Quiz & answer Scenario 1 (Choice 0 is correct)
        composeTestRule.onNodeWithTag("etiquette_quiz_start_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("etiquette_quiz_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("etiquette_choice_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("etiquette_quiz_feedback").assertIsDisplayed()

        // Close dialog & assert manner score +20pt appears in HUD
        composeTestRule.onNodeWithTag("etiquette_quiz_close").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("매너 20pt", substring = true).assertIsDisplayed()
    }
}
