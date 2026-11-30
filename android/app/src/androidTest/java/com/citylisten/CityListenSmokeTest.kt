package com.citylisten

import android.Manifest
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.citylisten.di.RepositoryModule
import com.citylisten.testing.TEST_POINT
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.osmdroid.views.MapView
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
@UninstallModules(RepositoryModule::class)
class CityListenSmokeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun grantLocationPermission() {
        hiltRule.inject()
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        uiAutomation.grantRuntimePermission(
            "com.citylisten",
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        uiAutomation.grantRuntimePermission(
            "com.citylisten",
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    @Test
    fun mainScreensOpenAndMapRendersTiles() {
        try {
            waitForAnyText("Прогулка", "Walk")
        } catch (error: Throwable) {
            throw AssertionError(
                "Unexpected screen: ${composeRule.onRoot().printToString()}",
                error
            )
        }
        clickNavigation("Карта", "Map")

        waitForAnyText("Карта", "Map")
        waitForText("© OpenStreetMap")
        assertTrue(
            "The map should show a real location button",
            waitForAnyContentDescription("Показать моё местоположение", "Show my location")
        )

        val location = TEST_POINT
        waitForMapCenter(location.latitude, location.longitude)

        // Pan away, then check that the location button returns the camera.
        composeRule.runOnUiThread {
            findMapView(composeRule.activity.window.decorView)
                ?.controller
                ?.setCenter(org.osmdroid.util.GeoPoint(0.0, 0.0))
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val center = mapCenter() ?: return@waitUntil false
            abs(center.first) < 0.5 && abs(center.second) < 0.5
        }
        clickContentDescription("Показать моё местоположение", "Show my location")
        waitForMapCenter(location.latitude, location.longitude)

        Thread.sleep(MAP_TILE_WAIT_MILLIS)
        val screenshot = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .takeScreenshot()
        val colors = mutableSetOf<Int>()
        for (x in 30 until screenshot.width step 30) {
            for (y in 350 until screenshot.height - 450 step 30) {
                colors += screenshot.getPixel(x, y)
            }
        }
        assertTrue("The map should render OSM tiles, colors=${colors.size}", colors.size > 100)
    }

    @Test
    fun walkStartsStopsAndHistoryAndSettingsOpen() {
        clickText("Начать прогулку", "Start walk")
        assertTrue(
            "Walking should start after the location fix",
            waitForAnyText(30_000L, "Остановить прогулку", "Stop walk")
        )
        clickText(30_000L, "Остановить прогулку", "Stop walk")
        assertTrue(waitForAnyText("Начать прогулку", "Start walk"))

        clickNavigation("История", "History")
        waitForAnyText("История", "History")

        clickNavigation("Настройки", "Settings")
        waitForAnyText("Настройки", "Settings")
    }

    private fun waitForMapCenter(
        latitude: Double,
        longitude: Double,
        timeoutMillis: Long = 10_000
    ) {
        composeRule.waitUntil(timeoutMillis) {
            val center = mapCenter() ?: return@waitUntil false
            abs(center.first - latitude) < 0.005 &&
                abs(center.second - longitude) < 0.005
        }
    }

    private fun mapCenter(): Pair<Double, Double>? = composeRule.runOnUiThread {
        findMapView(composeRule.activity.window.decorView)?.mapCenter?.let {
            it.latitude to it.longitude
        }
    }

    private fun findMapView(view: View): MapView? {
        if (view is MapView) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findMapView(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun clickNavigation(vararg labels: String) {
        waitForAnyText(*labels)
        val label = labels.first { hasText(it) }
        composeRule.onAllNodesWithText(label)
            .filter(hasClickAction())
            .onFirst()
            .performClick()
    }

    private fun clickText(vararg labels: String) = clickText(15_000L, *labels)

    private fun clickText(timeoutMillis: Long, vararg labels: String) {
        waitForAnyText(timeoutMillis, *labels)
        val label = labels.first { hasText(it) }
        composeRule.onAllNodesWithText(label)
            .filter(hasClickAction())
            .onFirst()
            .performClick()
    }

    private fun clickContentDescription(vararg descriptions: String) {
        waitForAnyContentDescription(*descriptions)
        val description = descriptions.first { hasContentDescription(it) }
        composeRule.onAllNodesWithContentDescription(description)
            .onFirst()
            .performClick()
    }

    private fun hasText(text: String): Boolean =
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun hasContentDescription(description: String): Boolean =
        composeRule.onAllNodesWithContentDescription(description)
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun waitForAnyText(vararg labels: String): Boolean =
        waitForAnyText(15_000L, *labels)

    private fun waitForAnyText(timeoutMillis: Long, vararg labels: String): Boolean {
        composeRule.waitUntil(timeoutMillis) { labels.any { hasText(it) } }
        return true
    }

    private fun waitForText(text: String, timeoutMillis: Long = 15_000): Boolean {
        composeRule.waitUntil(timeoutMillis) { hasText(text) }
        return true
    }

    private fun waitForAnyContentDescription(vararg descriptions: String): Boolean = runCatching {
        composeRule.waitUntil(20_000) { descriptions.any { hasContentDescription(it) } }
        true
    }.getOrDefault(false)

    private companion object {
        const val MAP_TILE_WAIT_MILLIS = 4_000L
    }
}
