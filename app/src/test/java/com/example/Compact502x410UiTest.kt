package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.camera.CameraViewModel
import com.example.ui.camera.PixelCameraScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class Compact502x410UiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp")
    fun standardPhoneSize_rendersNormalPixelCameraUiUnchanged() {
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

        composeTestRule.onNodeWithTag("camera_mode_carousel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_502x410_screen").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [23], qualifiers = "w502dp-h410dp")
    fun compact502x410_android6_showsOnlyShutterCameraVideoAndSettings_andRecordingControls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CameraViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 502.dp, height = 410.dp)) {
                    PixelCameraScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("compact_502x410_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_shutter_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_camera_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("camera_mode_carousel").assertDoesNotExist()

        // Switch to Video mode and start recording -> Pause Video & Capture Photo buttons appear below Shutter
        composeTestRule.onNodeWithTag("compact_video_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("compact_shutter_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("compact_pause_video_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compact_capture_photo_during_video_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [23], qualifiers = "w410dp-h502dp")
    fun compact410x502_settingsAndSmallProInterfaceWorkCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CameraViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 410.dp, height = 502.dp)) {
                    PixelCameraScreen(viewModel = viewModel)
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("compact_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("compact_settings_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("compact_tab_pro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("compact_pro_deck").assertIsDisplayed()
    }
}
