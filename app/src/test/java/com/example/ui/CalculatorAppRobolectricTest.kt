package com.example.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CalculatorDatabase
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.domain.AppSettings
import com.example.domain.CalculatorEngine
import com.example.domain.DecimalPrecision
import com.example.domain.OneHandedSide
import com.example.domain.ThemeMode
import com.example.ui.components.ClipboardHelper
import com.example.ui.components.ExternalIntentHelper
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-mdpi")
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
        viewModel.onAction(CalculatorAction.SetOneHandedMode(false))
        viewModel.onAction(CalculatorAction.SetOneHandedSide(OneHandedSide.RIGHT))
        viewModel.onAction(CalculatorAction.SetOneHandedScale(AppSettings.DEFAULT_ONE_HANDED_SCALE))
        viewModel.onAction(CalculatorAction.SetDecimalPrecision(DecimalPrecision.UP_TO_2))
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

        // Open History again, then swipe up on header to close while staying in one-handed mode
        composeTestRule.onNodeWithTag("action_open_history").performClick()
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

        composeTestRule.onNodeWithTag("action_open_history").performClick()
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

        composeTestRule.onNodeWithTag("action_open_history").performClick()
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
}
