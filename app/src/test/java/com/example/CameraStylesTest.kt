package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.camera.CameraFilmStyle
import com.example.camera.CameraMode
import com.example.camera.CameraPreferencesRepository
import com.example.camera.CameraSettingsState
import com.example.camera.CameraViewModel
import com.example.camera.ComputationalPhotographyEngine
import com.example.camera.CustomUserProStyle
import com.example.camera.ProManualState
import com.example.ui.camera.PixelCameraScreen
import com.example.ui.theme.MyApplicationTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CameraStylesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createMidToneTestBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                // Colorful mid-tone swatch with reds, greens, and blues
                val r = if (x < 32) 170 else 110
                val g = if (y < 32) 150 else 120
                val b = if ((x + y) % 2 == 0) 145 else 135
                bmp.setPixel(x, y, Color.rgb(r, g, b))
            }
        }
        return bmp
    }

    @Test
    fun ilfordBw_producesPureMonochromeAndDistinctTone() {
        val src = createMidToneTestBitmap()
        val bw = ComputationalPhotographyEngine.processCapturedPhoto(
            source = src,
            mode = CameraMode.PHOTO,
            proState = ProManualState(filmStyle = CameraFilmStyle.ILFORD_HP5_BW),
            settings = CameraSettingsState()
        )
        // Check center region (away from grain/vignette extremes) is strictly neutral grayscale
        val p = bw.getPixel(32, 32)
        val r = Color.red(p)
        val g = Color.green(p)
        val b = Color.blue(p)
        assertTrue("Expected monochrome grayscale pixel but got ($r,$g,$b)", abs(r - g) <= 12 && abs(g - b) <= 12)
    }

    @Test
    fun warmVsCoolStyles_shiftColorTemperatureDistinctly() {
        val src = createMidToneTestBitmap()
        val warm = ComputationalPhotographyEngine.processCapturedPhoto(
            source = src,
            mode = CameraMode.PHOTO,
            proState = ProManualState(filmStyle = CameraFilmStyle.WARM_GOLD),
            settings = CameraSettingsState()
        )
        val cool = ComputationalPhotographyEngine.processCapturedPhoto(
            source = src,
            mode = CameraMode.PHOTO,
            proState = ProManualState(filmStyle = CameraFilmStyle.COOL_CHROME),
            settings = CameraSettingsState()
        )
        val pw = warm.getPixel(32, 32)
        val pc = cool.getPixel(32, 32)
        assertTrue(
            "Warm style should have higher R-B than Cool style",
            (Color.red(pw) - Color.blue(pw)) > (Color.red(pc) - Color.blue(pc)) + 20
        )
    }

    @Test
    fun switchingFromCustomProStyleToBuiltInStyle_clearsStaleOverrides() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CameraViewModel(app)

        val custom = CustomUserProStyle(
            id = "test_neon",
            name = "Test Neon",
            baseFilmStyleId = CameraFilmStyle.CINESTILL_800T.id,
            isoSensitivity = 1600,
            isIsoManual = true,
            whiteBalanceKelvin = 3600,
            isWhiteBalanceManual = true,
            evCompensation = -1.2f
        )
        vm.applyCustomProStyle(custom)
        assertEquals("test_neon", vm.uiState.value.proManual.activeCustomStyleId)
        assertTrue(vm.uiState.value.proManual.isWhiteBalanceManual)

        // Switching to built-in Warm style must clear stale custom preset WB/EV/ISO overrides
        vm.selectFilmStyle(CameraFilmStyle.WARM_GOLD)
        val after = vm.uiState.value.proManual
        assertEquals(CameraFilmStyle.WARM_GOLD, after.filmStyle)
        assertEquals(null, after.activeCustomStyleId)
        assertFalse(after.isWhiteBalanceManual)
        assertFalse(after.isIsoManual)
        assertEquals(0f, after.evCompensation, 0.01f)
    }

    @Test
    fun exportAndParseCustomStylesJson_roundTripsCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = CameraPreferencesRepository(app)
        val sample = listOf(
            CustomUserProStyle(
                id = "custom_1",
                name = "Sunset Kodak",
                baseFilmStyleId = CameraFilmStyle.KODAK_GOLD_200.id,
                isoSensitivity = 200,
                isIsoManual = true,
                whiteBalanceKelvin = 6200,
                isWhiteBalanceManual = true,
                evCompensation = 0.5f
            )
        )
        val json = repo.serializeProStylesToJson(sample)
        val parsed = repo.parseProStylesFromJson(json)
        assertEquals(1, parsed.size)
        assertEquals("Sunset Kodak", parsed.first().name)
        assertEquals(CameraFilmStyle.KODAK_GOLD_200, parsed.first().baseFilmStyle)
        assertEquals(6200, parsed.first().whiteBalanceKelvin)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp")
    fun selectingStyleInPopupSheet_activatesStyleAndShowsTopBadge() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CameraViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                    PixelCameraScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("film_styles_or_steady_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("film_styles_popup_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("film_style_chip_kodak_gold_200").performClick()
        composeTestRule.waitForIdle()

        assertEquals(CameraFilmStyle.KODAK_GOLD_200, viewModel.uiState.value.proManual.filmStyle)
        composeTestRule.onNodeWithTag("top_active_style_badge").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp")
    fun proMode_collapsesBottomRowIntoTopDropdownAndUsesQuickStopsDropdown() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CameraViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                    PixelCameraScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()

        // Non-Pro Photo mode: normal bottom bar is shown, top Pro dropdown is absent
        composeTestRule.onNodeWithTag("quick_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_top_controls_dropdown_button").assertDoesNotExist()

        // Switch to Pro Photo mode
        viewModel.selectCameraMode(CameraMode.PRO_PHOTO)
        composeTestRule.waitForIdle()

        // Bottom row collapsed into top dropdown after HDR+; quick stops moved into Pro header dropdown
        composeTestRule.onNodeWithTag("quick_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pro_top_controls_dropdown_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_quick_stops_dropdown_button").assertIsDisplayed()

        // Open quick-stops dropdown and pick "Macro" (index 0)
        composeTestRule.onNodeWithTag("pro_quick_stops_dropdown_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_quick_stop_item_0").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.proManual.isFocusManual)
        assertEquals(10.0f, viewModel.uiState.value.proManual.focusDistanceDiopters, 0.05f)

        // Open top collapsed bottom-row dropdown and open Styles sheet
        composeTestRule.onNodeWithTag("pro_top_controls_dropdown_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_dropdown_styles_or_steady").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("film_styles_popup_sheet").assertIsDisplayed()

        // Verify Pro Video also collapses bottom row into top dropdown
        viewModel.toggleFilmStylesSheet(false)
        viewModel.selectCameraMode(CameraMode.PRO_VIDEO)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pro_top_controls_dropdown_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_quick_stops_dropdown_button").assertIsDisplayed()
    }
}
