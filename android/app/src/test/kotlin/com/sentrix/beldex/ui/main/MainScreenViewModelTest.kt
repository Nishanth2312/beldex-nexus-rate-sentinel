package com.sentrix.beldex.ui.main

import com.sentrix.beldex.data.AlertRecord
import com.sentrix.beldex.data.DataRepository
import com.sentrix.beldex.data.MarketSnapshot
import com.sentrix.beldex.data.SentrixSettings
import com.sentrix.beldex.data.SentrixTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultScreen_isNexusPortalFirst_with45PaiseFormula() = runTest(testDispatcher) {
        val vm = MainScreenViewModel(FakeSentrixRepository(), enableAutoLoop = false)
        assertEquals(SentrixTab.NEXUS_PORTAL, vm.uiState.value.activeTab)

        vm.refreshAll()
        val state = vm.uiState.value
        assertEquals(6.40, state.actualInr, 0.001)
        assertEquals(6.85, state.nexusSellingPriceInr, 0.001)
        assertEquals(68500.0, state.nexusTotalPayoutInr, 0.01)
        assertEquals(4500.0, state.nexusExtraProfitInr, 0.01)
    }

    @Test
    fun adminAuth_andSurgeSimulation_updatesSnapshotAndHistory() = runTest(testDispatcher) {
        val vm = MainScreenViewModel(FakeSentrixRepository(), enableAutoLoop = false)
        vm.refreshAll()

        // Locked initially -> simulation opens admin dialog instead of mutating
        vm.triggerSimulatedSurge(10.0, dispatchAlerts = true)
        assertTrue(vm.uiState.value.showAdminDialog)
        assertFalse(vm.uiState.value.isAdminUnlocked)

        // Login succeeds with valid admin credentials
        vm.attemptAdminLogin("admin", "Admin@Beldex2026!")
        assertTrue(vm.uiState.value.isAdminUnlocked)
        assertFalse(vm.uiState.value.showAdminDialog)

        // Trigger +20% simulated surge to cross ₹7.50 peak
        vm.triggerSimulatedSurge(20.0, dispatchAlerts = true)
        assertEquals(1, vm.uiState.value.alertsHistory.size)
        assertEquals("PEAK ₹7.50+", vm.uiState.value.alertsHistory.first().alertType)
    }

    @Test
    fun dynamicNexusMargin_updatesAllFormulaLabelsAndManualOverrideSpread() = runTest(testDispatcher) {
        val vm = MainScreenViewModel(FakeSentrixRepository(), enableAutoLoop = false)
        vm.refreshAll()
        vm.attemptAdminLogin("admin", "Admin@Beldex2026!")

        vm.updateAdminSettings(
            SentrixSettings(
                nexusPremiumInr = 0.40,
                cloudBackendUrl = "https://sentrix-cloud.example.com/",
            ),
        )
        assertEquals("+40p", vm.uiState.value.paiseSignedText)
        assertEquals("+₹0.40", vm.uiState.value.signedMarginInrText)
        assertEquals("40 Paise", vm.uiState.value.paiseWordText)
        assertEquals("https://sentrix-cloud.example.com/", vm.uiState.value.settings.cloudBackendUrl)

        // Variable daily spot override of ₹6.90 vs actual ₹6.40 => +₹0.50 (+50p)
        vm.applyManualNexusRate(6.90)
        assertEquals("+50p", vm.uiState.value.paiseSignedText)
        assertEquals("+₹0.50", vm.uiState.value.signedMarginInrText)
        assertEquals("50 Paise", vm.uiState.value.paiseWordText)
    }

    @Test
    fun namedAdmins_andLightDarkThemeSwitch_workCleanly() = runTest(testDispatcher) {
        val vm = MainScreenViewModel(FakeSentrixRepository(), enableAutoLoop = false)

        vm.attemptAdminLogin("Harish", "WrongPassword")
        assertFalse(vm.uiState.value.isAdminUnlocked)

        listOf(
            "Harish" to "Harish@Sentrix2026!",
            "Karthik" to "Karthik@Sentrix2026!",
            "Yogesh" to "Yogesh@Sentrix2026!",
        ).forEach { (user, pass) ->
            vm.lockAdminSession()
            vm.attemptAdminLogin(user, pass)
            assertTrue(vm.uiState.value.isAdminUnlocked)
            assertEquals(user, vm.uiState.value.adminUsername)
        }

        vm.setThemeMode("light")
        assertEquals("light", vm.uiState.value.settings.themeMode)
        vm.toggleThemeMode(currentlyDark = false)
        assertEquals("dark", vm.uiState.value.settings.themeMode)
    }

    @Test
    fun lowAndFractionalBdxQuantities_updatePayoutsImmediatelyWithoutStickingOrClamping() = runTest(testDispatcher) {
        val vm = MainScreenViewModel(FakeSentrixRepository(), enableAutoLoop = false)
        vm.refreshAll()

        // Typing "1" must immediately compute 1 BDX payout instead of sticking at 10,000 BDX
        vm.updateBdxQuantity("1")
        assertEquals(1.0, vm.uiState.value.parsedQuantity, 0.0001)
        assertEquals(6.40, vm.uiState.value.regularPayoutInr, 0.001)
        assertEquals(6.85, vm.uiState.value.nexusTotalPayoutInr, 0.001)
        assertEquals(0.45, vm.uiState.value.nexusExtraProfitInr, 0.001)
        assertEquals(6.85, vm.uiState.value.swapReceiveHeroInr, 0.001)

        // Sub-unit decimals like "0.5" must not be clamped up to 1.0
        vm.updateBdxQuantity("0.5")
        assertEquals(0.5, vm.uiState.value.parsedQuantity, 0.0001)
        assertEquals(3.425, vm.uiState.value.nexusTotalPayoutInr, 0.001)

        // Explicit "0", ".", or clearing via backspace must immediately show zero instead of snapping to 10,000
        vm.updateBdxQuantity("0")
        assertEquals(0.0, vm.uiState.value.parsedQuantity, 0.0001)
        assertEquals(0.0, vm.uiState.value.nexusTotalPayoutInr, 0.001)

        vm.updateBdxQuantity("")
        assertEquals(0.0, vm.uiState.value.parsedQuantity, 0.0001)
        assertEquals(0.0, vm.uiState.value.nexusTotalPayoutInr, 0.001)

        // Multiple dots are sanitized to a single decimal separator
        vm.updateBdxQuantity("0.2.5")
        assertEquals("0.25", vm.uiState.value.bdxQuantityInput)
        assertEquals(0.25, vm.uiState.value.parsedQuantity, 0.0001)
    }
}

