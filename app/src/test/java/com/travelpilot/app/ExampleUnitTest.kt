package com.travelpilot.app

import androidx.compose.ui.graphics.Color
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.ui.components.Pixel3dCamera
import com.travelpilot.app.ui.components.Pixel3dProjector
import com.travelpilot.app.ui.components.Retro6BitPalette
import com.travelpilot.app.ui.components.WalkRenderMode
import com.travelpilot.app.ui.viewmodel.PixelWalkViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {
    @Test
    fun wmoCodeMapper_returnsKoreanWeatherLabel() {
        assertEquals("맑음", wmoCodeToKoreanLabel(0))
        assertEquals("비", wmoCodeToKoreanLabel(61))
    }

    @Test
    fun generateOneTapTrip_parsesKoreanPromptWithDaysBudgetAndCity() = runTest {
        val repo = PlaceholderAiRepository()
        val draft = repo.generateOneTapTrip("파리 4박5일 250만원 감성")

        assertEquals("파리", draft.destinationCity)
        assertEquals("프랑스", draft.country)
        assertEquals(5, draft.totalDays)
        assertEquals(2_500_000L, draft.totalBudgetKrw)
        assertEquals("AFR267", draft.flightCallsign)
        assertTrue(draft.stops.isNotEmpty())
        assertTrue(draft.initialExpenses.isNotEmpty())
    }

    @Test
    fun retro6BitPalette_and3dProjector_workAccuratelyOnJvm() {
        assertEquals(64, Retro6BitPalette.COLORS.size)
        val paletteSet = Retro6BitPalette.COLORS.toSet()
        listOf(Color(0xFF123456), Color(0xFFF3A722), Color(0xFF7CB45C), Color(0xFFE07A8C)).forEach { raw ->
            assertTrue(Retro6BitPalette.quantize(raw) in paletteSet)
        }

        val projector = Pixel3dProjector(1000f, 700f, Pixel3dCamera(yawDeg = -20f, pitchDeg = 38f))
        listOf(0.25f to 0.45f, 0.50f to 0.60f, 0.78f to 0.72f).forEach { (nx, ny) ->
            val projected = projector.project(projector.worldFromNorm(nx, ny, 0f))
            val recovered = projector.unprojectGround(projected.x, projected.y)
            assertNotNull(recovered)
            assertTrue(abs(recovered!!.first - nx) < 0.01f)
            assertTrue(abs(recovered.second - ny) < 0.01f)
        }

        val rotated = Pixel3dProjector(1000f, 700f, Pixel3dCamera(yawDeg = 22f, pitchDeg = 38f))
        val w = projector.worldFromNorm(0.75f, 0.35f, 0.25f)
        assertNotEquals(projector.project(w).x, rotated.project(w).x, 1f)

        val vm = PixelWalkViewModel(PlaceholderAiRepository())
        assertEquals(WalkRenderMode.BIT6_3D, vm.renderMode.value)
        vm.rotateCameraBy(200f)
        assertEquals(48f, vm.camera.value.yawDeg, 0.01f)
        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.HD2D_3D, vm.renderMode.value)
        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.CLASSIC_2D, vm.renderMode.value)
        vm.cycleRenderMode()
        assertEquals(WalkRenderMode.BIT6_3D, vm.renderMode.value)
    }
}
