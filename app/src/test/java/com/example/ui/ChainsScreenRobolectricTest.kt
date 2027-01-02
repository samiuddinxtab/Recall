package com.example.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CalculatorDatabase
import com.example.data.ChainsRepository
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.domain.CalculatorEngine
import com.example.domain.ThemeMode
import com.example.ui.chains.ChainsScreen
import com.example.ui.chains.ChainsViewModel
import com.example.ui.theme.CalculatorTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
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
class ChainsScreenRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: CalculatorDatabase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var chainsRepository: ChainsRepository
    private val viewModelStore = ViewModelStore()

    private fun setupDeps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CalculatorDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        settingsRepository = SettingsRepository(context)
        chainsRepository = ChainsRepository(database.chainsDao())
        runBlocking {
            settingsRepository.setChainsStarterSeeded(false)
            settingsRepository.setChainsGuideDismissed(false)
        }
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        if (::database.isInitialized) database.close()
    }

    @Test
    fun modesLauncherSheet_opensChainsAndNavigatesBack() {
        setupDeps()
        val calcVm = CalculatorViewModel(
            engine = CalculatorEngine(),
            settingsRepository = settingsRepository,
            historyRepository = HistoryRepository(database.historyDao()),
            savedStateHandle = SavedStateHandle()
        )
        runBlocking { settingsRepository.setOnboardingCompleted(true) }

        composeRule.setContent {
            CalculatorApp(viewModel = calcVm)
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("action_open_modes").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("action_open_modes").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("mode_item_chains").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("mode_item_chains").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("chains_screen").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("chains_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calculator_display_surface").assertIsDisplayed()
    }

    @Test
    fun chainsWorkflow_selfLinkUndoRedoDockTabsCollapseAndGuideDismiss() {
        setupDeps()
        val vm = ChainsViewModel(
            chainsRepository = chainsRepository,
            settingsRepository = settingsRepository
        )

        composeRule.setContent {
            CalculatorTheme(themeMode = ThemeMode.BRAUN, dynamicColor = false) {
                ChainsScreen(
                    viewModel = vm,
                    hapticsEnabled = false,
                    soundEnabled = false,
                    useVectorKeycapGlyphs = true,
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Guide banner renders and dismisses cleanly
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("chains_guide_banner").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("chains_guide_dismiss").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("chains_guide_banner").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }

        // Live edit cascades from line 1 (10 + 5 = 15) -> (10 + 52 = 62) -> line 2 becomes 162
        composeRule.onNodeWithTag("chains_undo_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("chains_key_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_output_1").assertTextContains("62", substring = true)
        composeRule.onNodeWithTag("chains_output_2").assertTextContains("162", substring = true)
        composeRule.onNodeWithTag("chains_undo_button").assertIsEnabled()

        // Undo and Redo restore exact values
        composeRule.onNodeWithTag("chains_undo_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_output_2").assertTextContains("115", substring = true)
        composeRule.onNodeWithTag("chains_redo_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_output_2").assertTextContains("162", substring = true)

        // Tapping focused line 1's own output pill spawns a linked new line directly below it
        composeRule.onNodeWithTag("chains_output_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_line_card_3").assertIsDisplayed()

        // Switch keypad page to Model shortcuts and back, then collapse/expand keypad
        composeRule.onNodeWithTag("chains_tab_model").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_model_plus_10").assertIsDisplayed()
        composeRule.onNodeWithTag("chains_tab_keys").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_key_7").assertIsDisplayed()

        composeRule.onNodeWithTag("chains_keypad_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) { !vm.uiState.value.isKeypadExpanded }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_keypad_pager").assertDoesNotExist()

        composeRule.onNodeWithTag("chains_keypad_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) { vm.uiState.value.isKeypadExpanded }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_keypad_pager").assertIsDisplayed()
    }

    @Test
    fun tapNumberToken_opensFocusedCursorStripAndEditsMiddleDigit() {
        setupDeps()
        val vm = ChainsViewModel(
            chainsRepository = chainsRepository,
            settingsRepository = settingsRepository
        )

        composeRule.setContent {
            CalculatorTheme(themeMode = ThemeMode.BRAUN, dynamicColor = false) {
                ChainsScreen(
                    viewModel = vm,
                    hapticsEnabled = false,
                    soundEnabled = false,
                    useVectorKeycapGlyphs = true,
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Tap the "10" token in line 1 (first NumberLiteral)
        val firstNumId = vm.uiState.value.lines.first().tokens.first().id
        composeRule.onNodeWithTag("chains_tok_1_$firstNumId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_cursor_strip").assertIsDisplayed()

        // Move cursor left once (10| -> 1|0) and insert 9 -> 190
        composeRule.onNodeWithTag("chains_cursor_left").performClick()
        composeRule.onNodeWithTag("chains_key_9").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_cursor_value").assertTextContains("19|0", substring = true)
        composeRule.onNodeWithTag("chains_output_1").assertTextContains("195", substring = true)
        composeRule.onNodeWithTag("chains_output_2").assertTextContains("295", substring = true)

        // Close cursor editor
        composeRule.onNodeWithTag("chains_cursor_done").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_cursor_strip").assertDoesNotExist()
    }

    @Test
    fun deleteUpstreamLine_pinsDependentValueAndUndoRestoresLink() {
        setupDeps()
        val vm = ChainsViewModel(
            chainsRepository = chainsRepository,
            settingsRepository = settingsRepository
        )

        composeRule.setContent {
            CalculatorTheme(themeMode = ThemeMode.BRAUN, dynamicColor = false) {
                ChainsScreen(
                    viewModel = vm,
                    hapticsEnabled = false,
                    soundEnabled = false,
                    useVectorKeycapGlyphs = true,
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            vm.uiState.value.isLoaded && vm.uiState.value.lines.size >= 2
        }
        composeRule.waitForIdle()

        // Delete line 1 (15) -> line 2 pins 15 and still evaluates to 115
        composeRule.onNodeWithTag("chains_line_delete_1", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_output_1").assertTextContains("115", substring = true)

        // Snackbar Undo restores line 1 and live reference
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chains_output_1").assertTextContains("15", substring = true)
        composeRule.onNodeWithTag("chains_output_2").assertTextContains("115", substring = true)
    }
}
