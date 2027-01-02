package com.example.ui

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CalculatorDatabase
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.domain.CalculatorEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [36],
    qualifiers = "w411dp-h891dp-mdpi",
    shadows = [ShadowNoOpMagnifier::class]
)
class ModesScreenRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: CalculatorDatabase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var calcViewModel: CalculatorViewModel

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
        calcViewModel = CalculatorViewModel(
            engine = CalculatorEngine(),
            settingsRepository = settingsRepository,
            historyRepository = HistoryRepository(database.historyDao()),
            savedStateHandle = SavedStateHandle()
        )
        viewModelStore.put("calc", calcViewModel)
        runBlocking { settingsRepository.setOnboardingCompleted(true) }
        calcViewModel.onAction(CalculatorAction.ClearAll)
        calcViewModel.onAction(CalculatorAction.MemoryClear)
        calcViewModel.onAction(CalculatorAction.SetThemeMode(com.example.domain.ThemeMode.SYSTEM))
        calcViewModel.onAction(CalculatorAction.SetDecimalPrecision(com.example.domain.DecimalPrecision.UP_TO_2))
        calcViewModel.onAction(CalculatorAction.SetSeparatorStyle(com.example.domain.SeparatorStyle.COMMA))
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        database.close()
    }

    @Test
    fun displayTopBar_showsIconOnlyModesAndSettings_omitsHistoryChainsAndModesText() {
        composeRule.setContent { CalculatorApp(viewModel = calcViewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("action_open_modes").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("action_open_modes")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Open Modes menu")
        composeRule.onNodeWithTag("action_open_settings").assertIsDisplayed()

        // History icon, Chains icon, and the written word "Modes" must not appear on the calculator top bar
        assertEquals(0, composeRule.onAllNodesWithTag("action_open_history").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("action_open_chains").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Modes").fetchSemanticsNodes().size)
    }

    @Test
    fun modesLauncherSheet_navigatesAcrossAllWorkspacesAndBack() {
        composeRule.setContent { CalculatorApp(viewModel = calcViewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("action_open_modes").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Modes sheet -> Financial
        composeRule.onNodeWithTag("action_open_modes").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("modes_launcher_sheet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_item_financial").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("financial_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("financial_screen").assertIsDisplayed()

        // Switch from Financial -> Converter
        composeRule.onNodeWithTag("modes_title_switcher").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("mode_item_converter").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_item_converter").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("converter_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("converter_screen").assertIsDisplayed()

        // Switch from Converter -> Date & Time
        composeRule.onNodeWithTag("modes_title_switcher").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("mode_item_date_time").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_item_date_time").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("date_time_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("date_time_screen").assertIsDisplayed()

        // Switch from Date & Time -> Quick Stats
        composeRule.onNodeWithTag("modes_title_switcher").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("mode_item_quick_stat").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_item_quick_stat").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("quick_stat_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("quick_stat_screen").assertIsDisplayed()

        // Back to Standard calculator
        composeRule.onNodeWithTag("modes_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h1000dp-mdpi")
    fun expandedTablet_showsPersistentNavigationRailAndHidesTopBarModesIcon() {
        composeRule.setContent { CalculatorApp(viewModel = calcViewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("modes_navigation_rail").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("modes_navigation_rail").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("action_open_modes").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("action_open_history").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("action_open_chains").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("rail_mode_financial").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("financial_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("financial_screen").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h1000dp-mdpi")
    fun expandedTablet_historyStartsClosed_opensOnLeftAndKeepsCalculatorInteractive() {
        composeRule.setContent { CalculatorApp(viewModel = calcViewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("modes_navigation_rail").fetchSemanticsNodes().isNotEmpty()
        }

        // Starts closed so Calculator has full available width
        assertEquals(0, composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("rail_action_history").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val railBounds = composeRule.onNodeWithTag("modes_navigation_rail").getUnclippedBoundsInRoot()
        val historyBounds = composeRule.onNodeWithTag("history_panel").getUnclippedBoundsInRoot()
        val calcBounds = composeRule.onNodeWithTag("calculator_display_surface").getUnclippedBoundsInRoot()

        assertTrue(
            "Expected Rail ($railBounds) <= History ($historyBounds)",
            railBounds.right.value <= historyBounds.left.value + 4f
        )
        assertTrue(
            "Expected History ($historyBounds) to the left of Calculator ($calcBounds)",
            historyBounds.right.value <= calcBounds.left.value + 24f
        )

        // Calculator remains interactive while History is open on the left
        composeRule.onNodeWithTag("key_7").performClick()
        composeRule.onNodeWithTag("key_add").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_equals").performClick()
        composeRule.waitForIdle()
        assertEquals("12", calcViewModel.uiState.value.displayResult)
        composeRule.onNodeWithTag("history_panel").assertIsDisplayed()

        // Close button collapses History cleanly
        composeRule.onNodeWithTag("history_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    @Config(qualifiers = "w720dp-h800dp-mdpi")
    fun foldableTwoPane_historyStartsClosed_opensViaModesSheetAndSwipeDownOnLeft() {
        composeRule.setContent { CalculatorApp(viewModel = calcViewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("action_open_modes").fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(0, composeRule.onAllNodesWithTag("modes_navigation_rail").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().size)

        // Open History via Modes sheet utility entry on medium two-pane devices
        composeRule.onNodeWithTag("action_open_modes").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("modes_sheet_history_item").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("modes_sheet_history_item").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val historyBounds = composeRule.onNodeWithTag("history_panel").getUnclippedBoundsInRoot()
        val calcBounds = composeRule.onNodeWithTag("calculator_display_surface").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected History ($historyBounds) to the left of Calculator ($calcBounds)",
            historyBounds.right.value <= calcBounds.left.value + 24f
        )

        // Close and reopen via swipe-down gesture on the display
        composeRule.onNodeWithTag("history_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("calculator_display_surface").performTouchInput {
            swipeDown(startY = height * 0.2f, endY = height * 0.9f)
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("history_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_panel").assertIsDisplayed()
    }
}
