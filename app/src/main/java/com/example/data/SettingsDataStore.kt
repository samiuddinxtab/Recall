package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppSettings
import com.example.domain.DecimalPrecision
import com.example.domain.HistoryAutoDelete
import com.example.domain.OneHandedSide
import com.example.domain.SecondaryKeyAction
import com.example.domain.SeparatorStyle
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.io.IOException
import java.math.BigDecimal

private val Context.calculatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calculator_preferences"
)

/**
 * Lightweight synchronous mirror of theme preferences so frame 0 renders the user's chosen
 * theme immediately on cold start or Activity recreation from RAM without waiting for DataStore.
 */
data class CachedThemeSettings(
    val themeMode: ThemeMode = ThemeMode.BRAUN,
    val dynamicColor: Boolean = false
)

/**
 * Snapshot of persisted calculator state restored across app restarts and process death.
 */
data class PersistedCalculatorState(
    val expression: String = "",
    val isResultDisplayed: Boolean = false,
    val lastResultCanonical: String = "",
    val memoryValue: BigDecimal = BigDecimal.ZERO
)

/**
 * Lightweight feature flags controlling one-time Chains starter seeding and inline guide tip.
 */
data class ChainsPrefs(
    val hasSeededStarter: Boolean = false,
    val hasDismissedGuide: Boolean = false
)

/**
 * Lightweight user preferences for Converter and Date & Time modes.
 */
data class ModesPrefs(
    val cookingStandard: com.example.domain.modes.CookingStandard = com.example.domain.modes.CookingStandard.METRIC,
    val dataStandard: com.example.domain.modes.DataStandard = com.example.domain.modes.DataStandard.SI_DECIMAL,
    val weekendPattern: com.example.domain.modes.WeekendPattern = com.example.domain.modes.WeekendPattern.SAT_SUN,
    val currencyFrom: String = "USD",
    val currencyTo: String = "INR"
)

