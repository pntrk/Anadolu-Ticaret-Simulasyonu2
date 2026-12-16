package com.example.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Roborazzi screenshot test for the interactive Turkey Vector Map component.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class TurkeyMapScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun turkey_map_screenshot() {
        composeTestRule.setContent {
            MyApplicationTheme {
                val state = rememberTurkeyMapState(initialSelectedPlate = 34)
                TurkeyMap(
                    state = state,
                    provinceFill = { plate ->
                        if (plate in setOf(6, 16, 34, 35, 42)) Color(0xFFFFD700)
                        else Color(0xFF242C3D)
                    },
                    onProvinceClick = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/turkey_map.png")
    }
}
