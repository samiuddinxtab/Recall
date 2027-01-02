package com.example.ui.modes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.data.modes.CurrencyProfileEntity
import com.example.data.modes.CurrencyRateEntity
import com.example.data.modes.CurrencyRepository
import com.example.domain.modes.CookingStandard
import com.example.domain.modes.CurrencyEngine
import com.example.domain.modes.DataStandard
import com.example.domain.modes.UnitCatalog
import com.example.domain.modes.UnitCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

sealed interface ConverterFeedback {
    data class RatesImported(val count: Int, val ignored: Int) : ConverterFeedback
    data object ProfileCreated : ConverterFeedback
    data object RatesResetToBaseline : ConverterFeedback
    data object RateUpdated : ConverterFeedback
}

data class ConverterUiState(
    val category: UnitCategory = UnitCategory.CURRENCY,
    val inputText: String = "100",
    val cookingStandard: CookingStandard = CookingStandard.METRIC,
    val dataStandard: DataStandard = DataStandard.SI_DECIMAL,
    val fromUnitId: String = "m",
    val toUnitId: String = "ft",
    // Currency
    val currencyFrom: String = "USD",
    val currencyTo: String = "INR",
    val profiles: List<CurrencyProfileEntity> = emptyList(),
    val activeProfileId: String = CurrencyRepository.BASELINE_PROFILE_ID,
    val rates: List<CurrencyRateEntity> = emptyList(),
    val isDbLoaded: Boolean = false
) {
    val activeProfile: CurrencyProfileEntity?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    val hasAnyCustomOverride: Boolean
        get() = rates.any { it.isCustomOverride }

    val numericInput: BigDecimal
        get() = inputText.toBigDecimalOrNull() ?: BigDecimal.ZERO

    fun rateFor(code: String): BigDecimal {
        if (code.equals("USD", ignoreCase = true)) return BigDecimal.ONE
        val fromDb = rates.firstOrNull { it.code.equals(code, ignoreCase = true) }?.rateFromUsd?.toBigDecimalOrNull()
        return fromDb ?: CurrencyEngine.infoFor(code).baselineRateFromUsd.toBigDecimal()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConverterViewModel(
    private val currencyRepo: CurrencyRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConverterUiState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<ConverterFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<ConverterFeedback> = _feedback.asSharedFlow()

    private val activeProfileIdFlow = MutableStateFlow(CurrencyRepository.BASELINE_PROFILE_ID)

    init {
        viewModelScope.launch {
            currencyRepo.ensureBaselineProfileSeeded()
        }
        viewModelScope.launch {
            settingsRepo.modesPrefsFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        cookingStandard = prefs.cookingStandard,
                        dataStandard = prefs.dataStandard,
                        currencyFrom = prefs.currencyFrom,
                        currencyTo = prefs.currencyTo
                    )
                }
            }
        }
        viewModelScope.launch {
            currencyRepo.observeProfiles().collect { profiles ->
                val active = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull()
                val activeId = active?.id ?: CurrencyRepository.BASELINE_PROFILE_ID
                activeProfileIdFlow.value = activeId
                _uiState.update {
                    it.copy(
                        profiles = profiles,
                        activeProfileId = activeId,
                        isDbLoaded = true
                    )
                }
            }
        }
        viewModelScope.launch {
            activeProfileIdFlow
                .flatMapLatest { id ->
                    if (id.isBlank()) flowOf(emptyList()) else currencyRepo.observeRates(id)
                }
                .collect { rates ->
                    _uiState.update { it.copy(rates = rates) }
                }
        }
    }

    fun selectCategory(category: UnitCategory) {
        _uiState.update { s ->
            if (category == UnitCategory.CURRENCY) {
                s.copy(category = category)
            } else {
                val units = UnitCatalog.unitsFor(category, s.cookingStandard, s.dataStandard)
                s.copy(
                    category = category,
                    fromUnitId = units.firstOrNull()?.id ?: s.fromUnitId,
                    toUnitId = units.getOrNull(1)?.id ?: units.firstOrNull()?.id ?: s.toUnitId
                )
            }
        }
    }

    fun updateInput(raw: String) {
        val sb = StringBuilder()
        var hasDot = false
        for ((idx, c) in raw.withIndex()) {
            if (c == '-' && idx == 0 && _uiState.value.category == UnitCategory.TEMPERATURE) sb.append(c)
            else if (c.isDigit()) sb.append(c)
            else if (c == '.' && !hasDot) {
                hasDot = true
                sb.append(c)
            }
            if (sb.length >= 16) break
        }
        _uiState.update { it.copy(inputText = sb.toString()) }
    }

    fun selectFromUnit(id: String) = _uiState.update { it.copy(fromUnitId = id) }
    fun selectToUnit(id: String) = _uiState.update { it.copy(toUnitId = id) }

    fun swap() {
        _uiState.update { s ->
            if (s.category == UnitCategory.CURRENCY) {
                viewModelScope.launch { settingsRepo.setCurrencyPair(s.currencyTo, s.currencyFrom) }
                s.copy(currencyFrom = s.currencyTo, currencyTo = s.currencyFrom)
            } else {
                s.copy(fromUnitId = s.toUnitId, toUnitId = s.fromUnitId)
            }
        }
    }

    fun setCookingStandard(standard: CookingStandard) {
        val units = UnitCatalog.unitsFor(UnitCategory.COOKING, standard, _uiState.value.dataStandard)
        _uiState.update {
            it.copy(
                cookingStandard = standard,
                fromUnitId = units.firstOrNull { u -> u.id.startsWith("cup") }?.id ?: units.first().id,
                toUnitId = "ml"
            )
        }
        viewModelScope.launch { settingsRepo.setCookingStandard(standard) }
    }

    fun setDataStandard(standard: DataStandard) {
        val units = UnitCatalog.unitsFor(UnitCategory.DATA_STORAGE, _uiState.value.cookingStandard, standard)
        _uiState.update {
            it.copy(
                dataStandard = standard,
                fromUnitId = units.getOrNull(3)?.id ?: units.first().id,
                toUnitId = units.getOrNull(2)?.id ?: units.first().id
            )
        }
        viewModelScope.launch { settingsRepo.setDataStandard(standard) }
    }

    fun selectCurrencyFrom(code: String) {
        _uiState.update { it.copy(currencyFrom = code) }
        viewModelScope.launch { settingsRepo.setCurrencyPair(code, _uiState.value.currencyTo) }
    }

    fun selectCurrencyTo(code: String) {
        _uiState.update { it.copy(currencyTo = code) }
        viewModelScope.launch { settingsRepo.setCurrencyPair(_uiState.value.currencyFrom, code) }
    }

    fun setCustomCurrencyRate(code: String, rateText: String, isInverseInput: Boolean) {
        val raw = rateText.replace(",", "").toBigDecimalOrNull() ?: return
        if (raw <= BigDecimal.ZERO) return
        val rateFromUsd = if (isInverseInput) CurrencyEngine.inverseRate(raw) else raw
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            currencyRepo.setCustomRate(profileId, code, rateFromUsd)
            _feedback.tryEmit(ConverterFeedback.RateUpdated)
        }
    }

    fun importQuickPaste(rawText: String) {
        val parsed = CurrencyEngine.parseQuickPasteRates(rawText)
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            if (parsed.parsed.isNotEmpty()) {
                currencyRepo.applyQuickPasteRates(profileId, parsed.parsed)
            }
            _feedback.tryEmit(ConverterFeedback.RatesImported(parsed.parsed.size, parsed.ignoredCount))
        }
    }

    fun createTravelProfile(name: String, note: String) {
        val currentId = _uiState.value.activeProfileId
        viewModelScope.launch {
            currencyRepo.createTravelProfile(name, note, currentId)
            _feedback.tryEmit(ConverterFeedback.ProfileCreated)
        }
    }

    fun activateProfile(profileId: String) {
        viewModelScope.launch { currencyRepo.setActiveProfile(profileId) }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch { currencyRepo.deleteProfile(profileId) }
    }

    fun resetActiveProfileToBaseline() {
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            currencyRepo.resetProfileToBaseline(profileId)
            _feedback.tryEmit(ConverterFeedback.RatesResetToBaseline)
        }
    }

    class Factory(
        private val currencyRepo: CurrencyRepository,
        private val settingsRepo: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ConverterViewModel(currencyRepo, settingsRepo) as T
    }
}
