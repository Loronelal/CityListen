package com.citylisten

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.citylisten.domain.model.Address
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.TtsState
import com.citylisten.presentation.R as Strings
import com.citylisten.presentation.history.HistoryDay
import com.citylisten.presentation.history.HistoryScreen
import com.citylisten.presentation.history.HistoryUiState
import com.citylisten.presentation.map.MapScreen
import com.citylisten.presentation.map.MapUiState
import com.citylisten.presentation.onboarding.OnboardingScreen
import com.citylisten.presentation.permission.PermissionDeniedScreen
import com.citylisten.presentation.permission.PermissionScreen
import com.citylisten.presentation.profile.ProfileScreen
import com.citylisten.presentation.profile.ProfileUiState
import com.citylisten.presentation.settings.SettingsScreen
import com.citylisten.presentation.settings.SettingsUiState
import com.citylisten.presentation.story.StoryScreen
import com.citylisten.presentation.story.StoryUiState
import com.citylisten.presentation.ui.UiError
import com.citylisten.presentation.ui.theme.CityListenTheme
import com.citylisten.presentation.walk.WalkAddressUiState
import com.citylisten.presentation.walk.WalkError
import com.citylisten.presentation.walk.WalkLocationUiState
import com.citylisten.presentation.walk.WalkPlaceUiState
import com.citylisten.presentation.walk.WalkScreen
import com.citylisten.presentation.walk.WalkUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CityListenScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val story = Story(
        id = "story-1",
        placeId = "osm:node/1",
        title = "Парк имени 1 Мая",
        text = "Парк появился в городе как место для прогулок и отдыха.",
        language = "ru",
        createdAt = Instant.parse("2026-11-29T12:00:00Z"),
        location = GeoPoint(56.3108606, 43.9334479)
    )
    private val place = Place(
        id = "osm:node/1",
        name = "Парк имени 1 Мая",
        type = PlaceType.PARK,
        location = GeoPoint(56.3108606, 43.9334479)
    )
    private val address = Address(
        displayName = "улица Ленина, 1, Нижний Новгород",
        road = "улица Ленина",
        houseNumber = "1",
        city = "Нижний Новгород"
    )

    @Test
    fun onboardingShowsIntroAndStartsWalk() {
        var started = false
        setScreen {
            OnboardingScreen(onStartWalk = { started = true })
        }

        composeRule.onNodeWithText(text(Strings.string.onboarding_title)).assertExists()
        composeRule.onNodeWithText(text(Strings.string.onboarding_start)).performClick()

        assertTrue(started)
    }

    @Test
    fun permissionScreenAllowsAndSkips() {
        var allowed = false
        var skipped = false
        setScreen {
            PermissionScreen(
                onAllow = { allowed = true },
                onSkip = { skipped = true }
            )
        }

        composeRule.onNodeWithText(text(Strings.string.permission_allow)).performClick()
        composeRule.onNodeWithText(text(Strings.string.permission_not_now)).performClick()

        assertTrue(allowed)
        assertTrue(skipped)
    }

    @Test
    fun permissionDeniedScreenRetries() {
        var retried = false
        setScreen {
            PermissionDeniedScreen(
                canAskAgain = true,
                onOpenSettings = {},
                onRetry = { retried = true },
                onBack = {}
            )
        }

        composeRule.onNodeWithText(text(Strings.string.permission_retry)).performClick()

        assertTrue(retried)
    }

    @Test
    fun permissionDeniedScreenOpensSettingsWhenPermanent() {
        var opened = false
        setScreen {
            PermissionDeniedScreen(
                canAskAgain = false,
                onOpenSettings = { opened = true },
                onRetry = {},
                onBack = {}
            )
        }

        composeRule
            .onNodeWithText(text(Strings.string.permission_open_settings))
            .performClick()

        assertTrue(opened)
    }

    @Test
    fun walkScreenShowsStoryAndStopsWalk() {
        var stopped = false
        setScreen {
            WalkScreen(
                uiState = WalkUiState.Content(story, locationConsent = true),
                locationState = WalkLocationUiState(
                    isWalking = true,
                    point = GeoPoint(56.3108606, 43.9334479)
                ),
                addressState = WalkAddressUiState.Content(address),
                placeState = WalkPlaceUiState.Ready(place, story),
                narrationState = TtsState.IDLE,
                onRetry = {},
                onRetryAddress = {},
                onRetryPlace = {},
                onPlayStory = {},
                onPauseStory = {},
                onResumeStory = {},
                onStopStory = {},
                onStartWalk = {},
                onStopWalk = { stopped = true }
            )
        }

        composeRule.onNodeWithText(story.title).assertExists()
        composeRule.onNodeWithText(text(Strings.string.walk_stop)).performClick()

        assertTrue(stopped)
    }

    @Test
    fun walkScreenShowsEmptyPlaceHint() {
        setScreen {
            WalkScreen(
                uiState = WalkUiState.Empty(locationConsent = true),
                locationState = WalkLocationUiState(isWalking = true),
                addressState = WalkAddressUiState.Idle,
                placeState = WalkPlaceUiState.Empty,
                narrationState = TtsState.IDLE,
                onRetry = {},
                onRetryAddress = {},
                onRetryPlace = {},
                onPlayStory = {},
                onPauseStory = {},
                onResumeStory = {},
                onStopStory = {},
                onStartWalk = {},
                onStopWalk = {}
            )
        }

        composeRule
            .onNodeWithText(text(Strings.string.walk_place_empty_title))
            .assertExists()
    }

    @Test
    fun walkScreenShowsNetworkError() {
        setScreen {
            WalkScreen(
                uiState = WalkUiState.Error(WalkError.NETWORK),
                locationState = WalkLocationUiState(),
                addressState = WalkAddressUiState.Idle,
                placeState = WalkPlaceUiState.Idle,
                narrationState = TtsState.IDLE,
                onRetry = {},
                onRetryAddress = {},
                onRetryPlace = {},
                onPlayStory = {},
                onPauseStory = {},
                onResumeStory = {},
                onStopStory = {},
                onStartWalk = {},
                onStopWalk = {}
            )
        }

        composeRule
            .onAllNodesWithText(text(Strings.string.walk_error_network))
            .onFirst()
            .assertExists()
    }

    @Test
    fun mapScreenShowsEmptyStateAndRefreshes() {
        var retried = false
        setScreen {
            MapScreen(
                uiState = MapUiState.Empty,
                onBack = {},
                onRetry = { retried = true },
                onOpenStory = {}
            )
        }

        composeRule.onNodeWithText(text(Strings.string.map_empty_title)).assertExists()
        composeRule.onNodeWithText(text(Strings.string.map_refresh)).performClick()

        assertTrue(retried)
    }

    @Test
    fun mapScreenShowsErrorAndRetries() {
        var retried = false
        setScreen {
            MapScreen(
                uiState = MapUiState.Error(UiError.NETWORK),
                onBack = {},
                onRetry = { retried = true },
                onOpenStory = {}
            )
        }

        composeRule.onNodeWithText(text(Strings.string.map_error_title)).assertExists()
        composeRule.onNodeWithText(text(Strings.string.action_retry)).performClick()

        assertTrue(retried)
    }

    @Test
    fun historyScreenShowsEmptyStateAndStartsWalk() {
        var started = false
        setScreen {
            HistoryScreen(
                uiState = HistoryUiState.Empty,
                onBack = {},
                onRetry = {},
                onOpenStory = {},
                onStartWalk = { started = true }
            )
        }

        composeRule.onNodeWithText(text(Strings.string.history_empty_title)).assertExists()
        composeRule.onNodeWithText(text(Strings.string.walk_start)).performClick()

        assertTrue(started)
    }

    @Test
    fun historyScreenShowsStoryAndOpensIt() {
        var openedId: String? = null
        setScreen {
            HistoryScreen(
                uiState = HistoryUiState.Content(
                    listOf(HistoryDay(LocalDate.now(), listOf(story)))
                ),
                onBack = {},
                onRetry = {},
                onOpenStory = { openedId = it },
                onStartWalk = {}
            )
        }

        composeRule.onNodeWithText(story.title).performClick()

        assertTrue(openedId == story.id)
    }

    @Test
    fun settingsScreenChangesLanguageThemeAndLocation() {
        var language: String? = null
        var theme: com.citylisten.domain.model.ThemeMode? = null
        var locationClicked = false
        setScreen {
            SettingsScreen(
                uiState = SettingsUiState(
                    isLoading = false,
                    language = "ru",
                    locationConsent = true,
                    profileName = "Анна"
                ),
                appVersion = "1.0",
                onBack = {},
                onOpenProfile = {},
                onLocationClick = { locationClicked = true },
                onLanguageChange = { language = it },
                onThemeChange = { theme = it }
            )
        }

        composeRule
            .onNodeWithText(text(Strings.string.settings_language_en))
            .performClick()
        composeRule
            .onNodeWithText(text(Strings.string.settings_theme_dark))
            .performClick()
        composeRule
            .onNodeWithText(text(Strings.string.settings_location_on))
            .performClick()

        assertTrue(language == "en")
        assertTrue(theme == com.citylisten.domain.model.ThemeMode.DARK)
        assertTrue(locationClicked)
    }

    @Test
    fun profileScreenShowsValidationErrorAndSaves() {
        var saved = false
        setScreen {
            ProfileScreen(
                uiState = ProfileUiState(
                    isLoading = false,
                    displayName = "А",
                    error = "too short",
                    errorCode = "TOO_SHORT"
                ),
                onBack = {},
                onNameChange = {},
                onSave = { saved = true }
            )
        }

        composeRule
            .onNodeWithText(text(Strings.string.profile_error_too_short))
            .assertExists()
        composeRule.onNodeWithText(text(Strings.string.profile_save)).performClick()

        assertTrue(saved)
    }

    @Test
    fun storyScreenShowsContentAndPlaysIt() {
        var played = false
        setScreen {
            StoryScreen(
                uiState = StoryUiState.Content(story),
                onBack = {},
                onPlayStory = { played = true }
            )
        }

        composeRule.onNodeWithText(story.title).assertExists()
        composeRule
            .onNodeWithText(text(Strings.string.story_action_listen))
            .performClick()

        assertTrue(played)
    }

    @Test
    fun storyScreenShowsNotFound() {
        setScreen {
            StoryScreen(
                uiState = StoryUiState.NotFound,
                onBack = {}
            )
        }

        composeRule
            .onNodeWithText(text(Strings.string.story_not_found_title))
            .assertExists()
    }

    private fun setScreen(content: @Composable () -> Unit) {
        composeRule.setContent {
            CityListenTheme {
                Surface(content = content)
            }
        }
    }

    private fun text(id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
