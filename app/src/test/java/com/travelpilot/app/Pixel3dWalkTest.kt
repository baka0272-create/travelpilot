package com.travelpilot.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.travelpilot.app.data.local.TravelDatabase
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.components.Pixel3dCamera
import com.travelpilot.app.ui.components.Pixel3dProjector
import com.travelpilot.app.ui.components.Retro6BitPalette
import com.travelpilot.app.ui.components.WalkRenderMode
import com.travelpilot.app.ui.screens.PixelJapanWalkScreen
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.TravelPilotTheme
import com.travelpilot.app.ui.viewmodel.PixelWalkViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class Pixel3dWalkTest {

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
    fun retro6BitPalette_hasExact64Colors_andQuantizesArbitraryColors() {
        assertEquals(64, Retro6BitPalette.COLORS.size)
        val paletteSet = Retro6BitPalette.COLORS.toSet()

        val sampled = listOf(
            Color(0xFF123456),
            Color(0xFFF3A722),
            Color(0xFF7CB45C),
            Color(0xFFE07A8C),
            Color(0xFF99AABB)
        )
        sampled.forEach { raw ->
            val q = Retro6BitPalette.quantize(raw)
            assertTrue("Quantized color must belong to 6-bit 64-color palette", q in paletteSet)
        }

        val translucent = Retro6BitPalette.quantize(Color(0x80F3A722))
        assertEquals(0.5f, translucent.alpha, 0.02f)
    }

    @Test
    fun pixel3dProjector_projectsAndUnprojectsGroundRoundTripAccurately() {
        val projector = Pixel3dProjector(
            width = 1000f,
            height = 700f,
            camera = Pixel3dCamera(yawDeg = -22f, pitchDeg = 40f, zoom = 1.0f)
        )

        val testPoints = listOf(
            0.25f to 0.45f,
            0.50f to 0.60f,
            0.78f to 0.72f
        )
        testPoints.forEach { (nx, ny) ->
            val world = projector.worldFromNorm(nx, ny, y = 0f)
            val projected = projector.project(world)
            val recovered = projector.unprojectGround(projected.x, projected.y)
            assertNotNull("Ground pick should recover coordinates for ($nx, $ny)", recovered)
            assertTrue(abs(recovered!!.first - nx) < 0.01f)
            assertTrue(abs(recovered.second - ny) < 0.01f)
        }

        // Verify camera rotation changes projected screen X
        val rotated = Pixel3dProjector(
            width = 1000f,
            height = 700f,
            camera = Pixel3dCamera(yawDeg = 24f, pitchDeg = 40f, zoom = 1.0f)
        )
        val w = projector.worldFromNorm(0.75f, 0.35f, y = 0.25f)
        assertNotEquals(projector.project(w).x, rotated.project(w).x, 1f)
    }

    @Test
    fun pixelWalkViewModel_manages6Bit3dCameraAndModeCycling() {
        val vm = PixelWalkViewModel(PlaceholderAiRepository())
        assertEquals(WalkRenderMode.BIT6_3D, vm.renderMode.value)

        vm.rotateCameraBy(200f)
        assertEquals(48f, vm.camera.value.yawDeg, 0.01f)
        vm.rotateCameraBy(-300f)
        assertEquals(-48f, vm.camera.value.yawDeg, 0.01f)

        vm.tiltCameraBy(100f)
        assertEquals(62f, vm.camera.value.pitchDeg, 0.01f)
        vm.resetCamera()
        assertEquals(-18f, vm.camera.value.yawDeg, 0.01f)
        assertEquals(38f, vm.camera.value.pitchDeg, 0.01f)

        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.HD2D_3D, vm.renderMode.value)
        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.CLASSIC_2D, vm.renderMode.value)
        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.BIT6_3D, vm.renderMode.value)
    }

    @Test
    fun pixelJapanWalkScreen_renders6Bit3dViewport_rotatesCamera_andCyclesModesAcrossAll6Rooms() {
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
        composeTestRule.onNodeWithTag("pixel_walk_3d_viewport").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pixel_walk_3d_hud_badge").assertIsDisplayed()

        // Rotate and tilt 3D camera
        composeTestRule.onNodeWithTag("pixel_walk_cam_right").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(-4f, vm.camera.value.yawDeg, 0.01f)

        composeTestRule.onNodeWithTag("pixel_walk_cam_tilt").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(56f, vm.camera.value.pitchDeg, 0.01f)

        // Switch across all 6 rooms in 6-BIT 3D mode to ensure every 3D scene builds cleanly
        PixelWalkRoom.entries.forEach { room ->
            composeTestRule.onNodeWithTag("walk_tab_${room.id}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("pixel_walk_3d_viewport").assertIsDisplayed()
        }

        // Toggle 6-BIT 3D -> HD-2D 3D -> Classic 2D
        composeTestRule.onNodeWithTag("pixel_walk_mode_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(WalkRenderMode.HD2D_3D, vm.renderMode.value)

        composeTestRule.onNodeWithTag("pixel_walk_mode_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(WalkRenderMode.CLASSIC_2D, vm.renderMode.value)
        composeTestRule.onNodeWithTag("pixel_walk_scene_viewport").assertIsDisplayed()
    }
}