private class FakeSentrixRepository : DataRepository {
    override suspend fun fetchMarketSnapshot(settings: SentrixSettings): MarketSnapshot =
        MarketSnapshot(
            currentInr = 6.40,
            currentUsd = 0.070,
            fxUsdInr = 91.4285,
            past30mInr = 6.35,
            past30mUsd = 0.0694,
            indianExchangeInr = 6.72,
            sourceLabel = "Test Feed",
            isLiveFeed = true,
            updatedAtLabel = "12:00 PM",
        )

    override suspend fun fetchAlertsHistory(cloudBackendUrl: String): List<AlertRecord> = emptyList()

    override suspend fun loginAdmin(username: String, password: String, cloudBackendUrl: String): Result<String> {
        val valid = mapOf(
            "admin" to "Admin@Beldex2026!",
            "Harish" to "Harish@Sentrix2026!",
            "Karthik" to "Karthik@Sentrix2026!",
            "Yogesh" to "Yogesh@Sentrix2026!",
        )
        return if (valid[username] == password) {
            Result.success("fake-token-$username")
        } else {
            Result.failure(IllegalArgumentException("Invalid"))
        }
    }

    override suspend fun simulateSurge(
        pct: Double,
        triggerAlerts: Boolean,
        baseInr: Double,
        token: String?,
        cloudBackendUrl: String,
    ): Pair<MarketSnapshot, AlertRecord> {
        val bumped = baseInr * (1.0 + pct / 100.0)
        return MarketSnapshot(currentInr = bumped, past30mInr = baseInr) to AlertRecord(
            id = "1",
            timestamp = "12:01 PM",
            alertType = if (bumped >= 7.50) "PEAK ₹7.50+" else "SIMULATED SURGE",
            priceInr = bumped,
            diffPct = pct,
            message = "Test surge",
            channels = listOf("PUSH"),
        )
    }
}
