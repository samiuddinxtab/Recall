package com.example.data.modes

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CalculatorDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModesDatabaseRobolectricTest {
    private lateinit var db: CalculatorDatabase
    private lateinit var finRepo: FinancialRepository
    private lateinit var currRepo: CurrencyRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CalculatorDatabase::class.java
        ).allowMainThreadQueries().build()
        finRepo = FinancialRepository(db.financialDao())
        currRepo = CurrencyRepository(db.currencyDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsDefaultTaxPresetsIdempotently_andSavesScenarios() = runBlocking {
        finRepo.ensureDefaultTaxPresets()
        finRepo.ensureDefaultTaxPresets()
        assertEquals(6, finRepo.observeTaxPresets().first().size)

        val saved = finRepo.saveScenario("LOAN", "Home Loan", "1580.17/mo", "v1\u001Fp\u001E250000")
        assertEquals(1, finRepo.observeScenarios().first().size)
        finRepo.deleteScenario(saved.id)
        assertEquals(0, finRepo.observeScenarios().first().size)
        finRepo.restoreScenario(saved)
        assertEquals(1, finRepo.observeScenarios().first().size)
        finRepo.clearAllScenarios()
        assertEquals(0, finRepo.observeScenarios().first().size)
    }

    @Test
    fun seeds24OfflineCurrencies_andSupportsTravelProfilesAndCascadeReset() = runBlocking {
        currRepo.ensureBaselineProfileSeeded()
        val profiles = currRepo.observeProfiles().first()
        assertEquals(1, profiles.size)
        assertEquals(24, currRepo.observeRates(profiles.first().id).first().size)

        val trip = currRepo.createTravelProfile("Tokyo Trip", "Offline rates", profiles.first().id)
        currRepo.setCustomRate(trip.id, "JPY", BigDecimal("160"))
        val tripRates = currRepo.observeRates(trip.id).first()
        assertTrue(tripRates.first { it.code == "JPY" }.isCustomOverride)

        currRepo.resetProfileToBaseline(trip.id)
        val resetRates = currRepo.observeRates(trip.id).first()
        assertTrue(resetRates.none { it.isCustomOverride })

        currRepo.deleteProfile(trip.id)
        assertEquals(1, currRepo.observeProfiles().first().size)
    }
}