/**
 * Preferences DataStore repository managing user settings, memory register, and session state.
 */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val themeCache: SharedPreferences = appContext.getSharedPreferences(
        THEME_CACHE_PREFS,
        Context.MODE_PRIVATE
    )

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DECIMAL_PRECISION = stringPreferencesKey("decimal_precision")
        val SEPARATOR_STYLE = stringPreferencesKey("separator_style")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HISTORY_ENABLED = booleanPreferencesKey("history_enabled")
        val HISTORY_AUTO_DELETE = stringPreferencesKey("history_auto_delete")
        val ONE_HANDED_SIDE = stringPreferencesKey("one_handed_side")
        val ONE_HANDED_SCALE = floatPreferencesKey("one_handed_scale")
        val SECONDARY_KEY_ACTION = stringPreferencesKey("secondary_key_action")
        val USE_VECTOR_KEYCAP_GLYPHS = booleanPreferencesKey("use_vector_keycap_glyphs")
        val SEPARATE_DECIMAL_KEY = booleanPreferencesKey("separate_decimal_key")
        val MEMORY_PULSE_ENABLED = booleanPreferencesKey("memory_pulse_enabled")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_SEEN_ONE_HANDED_TIP = booleanPreferencesKey("has_seen_one_handed_tip")
        val MEMORY_VALUE = stringPreferencesKey("memory_value")
        val EXPRESSION = stringPreferencesKey("expression")
        val IS_RESULT_DISPLAYED = booleanPreferencesKey("is_result_displayed")
        val LAST_RESULT_CANONICAL = stringPreferencesKey("last_result_canonical")
        val CHAINS_STARTER_SEEDED = booleanPreferencesKey("chains_starter_seeded")
        val CHAINS_GUIDE_DISMISSED = booleanPreferencesKey("chains_guide_dismissed")
        val MODES_COOKING_STD = stringPreferencesKey("modes_cooking_std")
        val MODES_DATA_STD = stringPreferencesKey("modes_data_std")
        val MODES_WEEKEND_PATTERN = stringPreferencesKey("modes_weekend_pattern")
        val MODES_CURRENCY_FROM = stringPreferencesKey("modes_currency_from")
        val MODES_CURRENCY_TO = stringPreferencesKey("modes_currency_to")
    }

    /**
     * Reads the cached theme selection synchronously without blocking on DataStore disk I/O.
     */
    fun readCachedThemeSettings(): CachedThemeSettings {
        val mode = themeCache.getString(CACHE_KEY_THEME_MODE, null)
            .toEnumOrDefault(ThemeMode.BRAUN)
        val dynamic = themeCache.getBoolean(CACHE_KEY_DYNAMIC_COLOR, false)
        return CachedThemeSettings(themeMode = mode, dynamicColor = dynamic)
    }

    private fun mirrorThemeCache(mode: ThemeMode? = null, dynamicColor: Boolean? = null) {
        val editor = themeCache.edit()
        if (mode != null) editor.putString(CACHE_KEY_THEME_MODE, mode.name)
        if (dynamicColor != null) editor.putBoolean(CACHE_KEY_DYNAMIC_COLOR, dynamicColor)
        editor.apply()
    }

    private val safeDataFlow: Flow<Preferences> = appContext.calculatorDataStore.data
        .catch { cause ->
            if (cause is IOException) {
                emit(emptyPreferences())
            } else {
                throw cause
            }
        }

    val settingsFlow: Flow<AppSettings> = safeDataFlow.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.BRAUN),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            decimalPrecision = prefs[Keys.DECIMAL_PRECISION].toEnumOrDefault(DecimalPrecision.UP_TO_2),
            separatorStyle = prefs[Keys.SEPARATOR_STYLE].toEnumOrDefault(SeparatorStyle.INDIAN),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            historyEnabled = prefs[Keys.HISTORY_ENABLED] ?: true,
            historyAutoDelete = prefs[Keys.HISTORY_AUTO_DELETE].toEnumOrDefault(HistoryAutoDelete.NEVER),
            oneHandedSide = prefs[Keys.ONE_HANDED_SIDE].toEnumOrDefault(OneHandedSide.RIGHT),
            oneHandedScale = AppSettings.clampOneHandedScale(
                prefs[Keys.ONE_HANDED_SCALE] ?: AppSettings.DEFAULT_ONE_HANDED_SCALE
            ),
            secondaryKeyAction = prefs[Keys.SECONDARY_KEY_ACTION].toEnumOrDefault(SecondaryKeyAction.PARENTHESES),
            useVectorKeycapGlyphs = prefs[Keys.USE_VECTOR_KEYCAP_GLYPHS] ?: true,
            separateDecimalKey = prefs[Keys.SEPARATE_DECIMAL_KEY] ?: false,
            memoryPulseEnabled = prefs[Keys.MEMORY_PULSE_ENABLED] ?: true,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            hasSeenOneHandedTip = prefs[Keys.HAS_SEEN_ONE_HANDED_TIP] ?: false
        )
    }.distinctUntilChanged().onEach { settings ->
        // Only backfill missing keys (e.g. upgrades from versions without the cache) so
        // stale mid-flight DataStore emissions can never overwrite a newer synchronous write.
        val missingMode = !themeCache.contains(CACHE_KEY_THEME_MODE)
        val missingDynamic = !themeCache.contains(CACHE_KEY_DYNAMIC_COLOR)
        if (missingMode || missingDynamic) {
            mirrorThemeCache(
                mode = if (missingMode) settings.themeMode else null,
                dynamicColor = if (missingDynamic) settings.dynamicColor else null
            )
        }
    }

    val persistedStateFlow: Flow<PersistedCalculatorState> = safeDataFlow.map { prefs ->
        val rawMem = prefs[Keys.MEMORY_VALUE].orEmpty()
        val memory = if (rawMem.isBlank() || rawMem.length > MAX_PERSISTED_MEMORY_LENGTH) {
            BigDecimal.ZERO
        } else {
            try {
                BigDecimal(rawMem)
            } catch (_: NumberFormatException) {
                BigDecimal.ZERO
            } catch (_: ArithmeticException) {
                BigDecimal.ZERO
            }
        }
        PersistedCalculatorState(
            expression = prefs[Keys.EXPRESSION].orEmpty(),
            isResultDisplayed = prefs[Keys.IS_RESULT_DISPLAYED] ?: false,
            lastResultCanonical = prefs[Keys.LAST_RESULT_CANONICAL].orEmpty(),
            memoryValue = memory
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        mirrorThemeCache(mode = mode)
        appContext.calculatorDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        mirrorThemeCache(dynamicColor = enabled)
        appContext.calculatorDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setDecimalPrecision(precision: DecimalPrecision) {
        appContext.calculatorDataStore.edit { it[Keys.DECIMAL_PRECISION] = precision.name }
    }

    suspend fun setSeparatorStyle(style: SeparatorStyle) {
        appContext.calculatorDataStore.edit { it[Keys.SEPARATOR_STYLE] = style.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHistoryEnabled(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.HISTORY_ENABLED] = enabled }
    }

    suspend fun setHistoryAutoDelete(policy: HistoryAutoDelete) {
        appContext.calculatorDataStore.edit { it[Keys.HISTORY_AUTO_DELETE] = policy.name }
    }

    suspend fun setOneHandedSide(side: OneHandedSide) {
        appContext.calculatorDataStore.edit { it[Keys.ONE_HANDED_SIDE] = side.name }
    }

    suspend fun setOneHandedScale(scale: Float) {
        val clamped = AppSettings.clampOneHandedScale(scale)
        appContext.calculatorDataStore.edit { it[Keys.ONE_HANDED_SCALE] = clamped }
    }

    suspend fun setSecondaryKeyAction(action: SecondaryKeyAction) {
        appContext.calculatorDataStore.edit { it[Keys.SECONDARY_KEY_ACTION] = action.name }
    }

    suspend fun setUseVectorKeycapGlyphs(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.USE_VECTOR_KEYCAP_GLYPHS] = enabled }
    }

    suspend fun setSeparateDecimalKey(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.SEPARATE_DECIMAL_KEY] = enabled }
    }

    suspend fun setMemoryPulseEnabled(enabled: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.MEMORY_PULSE_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setOneHandedTipSeen(seen: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.HAS_SEEN_ONE_HANDED_TIP] = seen }
    }

    suspend fun saveMemory(value: BigDecimal) {
        appContext.calculatorDataStore.edit {
            it[Keys.MEMORY_VALUE] = if (value.compareTo(BigDecimal.ZERO) == 0) {
                "0"
            } else {
                // Use toString() instead of toPlainString() so huge exponents stay compact
                value.stripTrailingZeros().toString()
            }
        }
    }

    val chainsPrefsFlow: Flow<ChainsPrefs> = safeDataFlow.map { prefs ->
        ChainsPrefs(
            hasSeededStarter = prefs[Keys.CHAINS_STARTER_SEEDED] ?: false,
            hasDismissedGuide = prefs[Keys.CHAINS_GUIDE_DISMISSED] ?: false
        )
    }.distinctUntilChanged()

    suspend fun setChainsStarterSeeded(seeded: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.CHAINS_STARTER_SEEDED] = seeded }
    }

    suspend fun setChainsGuideDismissed(dismissed: Boolean) {
        appContext.calculatorDataStore.edit { it[Keys.CHAINS_GUIDE_DISMISSED] = dismissed }
    }

    val modesPrefsFlow: Flow<ModesPrefs> = safeDataFlow.map { prefs ->
        ModesPrefs(
            cookingStandard = prefs[Keys.MODES_COOKING_STD]
                .toEnumOrDefault(com.example.domain.modes.CookingStandard.METRIC),
            dataStandard = prefs[Keys.MODES_DATA_STD]
                .toEnumOrDefault(com.example.domain.modes.DataStandard.SI_DECIMAL),
            weekendPattern = prefs[Keys.MODES_WEEKEND_PATTERN]
                .toEnumOrDefault(com.example.domain.modes.WeekendPattern.SAT_SUN),
            currencyFrom = prefs[Keys.MODES_CURRENCY_FROM] ?: "USD",
            currencyTo = prefs[Keys.MODES_CURRENCY_TO] ?: "INR"
        )
    }.distinctUntilChanged()

    suspend fun setCookingStandard(standard: com.example.domain.modes.CookingStandard) {
        appContext.calculatorDataStore.edit { it[Keys.MODES_COOKING_STD] = standard.name }
    }

    suspend fun setDataStandard(standard: com.example.domain.modes.DataStandard) {
        appContext.calculatorDataStore.edit { it[Keys.MODES_DATA_STD] = standard.name }
    }

    suspend fun setWeekendPattern(pattern: com.example.domain.modes.WeekendPattern) {
        appContext.calculatorDataStore.edit { it[Keys.MODES_WEEKEND_PATTERN] = pattern.name }
    }

    suspend fun setCurrencyPair(from: String, to: String) {
        appContext.calculatorDataStore.edit {
            it[Keys.MODES_CURRENCY_FROM] = from
            it[Keys.MODES_CURRENCY_TO] = to
        }
    }

    suspend fun saveSessionState(
        expression: String,
        isResultDisplayed: Boolean,
        lastResultCanonical: String
    ) {
        appContext.calculatorDataStore.edit {
            it[Keys.EXPRESSION] = expression
            it[Keys.IS_RESULT_DISPLAYED] = isResultDisplayed
            it[Keys.LAST_RESULT_CANONICAL] = lastResultCanonical
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }

    private companion object {
        const val MAX_PERSISTED_MEMORY_LENGTH = 512
        const val THEME_CACHE_PREFS = "recall_theme_cache"
        const val CACHE_KEY_THEME_MODE = "theme_mode"
        const val CACHE_KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}
