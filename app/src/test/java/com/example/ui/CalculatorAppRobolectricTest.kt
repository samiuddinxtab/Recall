package com.example.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.BuildConfig
import com.example.data.CalculatorDatabase
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.domain.AppSettings
import com.example.domain.CalculatorEngine
import com.example.domain.DecimalPrecision
import com.example.domain.HistoryAutoDelete
import com.example.domain.OneHandedSide
import com.example.domain.SecondaryKeyAction
import com.example.domain.SeparatorStyle
import com.example.domain.ThemeMode
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.ClipboardHelper
import com.example.ui.components.ExternalIntentHelper
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.SoundOutputStatus
import com.example.ui.components.TactileEffect
import com.example.ui.components.TactileFeedbackBackend
import com.example.ui.components.TactileFeedbackController
import com.example.ui.theme.CalculatorTheme
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [36],
    qualifiers = "w411dp-h891dp-mdpi",
    shadows = [ShadowNoOpMagnifier::class]
)
class CalculatorAppRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: CalculatorDatabase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: CalculatorViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CalculatorDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        settingsRepository = SettingsRepository(context)
        viewModelStore = ViewModelStore()
        viewModel = CalculatorViewModel(
            engine = CalculatorEngine(),
            historyRepository = HistoryRepository(database.historyDao()),
            settingsRepository = settingsRepository,
            savedStateHandle = SavedStateHandle()
        )
        viewModelStore.put("calc", viewModel)
        // Ensure clean state before each test
        viewModel.onAction(CalculatorAction.ClearAll)
        viewModel.onAction(CalculatorAction.MemoryClear)
        viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.SYSTEM))
        viewModel.onAction(CalculatorAction.SetUseVectorKeycapGlyphs(true))
        viewModel.onAction(CalculatorAction.SetSeparateDecimalKey(false))
        viewModel.onAction(CalculatorAction.SetMemoryPulseEnabled(true))
        viewModel.onAction(CalculatorAction.SetOneHandedMode(false))
        viewModel.onAction(CalculatorAction.SetOneHandedSide(OneHandedSide.RIGHT))
        viewModel.onAction(CalculatorAction.SetOneHandedScale(AppSettings.DEFAULT_ONE_HANDED_SCALE))
        viewModel.onAction(CalculatorAction.SetDecimalPrecision(DecimalPrecision.UP_TO_2))
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.INDIAN))
        viewModel.onAction(CalculatorAction.SetSecondaryKeyAction(SecondaryKeyAction.PARENTHESES))
        viewModel.onAction(CalculatorAction.SetOnboardingCompleted(true))
        viewModel.onAction(CalculatorAction.SetOneHandedTipSeen(true))
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        database.close()
    }

    @Test
    fun basicAddition_displaysResult() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()

        assertEquals("5", viewModel.uiState.value.displayResult)
        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("5")
    }

    @Test
    fun doubleTapEqualsWhenEmpty_entersSwitchesAndExitsOneHandedMode() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        assertEquals("Expected empty expression before double-tap", "", viewModel.uiState.value.rawExpression)
        assertFalse("Expected no displayed result before double-tap", viewModel.uiState.value.isResultDisplayed)

        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected one-handed mode to activate (state=${viewModel.uiState.value.rawExpression}, res=${viewModel.uiState.value.isResultDisplayed}, err=${viewModel.uiState.value.error})",
            viewModel.uiState.value.isOneHandedMode
        )
        composeTestRule.onNodeWithTag("one_handed_exit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_switch_side_button").assertIsDisplayed()

        // Switch from right to left side
        composeTestRule.onNodeWithTag("one_handed_switch_side_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(OneHandedSide.LEFT, viewModel.uiState.value.settings.oneHandedSide)

        // Exit via Full screen pill button
        composeTestRule.onNodeWithTag("one_handed_exit_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse("Expected one-handed mode to exit", viewModel.uiState.value.isOneHandedMode)
    }

    @Test
    fun doubleTapEqualsDuringCalculation_repeatsOperationWithoutEnteringOneHandedMode() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()

        assertFalse("Repeated = during active math must not trigger one-handed mode", viewModel.uiState.value.isOneHandedMode)
        assertEquals("11", viewModel.uiState.value.displayResult)
    }

    @Test
    fun memoryAddAndChipRecall_worksEndToEnd() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_4").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_m_plus").performClick()
        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("memory_indicator_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("memory_indicator_chip").performClick()
        composeTestRule.waitForIdle()

        assertEquals("42", viewModel.uiState.value.rawExpression)
    }

    @Test
    fun settings_selectBraunTheme_updatesThemeMode() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("setting_theme_row").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_option_braun").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.BRAUN, viewModel.uiState.value.settings.themeMode)

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    fun setOneHandedScale_clampsWithinBounds() {
        viewModel.onAction(CalculatorAction.SetOneHandedScale(0.20f))
        assertEquals(AppSettings.MIN_ONE_HANDED_SCALE, viewModel.uiState.value.settings.oneHandedScale, 0.0001f)

        viewModel.onAction(CalculatorAction.SetOneHandedScale(1.50f))
        assertEquals(AppSettings.MAX_ONE_HANDED_SCALE, viewModel.uiState.value.settings.oneHandedScale, 0.0001f)

        viewModel.onAction(CalculatorAction.SetOneHandedScale(0.65f))
        assertEquals(0.65f, viewModel.uiState.value.settings.oneHandedScale, 0.0001f)
    }

    @Test
    fun oneHandedMode_dragResizeHandleAndDoubleTapReset_updatesAndPersistsScale() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Enter one-handed mode via double-tap "="
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()

        val handle = composeTestRule.onNodeWithTag("one_handed_resize_handle")
        handle.assertIsDisplayed()

        // Docked RIGHT: dragging the top-left corner inward (down-right) shrinks the window
        handle.performTouchInput {
            swipe(
                start = center,
                end = center + Offset(x = 80f, y = 100f),
                durationMillis = 250
            )
        }
        composeTestRule.waitForIdle()
        val shrunkScale = viewModel.uiState.value.settings.oneHandedScale
        assertTrue(
            "Expected window to shrink below default (${AppSettings.DEFAULT_ONE_HANDED_SCALE}), got $shrunkScale",
            shrunkScale < AppSettings.DEFAULT_ONE_HANDED_SCALE
        )

        // Exit and re-enter: preferred scale stays preserved
        composeTestRule.onNodeWithTag("one_handed_exit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertEquals(shrunkScale, viewModel.uiState.value.settings.oneHandedScale, 0.001f)

        // Dragging outward (up-left) enlarges the window
        composeTestRule.onNodeWithTag("one_handed_resize_handle").performTouchInput {
            swipe(
                start = center,
                end = center + Offset(x = -120f, y = -160f),
                durationMillis = 250
            )
        }
        composeTestRule.waitForIdle()
        val enlargedScale = viewModel.uiState.value.settings.oneHandedScale
        assertTrue(
            "Expected window to enlarge above $shrunkScale, got $enlargedScale",
            enlargedScale > shrunkScale
        )

        // Double-tapping the corner grip resets to default scale
        composeTestRule.onNodeWithTag("one_handed_resize_handle").performTouchInput {
            doubleClick()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            AppSettings.DEFAULT_ONE_HANDED_SCALE,
            viewModel.uiState.value.settings.oneHandedScale,
            0.001f
        )
    }

    @Test
    fun oneHandedMode_openAndCloseHistory_staysInsideOneHandedWindow() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Enter one-handed mode and resize to a custom scale
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        viewModel.onAction(CalculatorAction.SetOneHandedScale(0.68f))
        composeTestRule.waitForIdle()

        assertTrue(viewModel.uiState.value.isOneHandedMode)

        // Swipe down on the calculation display to open History
        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipe(
                start = center + Offset(0f, -40f),
                end = center + Offset(0f, 140f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()

        // History is open AND still lives inside the glowing one-handed window
        composeTestRule.onNodeWithTag("history_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_frame").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_resize_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_exit_button").assertIsDisplayed()
        assertTrue(viewModel.uiState.value.isOneHandedMode)
        assertEquals(0.68f, viewModel.uiState.value.settings.oneHandedScale, 0.001f)

        // Close History via close button: one-handed mode remains active
        composeTestRule.onNodeWithTag("history_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
        assertTrue("Closing history must not exit one-handed mode", viewModel.uiState.value.isOneHandedMode)
        assertEquals(0.68f, viewModel.uiState.value.settings.oneHandedScale, 0.001f)

        // Open History again via swipe-down, then swipe up on header to close while staying in one-handed mode
        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipe(
                start = center + Offset(0f, -40f),
                end = center + Offset(0f, 160f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_header").performTouchInput {
            swipe(
                start = center,
                end = center + Offset(0f, -180f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
        assertTrue("Swiping history closed must not exit one-handed mode", viewModel.uiState.value.isOneHandedMode)
    }

    @Test
    fun oneHandedMode_openSettings_staysInsideOneHandedWindow() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Enter one-handed mode
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isOneHandedMode)

        // Open Settings from inside one-handed mode
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_frame").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_resize_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_exit_button").assertIsDisplayed()
        assertTrue("Opening settings must not exit one-handed mode", viewModel.uiState.value.isOneHandedMode)

        // Navigate back from Settings: calculator returns still inside one-handed mode
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
        assertTrue("Closing settings must not exit one-handed mode", viewModel.uiState.value.isOneHandedMode)
    }

    @Test
    fun normalMode_swipeUpOnHistory_closesEmptyAndPopulatedHistory() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Empty history: open via swipe-down on display
        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipe(
                start = center + Offset(0f, -40f),
                end = center + Offset(0f, 160f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_panel").assertIsDisplayed()

        // Swiping down on history must NOT close it
        composeTestRule.onNodeWithTag("history_empty_state").performTouchInput {
            swipe(
                start = center,
                end = center + Offset(0f, 200f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_panel").assertIsDisplayed()

        // Swiping up on empty history closes it
        composeTestRule.onNodeWithTag("history_empty_state").performTouchInput {
            swipe(
                start = center,
                end = center + Offset(0f, -200f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()

        // Populated history: add a calculation, open history, swipe up on history_list at bottom to close
        composeTestRule.onNodeWithTag("key_7").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_8").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipe(
                start = center + Offset(0f, -40f),
                end = center + Offset(0f, 160f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("history_list").performTouchInput {
            swipe(
                start = center,
                end = center + Offset(0f, -240f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    fun freshInstall_welcomePersonalizeAndSkip_updatesPreferencesLive() {
        viewModel.onAction(CalculatorAction.SetOnboardingCompleted(false))
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("onboarding_welcome_card").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("onboarding_welcome_card").assertIsDisplayed()

        // Pick Braun palette and Left hand preference live
        composeTestRule.onNodeWithTag("onboarding_theme_braun").performClick()
        composeTestRule.onNodeWithTag("onboarding_hand_left").performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.BRAUN, viewModel.uiState.value.settings.themeMode)
        assertEquals(OneHandedSide.LEFT, viewModel.uiState.value.settings.oneHandedSide)

        // Skip dismisses onboarding permanently
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.settings.hasCompletedOnboarding)
        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    fun freshInstall_startTourAndTryOneHanded_walksCoachMarksAndEntersOneHandedMode() {
        viewModel.onAction(CalculatorAction.SetOnboardingCompleted(false))
        viewModel.onAction(CalculatorAction.SetOneHandedTipSeen(false))
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("onboarding_start_tour_button").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("onboarding_start_tour_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(viewModel.uiState.value.settings.hasCompletedOnboarding)
        composeTestRule.onNodeWithTag("coach_mark_tooltip").assertIsDisplayed()

        // Advance Step 1 (Display) -> Step 2 (Memory row) -> Step 3 (Equals with Try action)
        composeTestRule.onNodeWithTag("coach_mark_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("coach_mark_next_button").performClick()
        composeTestRule.waitForIdle()

        // Tap "Try one-handed" to complete an immediate meaningful action
        composeTestRule.onNodeWithTag("coach_mark_try_action").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Try one-handed CTA should activate one-handed mode", viewModel.uiState.value.isOneHandedMode)

        // Contextual resize tip appears once after entering one-handed mode
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("coach_mark_tooltip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("coach_mark_next_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.settings.hasSeenOneHandedTip)
    }

    @Test
    fun historyEmptyState_trySampleCalculation_closesHistoryAndLoadsSample() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipe(
                start = center + Offset(0f, -40f),
                end = center + Offset(0f, 160f),
                durationMillis = 200
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_empty_try_sample_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
        assertEquals("24×15", viewModel.uiState.value.rawExpression)
        assertEquals("360", viewModel.uiState.value.livePreview)
    }

    @Test
    fun settings_replayQuickTour_opensSpotlightWalkthrough() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_replay_tour_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("coach_mark_tooltip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("coach_mark_skip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    fun pasteOverErrorState_replacesExpressionInsteadOfAppending() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        viewModel.onAction(CalculatorAction.Digit('5'))
        viewModel.onAction(CalculatorAction.Operator('÷'))
        viewModel.onAction(CalculatorAction.Digit('0'))
        viewModel.onAction(CalculatorAction.Equals)
        composeTestRule.waitForIdle()

        assertEquals(com.example.domain.CalculationError.DIVIDE_BY_ZERO, viewModel.uiState.value.error)

        viewModel.onAction(CalculatorAction.PasteText("12+3"))
        composeTestRule.waitForIdle()

        assertEquals(com.example.domain.CalculationError.NONE, viewModel.uiState.value.error)
        assertEquals("12+3", viewModel.uiState.value.rawExpression)
        assertEquals("15", viewModel.uiState.value.livePreview)
    }

    @Test
    fun settings_openAboutAndLicensesDialog_displaysVersionPrivacyAndReturnsToSettings() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_about_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_version_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_privacy_badge").assertIsDisplayed()

        composeTestRule.onNodeWithTag("about_licenses_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("about_licenses_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("about_licenses_close_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("about_licenses_dialog").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("about_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    }

    @Test
    fun about_upiSupport_showsQrCopiesVpaAndLaunchesCleanUpiIntent() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("action_open_about").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_support_upi_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_upi_dialog").assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("about_upi_qr_image").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("about_upi_qr_image").assertIsDisplayed()

        // Verify Open App launches clean static UPI URI (pa, pn, cu without tn)
        composeTestRule.onNodeWithTag("about_upi_open_app_button").performClick()
        composeTestRule.waitForIdle()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals("upi", startedIntent.data?.scheme)
        assertEquals("pay", startedIntent.data?.host)
        assertEquals("samiuddin.own@indie", startedIntent.data?.getQueryParameter("pa"))
        assertEquals("Samiuddin", startedIntent.data?.getQueryParameter("pn"))
        assertEquals("INR", startedIntent.data?.getQueryParameter("cu"))
        assertEquals(null, startedIntent.data?.getQueryParameter("tn"))

        // Verify Copy UPI ID copies VPA and dismisses dialog
        composeTestRule.onNodeWithTag("about_upi_copy_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("samiuddin.own@indie", ClipboardHelper.readText(app))
        assertEquals(0, composeTestRule.onAllNodesWithTag("about_upi_dialog").fetchSemanticsNodes().size)

        // Verify ActivityNotFoundException fallback copies VPA and reports message
        var snackbarMessage: String? = null
        val noUpiAppContext = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("No UPI app installed")
            }
        }
        ExternalIntentHelper.launchUpiTip(
            context = noUpiAppContext,
            onFallbackCopied = { snackbarMessage = it }
        )

        assertEquals("UPI ID copied to clipboard", snackbarMessage)
    }

    @Test
    fun settings_decimalPrecisionWholeAndThreeDecimals_roundsFormattedResult() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // 100 ÷ 3 defaults to UP_TO_2 ("33.33")
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_00").performClick()
        composeTestRule.onNodeWithTag("key_divide").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertEquals("33.33", viewModel.uiState.value.displayResult)

        // Switch to Whole numbers (0 decimals) -> "33"
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_precision_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("precision_option_whole").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(DecimalPrecision.WHOLE, viewModel.uiState.value.settings.decimalPrecision)
        assertEquals("33", viewModel.uiState.value.displayResult)

        // Switch to Up to 3 decimals -> "33.333"
        composeTestRule.onNodeWithTag("setting_precision_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("precision_option_up_to_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(DecimalPrecision.UP_TO_3, viewModel.uiState.value.settings.decimalPrecision)
        assertEquals("33.333", viewModel.uiState.value.displayResult)
    }

    @Test
    fun oneHandedMode_openAbout_staysInsideOneHandedWindowAndReturnsToSettings() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isOneHandedMode)

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("action_open_about").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_frame").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_resize_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("one_handed_exit_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("about_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        assertTrue(viewModel.uiState.value.isOneHandedMode)
    }

    @Test
    fun memoryChip_matchesDisplayPrecisionAndSeparators_andRetainsFullInternalPrecision() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Evaluate 1 ÷ 3 and store in memory
        viewModel.onAction(CalculatorAction.Digit('1'))
        viewModel.onAction(CalculatorAction.Operator('÷'))
        viewModel.onAction(CalculatorAction.Digit('3'))
        viewModel.onAction(CalculatorAction.Equals)
        viewModel.onAction(CalculatorAction.MemoryAdd)
        composeTestRule.waitForIdle()

        // Chip formatting must match main calculation display across every precision mode
        DecimalPrecision.entries.forEach { precision ->
            viewModel.onAction(CalculatorAction.SetDecimalPrecision(precision))
            composeTestRule.waitForIdle()
            val s = viewModel.uiState.value
            assertEquals(
                "Memory chip mismatch for precision=$precision",
                s.displayResult,
                s.formattedMemory
            )
        }

        // Internal BigDecimal precision stays exact even when displayed rounded under WHOLE
        viewModel.onAction(CalculatorAction.MemoryClear)
        viewModel.onAction(CalculatorAction.SetDecimalPrecision(DecimalPrecision.WHOLE))
        repeat(3) {
            viewModel.onAction(CalculatorAction.ClearAll)
            viewModel.onAction(CalculatorAction.Digit('1'))
            viewModel.onAction(CalculatorAction.Operator('÷'))
            viewModel.onAction(CalculatorAction.Digit('3'))
            viewModel.onAction(CalculatorAction.Equals)
            viewModel.onAction(CalculatorAction.MemoryAdd)
        }
        composeTestRule.waitForIdle()
        assertEquals("1", viewModel.uiState.value.formattedMemory)

        // Separator style applies identically to display result and memory chip
        viewModel.onAction(CalculatorAction.MemoryClear)
        viewModel.onAction(CalculatorAction.ClearAll)
        viewModel.onAction(CalculatorAction.SetDecimalPrecision(DecimalPrecision.FIXED_2))
        viewModel.onAction(CalculatorAction.PasteText("123456.78"))
        viewModel.onAction(CalculatorAction.Equals)
        viewModel.onAction(CalculatorAction.MemoryAdd)
        listOf(
            SeparatorStyle.INDIAN,
            SeparatorStyle.COMMA,
            SeparatorStyle.PERIOD,
            SeparatorStyle.SPACE,
            SeparatorStyle.NONE
        ).forEach { style ->
            viewModel.onAction(CalculatorAction.SetSeparatorStyle(style))
            composeTestRule.waitForIdle()
            val s = viewModel.uiState.value
            assertEquals(
                "Memory chip separator mismatch for style=$style",
                s.displayResult,
                s.formattedMemory
            )
        }
    }

    @Test
    fun memoryIndicatorChip_hasNoDotsAndShowsCleanlyWhenNonZero() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithTag("key_mr_active_dot", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("memory_indicator_dot", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("memory_indicator_chip", useUnmergedTree = true).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("key_9").performClick()
        composeTestRule.onNodeWithTag("key_m_plus").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("memory_indicator_chip").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("key_mr_active_dot", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("memory_indicator_dot", useUnmergedTree = true).fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("key_mc").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithTag("memory_indicator_chip", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("key_mr_active_dot", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("memory_indicator_dot", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun settings_optimisticTogglesAndLocaleSync_applyImmediately() {
        viewModel.onAction(CalculatorAction.SetHapticsEnabled(false))
        viewModel.onAction(CalculatorAction.SetSoundEnabled(true))
        viewModel.onAction(CalculatorAction.SetDynamicColor(true))
        viewModel.onAction(CalculatorAction.SetKeepScreenOn(true))
        viewModel.onAction(CalculatorAction.SetHistoryEnabled(false))
        viewModel.onAction(CalculatorAction.SetHistoryAutoDelete(HistoryAutoDelete.DAYS_7))
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.LOCALE))

        val settings = viewModel.uiState.value.settings
        assertFalse(settings.hapticsEnabled)
        assertTrue(settings.soundEnabled)
        assertTrue(settings.dynamicColor)
        assertTrue(settings.keepScreenOn)
        assertFalse(settings.historyEnabled)
        assertEquals(HistoryAutoDelete.DAYS_7, settings.historyAutoDelete)
        assertEquals(SeparatorStyle.LOCALE, settings.separatorStyle)

        viewModel.updateLocale(Locale.GERMANY)
        viewModel.onAction(CalculatorAction.SetDecimalPrecision(DecimalPrecision.FIXED_2))
        viewModel.onAction(CalculatorAction.PasteText("1234.5"))
        viewModel.onAction(CalculatorAction.Equals)
        viewModel.onAction(CalculatorAction.MemoryAdd)
        assertEquals("1.234,50", viewModel.uiState.value.displayResult)
        assertEquals("1.234,50", viewModel.uiState.value.formattedMemory)
    }

    @Test
    fun aboutScreen_privacyBadgeReflectsVibrationPermission() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("action_open_about").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_privacy_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vibration Only", substring = true).assertIsDisplayed()
    }

    @Test
    fun zeroKey_tapEntersZero_longPressEntersDecimalPoint() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithTag("key_decimal").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("key_0").performClick()
        composeTestRule.waitForIdle()
        assertEquals("0", viewModel.uiState.value.rawExpression)

        composeTestRule.onNodeWithTag("key_0").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        assertEquals("0.", viewModel.uiState.value.rawExpression)

        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.waitForIdle()
        assertEquals("0.5", viewModel.uiState.value.rawExpression)
    }

    @Test
    fun secondaryKey_defaultsToParentheses_andSettingsSwitchesToPlusMinus() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Default slot is smart parentheses ( )
        composeTestRule.onNodeWithTag("key_parentheses").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("key_plus_minus").fetchSemanticsNodes().size)

        // (2+3)×4 = 20
        composeTestRule.onNodeWithTag("key_parentheses").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_parentheses").performClick()
        composeTestRule.onNodeWithTag("key_multiply").performClick()
        composeTestRule.onNodeWithTag("key_4").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertEquals("20", viewModel.uiState.value.displayResult)

        // Switch Extra keypad key to +/− in Settings
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_secondary_key_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secondary_key_option_plus_minus").performClick()
        composeTestRule.waitForIdle()
        assertEquals(SecondaryKeyAction.PLUS_MINUS, viewModel.uiState.value.settings.secondaryKeyAction)

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_plus_minus").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("key_parentheses").fetchSemanticsNodes().size)

        // Negate displayed result: 20 -> −20 -> 20
        composeTestRule.onNodeWithTag("key_plus_minus").performClick()
        composeTestRule.waitForIdle()
        assertEquals("−20", viewModel.uiState.value.rawExpression)
        composeTestRule.onNodeWithTag("key_plus_minus").performClick()
        composeTestRule.waitForIdle()
        assertEquals("20", viewModel.uiState.value.rawExpression)

        // 5 + (−3) = 2
        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_plus_minus").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertEquals("2", viewModel.uiState.value.displayResult)
    }

    @Test
    fun clearKey_showsAcWhenEmptyAndCWhenActiveOrShowingResult() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Empty state -> AC
        composeTestRule.onNodeWithText("AC").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_clear").assertContentDescriptionEquals("all clear")

        // Typing expression -> C
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("C").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_clear").assertContentDescriptionEquals("clear")

        // Displaying result -> C
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_equals").performClick()
        composeTestRule.waitForIdle()
        assertEquals("8", viewModel.uiState.value.displayResult)
        composeTestRule.onNodeWithText("C").assertIsDisplayed()

        // Clearing returns to AC
        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AC").assertIsDisplayed()
    }

    @Test
    fun memoryKeys_areScaledTo95PercentOfDigitKeys() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        val digitBounds = composeTestRule.onNodeWithTag("key_5").getUnclippedBoundsInRoot()
        val digitW = (digitBounds.right - digitBounds.left).value
        val digitH = (digitBounds.bottom - digitBounds.top).value

        listOf("key_mc", "key_m_plus", "key_m_minus", "key_mr").forEach { tag ->
            val memBounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val memW = (memBounds.right - memBounds.left).value
            val memH = (memBounds.bottom - memBounds.top).value
            assertEquals("$tag width ratio", 0.95f, memW / digitW, 0.03f)
            assertEquals("$tag height ratio", 0.95f, memH / digitH, 0.03f)
        }
    }

    @Test
    fun keypadButtons_fireHapticAndSoundOnTouchDownWithoutDoubleFiringOnRelease() {
        var vibrateCount = 0
        var soundCount = 0
        val actions = mutableListOf<CalculatorAction>()
        val recordingController = TactileFeedbackController(object : TactileFeedbackBackend {
            override fun hasVibrator(): Boolean = true
            override fun vibrate(effect: TactileEffect, fallbackView: android.view.View?) {
                vibrateCount++
            }
            override fun playSound(accent: Boolean) {
                soundCount++
            }
            override fun soundStatus(): SoundOutputStatus = SoundOutputStatus.READY
            override fun release() {}
        })

        composeTestRule.setContent {
            CalculatorTheme {
                CompositionLocalProvider(LocalTactileFeedback provides recordingController) {
                    CalculatorKeypad(
                        decimalSeparator = '.',
                        secondaryKeyAction = SecondaryKeyAction.PARENTHESES,
                        isCalculationEmpty = true,
                        showAllClear = true,
                        hapticsEnabled = true,
                        soundEnabled = true,
                        compactHeight = false,
                        onAction = { actions.add(it) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Press down WITHOUT releasing yet
        composeTestRule.onNodeWithTag("key_5").performTouchInput {
            down(center)
        }
        composeTestRule.waitForIdle()
        assertEquals("Haptic should fire immediately on touch-down", 1, vibrateCount)
        assertEquals("Sound should fire immediately on touch-down", 1, soundCount)
        assertTrue("Digit should only commit on release", actions.isEmpty())

        // Release finger
        composeTestRule.onNodeWithTag("key_5").performTouchInput {
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals("Haptic must not double-fire on release", 1, vibrateCount)
        assertEquals("Sound must not double-fire on release", 1, soundCount)
        assertEquals(listOf(CalculatorAction.Digit('5')), actions)
    }

    @Test
    fun settings_tactileKeycapAndVectorGlyphToggle_enablesOnlyInKeycapThemeAndTogglesRendering() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Switch to Light theme -> vector keycap glyph toggle must be disabled with inactive hint
        viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.LIGHT))
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()

        val toggle = composeTestRule.onNodeWithTag("setting_vector_keycap_glyphs_switch")
        toggle.performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithText("Available in the Tactile Keycap theme").assertIsDisplayed()

        // Select Tactile Keycap from theme dialog -> toggle becomes enabled and defaults to ON
        composeTestRule.onNodeWithTag("setting_theme_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_option_tactile_keycap").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.TACTILE_KEYCAP, viewModel.uiState.value.settings.themeMode)
        assertTrue(viewModel.uiState.value.settings.useVectorKeycapGlyphs)
        toggle.performScrollTo().assertIsEnabled()

        // Return to keypad with vectors ON -> Canvas draws AC (no text node) while contentDescription stays intact
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("key_clear").assertContentDescriptionEquals("all clear")
        assertEquals(0, composeTestRule.onAllNodesWithText("AC").fetchSemanticsNodes().size)

        // Toggle vectors OFF -> rounded Google Sans Flex text legends appear
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_vector_keycap_glyphs_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.settings.useVectorKeycapGlyphs)

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AC").assertIsDisplayed()
        composeTestRule.onNodeWithText("( )").assertIsDisplayed()
    }

    @Test
    fun tactileKeycap_secondaryKeyClearStatesMemoryAndLocaleDecimal_workWithVectorsOnAndOff() {
        viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.TACTILE_KEYCAP))
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        listOf(true, false).forEach { vectorsEnabled ->
            viewModel.onAction(CalculatorAction.SetUseVectorKeycapGlyphs(vectorsEnabled))
            viewModel.onAction(CalculatorAction.ClearAll)
            viewModel.onAction(CalculatorAction.MemoryClear)
            viewModel.updateLocale(Locale.US)
            viewModel.onAction(CalculatorAction.SetSecondaryKeyAction(SecondaryKeyAction.PARENTHESES))
            composeTestRule.waitForIdle()

            // Verify AC -> C transition and ( ) calculation: (10+5)×2 = 30
            composeTestRule.onNodeWithTag("key_clear").assertContentDescriptionEquals("all clear")
            composeTestRule.onNodeWithTag("key_parentheses").performClick()
            composeTestRule.onNodeWithTag("key_1").performClick()
            composeTestRule.onNodeWithTag("key_0").performClick()
            composeTestRule.onNodeWithTag("key_add").performClick()
            composeTestRule.onNodeWithTag("key_5").performClick()
            composeTestRule.onNodeWithTag("key_parentheses").performClick()
            composeTestRule.onNodeWithTag("key_multiply").performClick()
            composeTestRule.onNodeWithTag("key_2").performClick()
            composeTestRule.onNodeWithTag("key_clear").assertContentDescriptionEquals("clear")
            composeTestRule.onNodeWithTag("key_equals").performClick()
            composeTestRule.waitForIdle()
            assertEquals("vectors=$vectorsEnabled", "30", viewModel.uiState.value.displayResult)

            // Memory row add / recall / clear
            composeTestRule.onNodeWithTag("key_m_plus").performClick()
            composeTestRule.onNodeWithTag("key_clear").performClick()
            composeTestRule.onNodeWithTag("key_mr").performClick()
            composeTestRule.waitForIdle()
            assertEquals("vectors=$vectorsEnabled", "30", viewModel.uiState.value.rawExpression)
            composeTestRule.onNodeWithTag("key_mc").performClick()

            // Switch extra key to +/− and verify negation
            viewModel.onAction(CalculatorAction.SetSecondaryKeyAction(SecondaryKeyAction.PLUS_MINUS))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("key_plus_minus").performClick()
            composeTestRule.waitForIdle()
            assertEquals("vectors=$vectorsEnabled", "−30", viewModel.uiState.value.rawExpression)

            // Switch locale to comma decimal (Germany) with LOCALE separator style and test key_0 long-press legend & input
            viewModel.onAction(CalculatorAction.ClearAll)
            viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.LOCALE))
            viewModel.updateLocale(Locale.GERMANY)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("key_0").performClick()
            composeTestRule.onNodeWithTag("key_0").performTouchInput { longClick() }
            composeTestRule.onNodeWithTag("key_5").performClick()
            composeTestRule.waitForIdle()
            assertEquals("vectors=$vectorsEnabled", "0.5", viewModel.uiState.value.rawExpression)
            composeTestRule.onNodeWithTag("expression_text", useUnmergedTree = true).assertTextEquals("0,5")
        }
    }

    @Test
    fun themeCache_seedsNewViewModelOnFrameZero_preventingSystemBlueFlash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        // Persist a curated theme and dynamic color toggle via the existing ViewModel.
        viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.TACTILE_KEYCAP))
        viewModel.onAction(CalculatorAction.SetDynamicColor(true))
        composeTestRule.waitForIdle()

        // Immediately construct a fresh ViewModel (simulating Activity reopen from RAM)
        // and assert frame-0 settings already match without waiting for DataStore.
        val recreatedVm = CalculatorViewModel(
            engine = CalculatorEngine(),
            historyRepository = HistoryRepository(database.historyDao()),
            settingsRepository = repo,
            savedStateHandle = SavedStateHandle()
        )
        assertEquals(ThemeMode.TACTILE_KEYCAP, recreatedVm.uiState.value.settings.themeMode)
        assertTrue(recreatedVm.uiState.value.settings.dynamicColor)
        assertEquals(ThemeMode.TACTILE_KEYCAP, repo.readCachedThemeSettings().themeMode)
        assertTrue(repo.readCachedThemeSettings().dynamicColor)

        // Switch to Braun and verify cache updates cleanly too.
        viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.BRAUN))
        viewModel.onAction(CalculatorAction.SetDynamicColor(false))
        composeTestRule.waitForIdle()

        val braunVm = CalculatorViewModel(
            engine = CalculatorEngine(),
            historyRepository = HistoryRepository(database.historyDao()),
            settingsRepository = repo,
            savedStateHandle = SavedStateHandle()
        )
        assertEquals(ThemeMode.BRAUN, braunVm.uiState.value.settings.themeMode)
        assertFalse(braunVm.uiState.value.settings.dynamicColor)
    }

    @Test
    fun memoryPulseCount_incrementsOnAddSubtractRecallOnly() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        assertEquals(0, viewModel.uiState.value.memoryPulseCount)
        // No-op mr when memory is empty must not pulse
        composeTestRule.onNodeWithTag("key_mr").performClick()
        assertEquals(0, viewModel.uiState.value.memoryPulseCount)

        // m+ increments pulse
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_m_plus").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.memoryPulseCount)

        // m- increments pulse when resulting memory is non-zero
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_m_minus").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, viewModel.uiState.value.memoryPulseCount)

        // mr increments pulse when recalling non-zero memory
        composeTestRule.onNodeWithTag("key_mr").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, viewModel.uiState.value.memoryPulseCount)

        // mc must NOT increment pulse
        composeTestRule.onNodeWithTag("key_mc").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, viewModel.uiState.value.memoryPulseCount)
    }

    @Test
    fun separateDecimalKey_toggleInSettingsSwitchesBottomRowAndInputsDecimal() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Default: 00 and combined 0 exist; standalone key_decimal does not
        composeTestRule.onNodeWithTag("key_00").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_0").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("key_decimal").fetchSemanticsNodes().isEmpty())

        // Toggle on via Settings
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_separate_decimal_key_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.settings.separateDecimalKey)
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        // Standalone 0 and key_decimal replace 00 and combined 0
        assertTrue(composeTestRule.onAllNodesWithTag("key_00").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("key_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_decimal").assertIsDisplayed()

        // Enter 0.5 using the separate decimal key in Tactile Keycap mode (vector glyphs ON and OFF)
        for (vectorsEnabled in listOf(true, false)) {
            viewModel.onAction(CalculatorAction.SetThemeMode(ThemeMode.TACTILE_KEYCAP))
            viewModel.onAction(CalculatorAction.SetUseVectorKeycapGlyphs(vectorsEnabled))
            viewModel.onAction(CalculatorAction.ClearAll)
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("key_0").performClick()
            composeTestRule.onNodeWithTag("key_decimal").performClick()
            composeTestRule.onNodeWithTag("key_5").performClick()
            composeTestRule.waitForIdle()
            assertEquals("vectors=$vectorsEnabled", "0.5", viewModel.uiState.value.rawExpression)
        }
    }

    @Test
    fun onboardingWelcome_showsBraunTactileNordicAmoledInTwoByTwoGrid() {
        viewModel.onAction(CalculatorAction.SetOnboardingCompleted(false))
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("onboarding_welcome_card").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("onboarding_theme_braun").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_theme_tactile_keycap").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_theme_nordic_slate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_theme_amoled").assertIsDisplayed()

        composeTestRule.onNodeWithTag("onboarding_theme_tactile_keycap").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.TACTILE_KEYCAP, viewModel.uiState.value.settings.themeMode)

        composeTestRule.onNodeWithTag("onboarding_theme_amoled").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.AMOLED, viewModel.uiState.value.settings.themeMode)
    }

    @Test
    fun memoryPulseEnabled_toggleInSettingsControlsPreferenceAndPersists() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        assertTrue(viewModel.uiState.value.settings.memoryPulseEnabled)

        // Open Settings and disable Memory chip pulse
        composeTestRule.onNodeWithTag("action_open_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_memory_pulse_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.settings.memoryPulseEnabled)

        // Confirm it persists to DataStore
        runBlocking {
            val persistedOff = withTimeout(5_000L) {
                settingsRepository.settingsFlow.first { !it.memoryPulseEnabled }
            }
            assertFalse(persistedOff.memoryPulseEnabled)
        }

        // Toggle back on cleanly and confirm persistence
        composeTestRule.onNodeWithTag("setting_memory_pulse_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.settings.memoryPulseEnabled)
        runBlocking {
            val persistedOn = withTimeout(5_000L) {
                settingsRepository.settingsFlow.first { it.memoryPulseEnabled }
            }
            assertTrue(persistedOn.memoryPulseEnabled)
        }

        // Return to calculator and exercise memory operations with chip visible
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_m_plus").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("memory_indicator_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_m_plus").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, viewModel.uiState.value.memoryPulseCount)
    }

    @Test
    fun buildConfig_matchesVersion200AndCode3() {
        assertEquals("2.0.0", BuildConfig.VERSION_NAME)
        assertEquals(3, BuildConfig.VERSION_CODE)
    }

    @Test
    fun expressionCursorAndSelection_insertsAtCursorAndShowsCopyShareSelectAllPill() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("init", ""))

        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Enter "12+34", place cursor between '2' and '+' (canonical index 2), and insert '5' -> "125+34"
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_4").performClick()
        viewModel.onAction(CalculatorAction.SetExpressionSelection(2, 2))
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.waitForIdle()
        assertEquals("125+34", viewModel.uiState.value.rawExpression)
        assertEquals(3, viewModel.uiState.value.expressionSelectionStart)
        assertEquals(3, viewModel.uiState.value.expressionSelectionEnd)

        // Select slice "125" -> inline selection pill appears with Copy / Share / Select all
        viewModel.onAction(CalculatorAction.SetExpressionSelection(0, 3))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("selection_action_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("selection_copy_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("selection_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("selection_select_all_button").assertIsDisplayed()

        // Clicking Select all extends selection across full expression
        composeTestRule.onNodeWithTag("selection_select_all_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, viewModel.uiState.value.expressionSelectionStart)
        assertEquals("125+34".length, viewModel.uiState.value.expressionSelectionEnd)

        // Narrow back to "125+3" (indices 0..5) and click Share -> launches chooser without invisible hair spaces
        viewModel.onAction(CalculatorAction.SetExpressionSelection(0, 5))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("selection_share_button").performClick()
        composeTestRule.waitForIdle()
        val launchedShare = Shadows.shadowOf(context as Application).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, launchedShare?.action)

        // Click Copy on selection -> copies clean text and collapses selection to end
        composeTestRule.onNodeWithTag("selection_copy_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("125+3", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertEquals(viewModel.uiState.value.rawExpression.length, viewModel.uiState.value.expressionSelectionStart)
        assertTrue(composeTestRule.onAllNodesWithTag("selection_action_pill").fetchSemanticsNodes().isEmpty())

        // Long-press context menu also exposes Copy, Share, and Paste
        composeTestRule.onNodeWithTag("calculator_display_surface").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("display_menu_copy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("display_menu_share").assertIsDisplayed()
        composeTestRule.onNodeWithTag("display_menu_paste").assertIsDisplayed()
    }

    @Test
    fun hardwareKeyboard_isIgnoredWhileOnboardingWelcomeVisible() {
        viewModel.onAction(CalculatorAction.SetOnboardingCompleted(false))
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("onboarding_welcome_card").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("onboarding_welcome_card").performKeyInput {
            pressKey(Key.Seven)
        }
        composeTestRule.waitForIdle()
        assertEquals("", viewModel.uiState.value.rawExpression)
    }

    @Test
    fun expressionField_isNotFocusedIdle_revealsCursorOnlyWhileHeld() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // No idle blinking cursor focus at startup
        composeTestRule.onNodeWithTag("expression_text").assertIsNotFocused()

        // Typing via keypad keeps expression_text unfocused
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expression_text").assertIsNotFocused()

        // Hardware keyboard input still works with root keyboard focus
        composeTestRule.onNodeWithTag("calculator_display_surface").performKeyInput {
            pressKey(Key.Three)
        }
        composeTestRule.waitForIdle()
        assertEquals("123", viewModel.uiState.value.rawExpression)
        composeTestRule.onNodeWithTag("expression_text").assertIsNotFocused()

        // Tap-and-hold past long-press timeout focuses expression_text so the cursor appears while held
        composeTestRule.onNodeWithTag("expression_text").performTouchInput {
            down(center)
        }
        composeTestRule.mainClock.advanceTimeBy(700L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expression_text").assertIsFocused()

        // Releasing finger without selecting a range returns focus away from expression_text
        composeTestRule.onNodeWithTag("expression_text").performTouchInput {
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expression_text").assertIsNotFocused()
    }

    @Test
    fun expressionScaling_keepsConstantHeightDuringSingleLineShrink() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()

        // Enter 3 digits (unscaled SINGLE_LINE)
        repeat(3) { composeTestRule.onNodeWithTag("key_1").performClick() }
        composeTestRule.waitForIdle()
        val shortExprBounds = composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot()
        val shortResultBounds = composeTestRule.onNodeWithTag("result_container").getUnclippedBoundsInRoot()
        val shortExprHeight = (shortExprBounds.bottom - shortExprBounds.top).value

        // Enter up to 11 digits (triggers continuous SINGLE_LINE GPU scaling)
        repeat(8) { composeTestRule.onNodeWithTag("key_2").performClick() }
        composeTestRule.waitForIdle()
        val scaledExprBounds = composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot()
        val scaledResultBounds = composeTestRule.onNodeWithTag("result_container").getUnclippedBoundsInRoot()
        val scaledExprHeight = (scaledExprBounds.bottom - scaledExprBounds.top).value

        assertEquals(
            "Single-line GPU scaling must keep expression_container height invariant",
            shortExprHeight,
            scaledExprHeight,
            0.5f
        )
        assertEquals(
            "Single-line GPU scaling must not bounce result_container vertically",
            shortResultBounds.top.value,
            scaledResultBounds.top.value,
            0.5f
        )
    }

    @Test
    fun livePreview_updatesInPlaceWithoutOverlappingTextNodes() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.COMMA))
        composeTestRule.waitForIdle()

        // Build 30 + 50 -> 80
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_0").performClick()
        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_0").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("80")

        // Freeze clock mid-frame to catch any overlapping AnimatedContent crossfade ghost nodes
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag("key_0").performClick() // 30 + 500 = 530
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(40L)

            val midNodes530 = composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true)
            assertEquals("Live preview must never render overlapping ghost nodes", 1, midNodes530.fetchSemanticsNodes().size)
            midNodes530[0].assertTextEquals("530")

            composeTestRule.onNodeWithTag("key_0").performClick() // 30 + 5000 = 5,030
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeBy(40L)

            val midNodes5030 = composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true)
            assertEquals("Live preview must never render overlapping ghost nodes", 1, midNodes5030.fetchSemanticsNodes().size)
            midNodes5030[0].assertTextEquals("5,030")
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun longExpression_repeatedLargeNumbers_transitionsOverflowStagesCleanly() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.COMMA))
        composeTestRule.waitForIdle()

        val terms = listOf("60000", "70000", "60000", "70000", "60000", "70000", "60000")
        terms.forEachIndexed { idx, term ->
            if (idx > 0) composeTestRule.onNodeWithTag("key_add").performClick()
            term.forEach { ch -> composeTestRule.onNodeWithTag("key_$ch").performClick() }
        }
        composeTestRule.waitForIdle()

        // Must cross SINGLE_LINE -> TWO_LINE -> SCROLL_LINE with a single live preview node and valid display bounds
        val exprBounds = composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot()
        assertTrue(
            "Expression container must maintain positive height across overflow stages",
            (exprBounds.bottom - exprBounds.top).value > 10f
        )
        val resultNodes = composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true)
        assertEquals(1, resultNodes.fetchSemanticsNodes().size)
        resultNodes[0].assertTextEquals("450,000")
    }

    @Test
    fun sixPlusSixPlusOne_wrapsAndBackspacesCleanly() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.COMMA))
        composeTestRule.waitForIdle()

        // Enter 600000 + 600000 -> 1,200,000
        "600000".forEach { composeTestRule.onNodeWithTag("key_$it").performClick() }
        composeTestRule.onNodeWithTag("key_add").performClick()
        "600000".forEach { composeTestRule.onNodeWithTag("key_$it").performClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("1,200,000")

        // Freeze clock to confirm immediate state swap with zero lingering animation bounce on add + backspace
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag("key_0").performClick() // 13th digit -> 600,000 + 6,000,000
            composeTestRule.mainClock.advanceTimeByFrame()
            assertEquals(1, composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size)
            composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("6,600,000")

            composeTestRule.onNodeWithTag("key_0").performClick() // 14th digit -> 600,000 + 60,000,000
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("60,600,000")

            // Backspace back down to 12 digits: must snap cleanly with zero duplicate result nodes
            composeTestRule.onNodeWithTag("key_backspace").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("6,600,000")

            composeTestRule.onNodeWithTag("key_backspace").performClick()
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("1,200,000")
            assertEquals(1, composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun fiftyThousandPlusFiftyThousandPlus_updatesSteadilyWithoutJitterOrGhostNodes() {
        composeTestRule.setContent { CalculatorApp(viewModel = viewModel) }
        composeTestRule.waitForIdle()
        viewModel.onAction(CalculatorAction.SetSeparatorStyle(SeparatorStyle.COMMA))
        composeTestRule.waitForIdle()

        // 50,000 + 500
        "50000".forEach { composeTestRule.onNodeWithTag("key_$it").performClick() }
        composeTestRule.onNodeWithTag("key_add").performClick()
        "500".forEach { composeTestRule.onNodeWithTag("key_$it").performClick() }
        composeTestRule.waitForIdle()
        val exprHeightBefore = composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot().let {
            (it.bottom - it.top).value
        }

        // Add '0' -> 50,000+5,000, then '0' -> 50,000+50,000, then second '+' -> 50,000+50,000+
        composeTestRule.onNodeWithTag("key_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("55,000")

        composeTestRule.onNodeWithTag("key_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("100,000")

        composeTestRule.onNodeWithTag("key_add").performClick()
        composeTestRule.waitForIdle()

        val exprHeightAfterPlus = composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot().let {
            (it.bottom - it.top).value
        }
        assertEquals("50000+50000+", viewModel.uiState.value.rawExpression)
        assertEquals(exprHeightBefore, exprHeightAfterPlus, 0.5f)
        assertEquals(1, composeTestRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("result_text", useUnmergedTree = true).assertTextEquals("100,000")

        // Backspace removes the second '+' cleanly with exact state reversal
        composeTestRule.onNodeWithTag("key_backspace").performClick()
        composeTestRule.waitForIdle()
        assertEquals("50000+50000", viewModel.uiState.value.rawExpression)
        assertEquals(
            exprHeightBefore,
            composeTestRule.onNodeWithTag("expression_container").getUnclippedBoundsInRoot().let { (it.bottom - it.top).value },
            0.5f
        )
    }
}

@Implements(android.widget.Magnifier::class)
class ShadowNoOpMagnifier {
    @Implementation
    protected fun show(xPosInView: Float, yPosInView: Float) {}

    @Implementation
    protected fun show(
        sourceCenterX: Float,
        sourceCenterY: Float,
        magnifierCenterX: Float,
        magnifierCenterY: Float
    ) {}

    @Implementation
    protected fun update() {}

    @Implementation
    protected fun dismiss() {}
}
