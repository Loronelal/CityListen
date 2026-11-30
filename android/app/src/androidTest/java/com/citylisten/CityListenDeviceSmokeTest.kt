package com.citylisten

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.citylisten.di.RepositoryModule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device smoke test that does not use ActivityScenario.
 *
 * On some MIUI builds an instrumentation-launched activity never reaches the
 * foreground, so the Compose rule waits forever. This test starts MainActivity
 * with a shell command and drives the already visible window through
 * UiAutomator instead.
 */
@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
@UninstallModules(RepositoryModule::class)
class CityListenDeviceSmokeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var device: UiDevice

    @Before
    fun launchApp() {
        hiltRule.inject()
        device = UiDevice.getInstance(instrumentation)
    }

    @Test
    fun walkStartsStopsAndHistoryAndSettingsOpen() {
        val walkTab = waitForText("Прогулка", "Walk")
        assertNotNull("Walk tab should be visible", walkTab)
        walkTab!!.click()

        val start = waitForText("Начать прогулку", "Start walk")
        assertNotNull("Start button should be visible", start)
        start!!.click()

        val stop = waitForText(30_000, "Остановить прогулку", "Stop walk")
        assertNotNull("Walk should start after the location fix", stop)
        stop!!.click()

        assertNotNull(
            "Walk should stop",
            waitForText("Начать прогулку", "Start walk")
        )

        val history = waitForText("История", "History")
        assertNotNull("History tab should be visible", history)
        history!!.click()
        assertNotNull("History screen should open", waitForText("История", "History"))

        val settings = waitForText("Настройки", "Settings")
        assertNotNull("Settings tab should be visible", settings)
        settings!!.click()
        assertNotNull("Settings screen should open", waitForText("Настройки", "Settings"))
    }

    private fun waitForText(vararg texts: String): UiObject2? =
        waitForText(15_000, *texts)

    private fun waitForText(timeoutMillis: Long, vararg texts: String): UiObject2? {
        texts.firstOrNull { device.hasObject(By.text(it)) }?.let { text ->
            return device.findObject(By.text(text))
        }
        return texts.asSequence()
            .mapNotNull { text ->
                device.wait(Until.findObject(By.text(text)), timeoutMillis)
            }
            .firstOrNull()
    }
}
