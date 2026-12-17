package com.sentrix.beldex.ui.main

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.sentrix.beldex.data.AlertRecord
import com.sentrix.beldex.data.AndroidPrefsStore
import com.sentrix.beldex.data.DefaultDataRepository
import com.sentrix.beldex.data.IntervalDiff
import com.sentrix.beldex.data.MarketSnapshot
import com.sentrix.beldex.data.PricePoint
import com.sentrix.beldex.data.SentrixSettings
import com.sentrix.beldex.data.SentrixTab
import com.sentrix.beldex.data.formatInr
import com.sentrix.beldex.data.formatSignedInr
import com.sentrix.beldex.ui.components.AssetPillBadge
import com.sentrix.beldex.ui.components.BeldexPriceLineChart
import com.sentrix.beldex.ui.components.BeldexStatusPill
import com.sentrix.beldex.ui.components.QuickPresetChip
import com.sentrix.beldex.ui.components.SentrixShieldBadge
import com.sentrix.beldex.ui.components.SwapCardShell
import com.sentrix.beldex.ui.components.SwapLegContainer
import com.sentrix.beldex.ui.theme.BeldexAmber
import com.sentrix.beldex.ui.theme.BeldexBlack
import com.sentrix.beldex.ui.theme.BeldexBorder
import com.sentrix.beldex.ui.theme.BeldexBorderStrong
import com.sentrix.beldex.ui.theme.BeldexCard
import com.sentrix.beldex.ui.theme.BeldexCoral
import com.sentrix.beldex.ui.theme.BeldexElevated
import com.sentrix.beldex.ui.theme.BeldexGreen
import com.sentrix.beldex.ui.theme.BeldexGreenInk
import com.sentrix.beldex.ui.theme.BeldexLegBox
import com.sentrix.beldex.ui.theme.MonoFont
import com.sentrix.beldex.ui.theme.SentrixTheme
import com.sentrix.beldex.ui.theme.TextDim
import com.sentrix.beldex.ui.theme.TextMuted
import com.sentrix.beldex.ui.theme.TextPrimary
import com.sentrix.beldex.ui.theme.TextSecondary
import com.sentrix.beldex.util.AlertNotifier
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel? = null,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val resolvedViewModel: MainScreenViewModel = viewModel
        ?: viewModel { MainScreenViewModel(DefaultDataRepository(), settingsStore = AndroidPrefsStore(appContext)) }
    val state by resolvedViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )

    val systemDark = isSystemInDarkTheme()
    val resolvedDark = when (state.settings.themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    SideEffect {
        val activity = context as? ComponentActivity
        if (activity != null) {
            val barStyle = if (resolvedDark) {
                SystemBarStyle.dark(AndroidColor.parseColor("#060807"))
            } else {
                SystemBarStyle.light(AndroidColor.parseColor("#F2F7F3"), AndroidColor.parseColor("#F2F7F3"))
            }
            activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            resolvedViewModel.consumeToast()
        }
    }

    LaunchedEffect(state.pendingNotification) {
        state.pendingNotification?.let { (title, body) ->
            AlertNotifier.sendSurgeNotification(context, title, body)
            resolvedViewModel.consumeNotification()
        }
    }

    SentrixMainScaffold(
        state = state,
        snackbarHostState = snackbarHostState,
        onSelectTab = resolvedViewModel::selectTab,
        onRefreshNow = { resolvedViewModel.refreshAll(showSpinner = false) },
        onQuantityChange = resolvedViewModel::updateBdxQuantity,
        onSelectPreset = resolvedViewModel::selectPresetQuantity,
        onToggleSwapMode = resolvedViewModel::setSwapModeFloating,
        onOpenNexusSync = { resolvedViewModel.setNexusSyncDialogVisible(true) },
        onCopyNexusRate = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Nexus Selling Price", formatInr(state.nexusSellingPriceInr, 4))
            clipboard.setPrimaryClip(clip)
        },
        onSelectChartHours = resolvedViewModel::setChartHours,
        onToggleChartCurrency = resolvedViewModel::toggleChartCurrency,
        onOpenSellingLadder = resolvedViewModel::openSellingLadder,
        onLadderScrollDone = resolvedViewModel::consumeLadderScroll,
        onToggleAdminDialog = {
            if (state.isAdminUnlocked) resolvedViewModel.lockAdminSession() else resolvedViewModel.setAdminDialogVisible(true)
        },
        onAttemptLogin = resolvedViewModel::attemptAdminLogin,
        onDismissAdminDialog = { resolvedViewModel.setAdminDialogVisible(false) },
        onSaveSettings = resolvedViewModel::updateAdminSettings,
        onSimulateSurge = { pct ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            resolvedViewModel.triggerSimulatedSurge(pct, dispatchAlerts = true)
        },
        onApplyManualNexusRate = resolvedViewModel::applyManualNexusRate,
        onDismissNexusSync = { resolvedViewModel.setNexusSyncDialogVisible(false) },
        onSetThemeMode = resolvedViewModel::setThemeMode,
        onToggleTheme = { resolvedViewModel.toggleThemeMode(resolvedDark) },
        modifier = modifier,
    )
}

@Composable
internal fun SentrixMainScaffold(
    state: SentrixUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSelectTab: (SentrixTab) -> Unit = {},
    onRefreshNow: () -> Unit = {},
    onQuantityChange: (String) -> Unit = {},
    onSelectPreset: (Int) -> Unit = {},
    onToggleSwapMode: (Boolean) -> Unit = {},
    onOpenNexusSync: () -> Unit = {},
    onCopyNexusRate: () -> Unit = {},
    onSelectChartHours: (Int) -> Unit = {},
    onToggleChartCurrency: () -> Unit = {},
    onOpenSellingLadder: () -> Unit = {},
    onLadderScrollDone: () -> Unit = {},
    onToggleAdminDialog: () -> Unit = {},
    onAttemptLogin: (String, String) -> Unit = { _, _ -> },
    onDismissAdminDialog: () -> Unit = {},
    onSaveSettings: (SentrixSettings) -> Unit = {},
    onSimulateSurge: (Double) -> Unit = {},
    onApplyManualNexusRate: (Double?) -> Unit = {},
    onDismissNexusSync: () -> Unit = {},
    onSetThemeMode: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (state.settings.themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    SentrixTheme(darkTheme = isDarkTheme) {
        SentrixMainScaffoldBody(
            state = state,
            isDarkTheme = isDarkTheme,
            snackbarHostState = snackbarHostState,
            onSelectTab = onSelectTab,
            onRefreshNow = onRefreshNow,
            onQuantityChange = onQuantityChange,
            onSelectPreset = onSelectPreset,
            onToggleSwapMode = onToggleSwapMode,
            onOpenNexusSync = onOpenNexusSync,
            onCopyNexusRate = onCopyNexusRate,
            onSelectChartHours = onSelectChartHours,
            onToggleChartCurrency = onToggleChartCurrency,
            onOpenSellingLadder = onOpenSellingLadder,
            onLadderScrollDone = onLadderScrollDone,
            onToggleAdminDialog = onToggleAdminDialog,
            onAttemptLogin = onAttemptLogin,
            onDismissAdminDialog = onDismissAdminDialog,
            onSaveSettings = onSaveSettings,
            onSimulateSurge = onSimulateSurge,
            onApplyManualNexusRate = onApplyManualNexusRate,
            onDismissNexusSync = onDismissNexusSync,
            onSetThemeMode = onSetThemeMode,
            onToggleTheme = onToggleTheme,
            modifier = modifier,
        )
    }
}

@Composable
private fun SentrixMainScaffoldBody(
    state: SentrixUiState,
    isDarkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (SentrixTab) -> Unit,
    onRefreshNow: () -> Unit,
    onQuantityChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onToggleSwapMode: (Boolean) -> Unit,
    onOpenNexusSync: () -> Unit,
    onCopyNexusRate: () -> Unit,
    onSelectChartHours: (Int) -> Unit,
    onToggleChartCurrency: () -> Unit,
    onOpenSellingLadder: () -> Unit,
    onLadderScrollDone: () -> Unit,
    onToggleAdminDialog: () -> Unit,
    onAttemptLogin: (String, String) -> Unit,
    onDismissAdminDialog: () -> Unit,
    onSaveSettings: (SentrixSettings) -> Unit,
    onSimulateSurge: (Double) -> Unit,
    onApplyManualNexusRate: (Double?) -> Unit,
    onDismissNexusSync: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(BeldexBlack),
        containerColor = BeldexBlack,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = BeldexCard,
                    contentColor = BeldexGreen,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        topBar = {
            SentrixHeaderBar(
                state = state,
                isDarkTheme = isDarkTheme,
                onRefreshNow = onRefreshNow,
                onToggleTheme = onToggleTheme,
                onToggleAdmin = onToggleAdminDialog,
            )
        },
        bottomBar = {
            SentrixBottomBar(
                activeTab = state.activeTab,
                onSelectTab = onSelectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BeldexBlack)
                .padding(innerPadding),
        ) {
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = BeldexGreen)
                        Text("Syncing live Beldex (BDX) feeds...", color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                when (state.activeTab) {
                    SentrixTab.NEXUS_PORTAL -> NexusPortalFirstPage(
                        state = state,
                        onQuantityChange = onQuantityChange,
                        onSelectPreset = onSelectPreset,
                        onCopyNexusRate = {
                            onCopyNexusRate()
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied Nexus Rate (${formatInr(state.nexusSellingPriceInr, 4)})")
                            }
                        },
                        onOpenNexusSync = onOpenNexusSync,
                        onOpenAggregator = { onSelectTab(SentrixTab.AGGREGATOR) },
                        onOpenAdminConfig = { onSelectTab(SentrixTab.ALERTS_ADMIN) },
                    )

                    SentrixTab.AGGREGATOR -> MarketAggregatorPage(
                        state = state,
                        onQuantityChange = onQuantityChange,
                        onSelectPreset = onSelectPreset,
                        onToggleSwapMode = onToggleSwapMode,
                        onOpenNexusPortal = { onSelectTab(SentrixTab.NEXUS_PORTAL) },
                        onOpenNexusSync = onOpenNexusSync,
                        onSelectChartHours = onSelectChartHours,
                        onToggleChartCurrency = onToggleChartCurrency,
                        onLadderScrollDone = onLadderScrollDone,
                    )

                    SentrixTab.ALERTS_ADMIN -> AlertsAndAdminPage(
                        state = state,
                        onOpenAdminDialog = onToggleAdminDialog,
                        onSetThemeMode = onSetThemeMode,
                        onSaveSettings = onSaveSettings,
                        onSimulateSurge = onSimulateSurge,
                    )
                }
            }
        }
    }

    if (state.showAdminDialog) {
        AdminLoginModalDialog(
            errorMsg = state.adminError,
            onDismiss = onDismissAdminDialog,
            onSubmit = onAttemptLogin,
        )
    }

    if (state.showNexusSyncDialog) {
        NexusSyncModalDialog(
            currentOverride = state.manualNexusOverrideInr,
            configuredMarginInr = state.settings.nexusPremiumInr,
            configPaiseText = state.configPaiseText,
            onDismiss = onDismissNexusSync,
            onApplyRate = onApplyManualNexusRate,
        )
    }
}

@Composable
private fun SentrixHeaderBar(
    state: SentrixUiState,
    isDarkTheme: Boolean,
    onRefreshNow: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleAdmin: () -> Unit,
) {
    Surface(
        color = BeldexElevated,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    SentrixShieldBadge(size = 36.dp)
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "SENTRIX",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp,
                            )
                            BeldexStatusPill(
                                label = if (state.snapshot.isLiveFeed) "LIVE INR" else "LIVE SYNC",
                                isActive = true,
                            )
                        }
                        Text(
                            text = "2M CYCLE: ${state.countdownFormatted} • Nexus ${state.signedMarginInrText}",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontFamily = MonoFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleTheme,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, BeldexBorderStrong),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = if (isDarkTheme) "Light" else "Dark",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = onRefreshNow,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, BeldexBorderStrong),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = if (state.isRefreshing) "..." else "Scan",
                            color = BeldexGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Button(
                        onClick = onToggleAdmin,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isAdminUnlocked) BeldexCard else BeldexGreen,
                            contentColor = if (state.isAdminUnlocked) BeldexGreen else BeldexGreenInk,
                        ),
                        border = if (state.isAdminUnlocked) BorderStroke(1.dp, BeldexGreen) else null,
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = if (state.isAdminUnlocked) "Admin ON" else "Admin",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            HorizontalDivider(color = BeldexBorder)
        }
    }
}

@Composable
private fun SentrixBottomBar(
    activeTab: SentrixTab,
    onSelectTab: (SentrixTab) -> Unit,
) {
    Column {
        HorizontalDivider(color = BeldexBorder)
        NavigationBar(
            containerColor = BeldexElevated,
            contentColor = TextPrimary,
            tonalElevation = 0.dp,
        ) {
            SentrixTab.entries.forEach { tab ->
                val selected = tab == activeTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BeldexGreen,
                        selectedTextColor = BeldexGreen,
                        indicatorColor = BeldexGreen.copy(alpha = 0.14f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                    ),
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) BeldexGreen else BeldexLegBox),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when (tab) {
                                    SentrixTab.NEXUS_PORTAL -> "N"
                                    SentrixTab.AGGREGATOR -> "⇄"
                                    SentrixTab.ALERTS_ADMIN -> "A"
                                },
                                color = if (selected) BeldexGreenInk else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = MonoFont,
                            )
                        }
                    },
                    label = {
                        Text(
                            text = tab.title,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
            }
        }
    }
}

// =========================================================================
// PAGE 1 (DEFAULT FIRST PAGE): NEXUS.VIN SELLING PORTAL (BELDEX BLACK/GREEN)
// =========================================================================
@Composable
private fun NexusPortalFirstPage(
    state: SentrixUiState,
    onQuantityChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onCopyNexusRate: () -> Unit,
    onOpenNexusSync: () -> Unit,
    onOpenAggregator: () -> Unit,
    onOpenAdminConfig: () -> Unit,
) {
    val scroll = rememberScrollState()
    val snap = state.snapshot

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Header Banner
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BeldexStatusPill(label = "NEXUS.VIN PORTAL • ACTUAL ${state.signedMarginInrText} FORMULA")
            Text(
                text = "Nexus.vin Selling Portal.",
                color = TextPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = "Earn ${state.signedMarginInrText} Above Beldex Spot.",
                color = BeldexGreen,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "Updated every 2 minutes • Source: ${snap.sourceLabel} (${snap.updatedAtLabel})",
                color = TextMuted,
                fontSize = 11.sp,
                fontFamily = MonoFont,
            )
        }

        // SwapSpace Dual-Leg Nexus Payout Converter Card
        SwapCardShell(highlighted = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BeldexStatusPill(
                    label = if (state.manualNexusOverrideInr != null) "MANUAL SYNC ACTIVE" else "FORMULA RULE ACTIVE",
                )
                Text(
                    text = "30m: ${formatSignedInr(snap.diff30mInr)} (${String.format(java.util.Locale.US, "%+.2f%%", snap.diff30mPct)})",
                    color = if (snap.isPositive30m) BeldexGreen else BeldexCoral,
                    fontSize = 11.sp,
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                )
            }

            // LEG 1: You Sell on Nexus.vin
            SwapLegContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("You Sell on Nexus.vin", color = TextMuted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1000 to "1K", 5000 to "5K", 10000 to "10K", 50000 to "50K").forEach { (amt, lbl) ->
                            QuickPresetChip(
                                label = lbl,
                                selected = kotlin.math.abs(state.parsedQuantity - amt) < 0.0001,
                                onClick = { onSelectPreset(amt) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BasicTextField(
                        value = state.bdxQuantityInput,
                        onValueChange = onQuantityChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = MonoFont,
                        ),
                        cursorBrush = SolidColor(BeldexGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nexus_qty_input"),
                    )
                    AssetPillBadge(symbol = "BDX", monogram = "B")
                }

                HorizontalDivider(color = BeldexBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "1. Actual Spot: ${formatInr(state.actualInr, 4)}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = MonoFont,
                    )
                    Text(
                        text = "$${String.format(java.util.Locale.US, "%.4f", snap.currentUsd)} USD",
                        color = TextDim,
                        fontSize = 11.sp,
                        fontFamily = MonoFont,
                    )
                }
            }

            // Formula Margin Divider Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BeldexBlack,
                    border = BorderStroke(1.dp, BeldexGreen.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "2. Nexus Margin: ${state.signedMarginInrText} (${state.paiseWordText})",
                        color = BeldexGreen,
                        fontSize = 11.sp,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            // LEG 2: Total Nexus.vin Payout
            SwapLegContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Total Nexus.vin Payout", color = TextMuted, fontSize = 11.sp)
                    Text(
                        text = "Instant ${state.paiseSignedText} Formula",
                        color = BeldexGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFont,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatInr(state.nexusTotalPayoutInr, 2),
                        color = BeldexGreen,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = MonoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nexus_total_payout"),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AssetPillBadge(symbol = "INR", monogram = "₹")
                }

                HorizontalDivider(color = BeldexBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Regular Spot: ${formatInr(state.regularPayoutInr, 0)}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = MonoFont,
                    )
                    Text(
                        text = "Extra Profit: ${formatSignedInr(state.nexusExtraProfitInr, 2)}",
                        color = BeldexGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFont,
                    )
                }
            }

            // Primary CTAs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCopyNexusRate,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BeldexGreen, contentColor = BeldexGreenInk),
                ) {
                    Text("Copy Nexus Rate", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onOpenNexusSync,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BeldexGreen.copy(alpha = 0.45f)),
                ) {
                    Text("Manual Sync", color = BeldexGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Highlighted Execution Price Hero Card (#3 Nexus Selling Price)
        SwapCardShell(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = BeldexGreen, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "NEXUS PORTAL",
                            color = BeldexGreenInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = MonoFont,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Text("3. Nexus Selling Price", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                BeldexStatusPill(
                    label = String.format(java.util.Locale.US, "+%.2f%% vs Spot", state.nexusSpreadPct),
                    isActive = false,
                )
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = formatInr(state.nexusSellingPriceInr, 4),
                    color = BeldexGreen,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = MonoFont,
                    modifier = Modifier.testTag("nexus_selling_rate"),
                )
                Text(
                    text = "($${String.format(java.util.Locale.US, "%.4f", state.nexusSellingPriceUsd)} USD)",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = MonoFont,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }

            Text(
                text = "Formula Execution: Actual Beldex Rate (${formatInr(state.actualInr, 4)}) ${state.signedMarginInrText} margin.",
                color = TextMuted,
                fontSize = 12.sp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onOpenAdminConfig,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BeldexBorderStrong),
                ) {
                    Text(
                        text = if (state.isAdminUnlocked) "Edit ${state.paiseSignedText} / ₹7.50+ Target" else "Admin: Alerts & Margin",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                TextButton(onClick = onOpenAggregator) {
                    Text(
                        text = "Aggregator & Charts →",
                        color = BeldexGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        SentrixMarketsFooter(marginBadge = state.paiseSignedText)
    }
}

// =========================================================================
// PAGE 2: SWAPSPACE MARKET AGGREGATOR, MATRIX, CANVAS CHART & LADDER
// =========================================================================
@Composable
private fun MarketAggregatorPage(
    state: SentrixUiState,
    onQuantityChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onToggleSwapMode: (Boolean) -> Unit,
    onOpenNexusPortal: () -> Unit,
    onOpenNexusSync: () -> Unit,
    onSelectChartHours: (Int) -> Unit,
    onToggleChartCurrency: () -> Unit,
    onLadderScrollDone: () -> Unit,
) {
    val scroll = rememberScrollState()
    val snap = state.snapshot

    LaunchedEffect(state.scrollToLadderRequested) {
        if (state.scrollToLadderRequested) {
            scroll.animateScrollTo(scroll.maxValue)
            onLadderScrollDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Aggregate Beldex Rates & Liquidity",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
        )

        // SwapSpace Mode Comparator Card
        SwapCardShell {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BeldexBlack)
                    .border(1.dp, BeldexBorder, RoundedCornerShape(10.dp))
                    .padding(3.dp),
            ) {
                ModeSegmentButton(
                    label = "Floating (${state.paiseSignedText})",
                    selected = state.swapModeFloating,
                    onClick = { onToggleSwapMode(true) },
                    modifier = Modifier.weight(1f),
                )
                ModeSegmentButton(
                    label = "Target ${formatInr(state.settings.targetPeakInr)}+",
                    selected = !state.swapModeFloating,
                    onClick = { onToggleSwapMode(false) },
                    modifier = Modifier.weight(1f),
                )
            }

            SwapLegContainer {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("You Sell", color = TextMuted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1000 to "1K", 10000 to "10K", 50000 to "50K").forEach { (amt, lbl) ->
                            QuickPresetChip(lbl, kotlin.math.abs(state.parsedQuantity - amt) < 0.0001, { onSelectPreset(amt) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = state.bdxQuantityInput,
                        onValueChange = onQuantityChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black, fontFamily = MonoFont),
                        cursorBrush = SolidColor(BeldexGreen),
                        modifier = Modifier.weight(1f),
                    )
                    AssetPillBadge("BDX", "B")
                }
            }

            SwapLegContainer {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (state.swapModeFloating) "You Receive (Nexus Best)" else "Target Peak Projection",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = if (state.swapModeFloating) "${state.signedMarginInrText}/BDX" else "@ ₹${String.format(java.util.Locale.US, "%.2f", state.settings.targetPeakInr)}",
                        color = BeldexGreen,
                        fontSize = 11.sp,
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatInr(state.swapReceiveHeroInr, if (state.swapReceiveHeroInr < 100.0) 2 else 0),
                        color = BeldexGreen,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = MonoFont,
                        modifier = Modifier.weight(1f),
                    )
                    AssetPillBadge("INR", "₹")
                }
            }
        }

        // Ranked Offers Stack
        Text("RANKED OFFERS FOR ${String.format(java.util.Locale.US, "%,.0f", state.parsedQuantity)} BDX", color = TextMuted, fontSize = 11.sp, fontFamily = MonoFont, fontWeight = FontWeight.Bold)

        OfferComparisonRow(
            title = "Nexus.vin Selling Price",
            subtitle = "Per BDX: ${formatInr(state.nexusSellingPriceInr, 4)} (${state.paiseSignedText} Rule)",
            payout = formatInr(state.nexusTotalPayoutInr, 0),
            rightSub = "+${formatInr(state.nexusExtraProfitInr, 0)} edge",
            badge = "NEXUS ${state.paiseSignedText.uppercase()}",
            highlighted = true,
            onClick = onOpenNexusPortal,
        )

        OfferComparisonRow(
            title = "Indian Exchange Direct",
            subtitle = "CoinDCX / KoinBX: ${formatInr(state.indianExchangeRateInr, 2)} / BDX",
            payout = formatInr(state.indianExchangePayoutInr, 0),
            rightSub = "INR Direct Book",
            badge = "INDIA SPOT",
            highlighted = false,
            onClick = onOpenNexusSync,
        )

        OfferComparisonRow(
            title = "Global Spot Aggregate",
            subtitle = "KuCoin / CoinGecko: ${formatInr(state.actualInr, 2)} / BDX",
            payout = formatInr(state.regularPayoutInr, 0),
            rightSub = "$${String.format(java.util.Locale.US, "%,.2f", state.parsedQuantity * snap.currentUsd)} USD",
            badge = "GLOBAL",
            highlighted = false,
            onClick = {},
        )

        // Multi-Timeframe 2x3 Matrix
        SwapCardShell {
            Text("Multi-Timeframe Rate Matrix (INR ₹)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            val rows = snap.intervals.chunked(2)
            rows.forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item ->
                        IntervalMatrixTile(item = item, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Native Beldex Canvas Line Chart
        SwapCardShell {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Text("Beldex Price Trajectory", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("30m Reference & Live Ticks", color = TextMuted, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(1, 6, 24).forEach { h ->
                        QuickPresetChip("${h}H", state.chartHours == h, { onSelectChartHours(h) })
                    }
                    QuickPresetChip(
                        if (state.chartInrPrimary) "INR ₹" else "USD $",
                        selected = true,
                        onClick = onToggleChartCurrency,
                    )
                }
            }

            BeldexPriceLineChart(
                points = snap.chartPoints,
                useInr = state.chartInrPrimary,
            )
        }

        // Selling Strategy Ladder
        SwapCardShell {
            Text("Selling Strategy Ladder (INR)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            LadderTierRow("Current INR Exit", snap.currentInr, state.parsedQuantity, TextPrimary)
            LadderTierRow("+5% Surge Exit", snap.currentInr * 1.05, state.parsedQuantity, BeldexGreen)
            LadderTierRow("+10% High Demand", snap.currentInr * 1.10, state.parsedQuantity, BeldexGreen)
            LadderTierRow("+25% Peak Target", snap.currentInr * 1.25, state.parsedQuantity, BeldexCoral)
        }

        SentrixMarketsFooter(marginBadge = state.paiseSignedText)
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) BeldexGreen else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) BeldexGreenInk else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun OfferComparisonRow(
    title: String,
    subtitle: String,
    payout: String,
    rightSub: String,
    badge: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    SwapCardShell(
        highlighted = highlighted,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        color = if (highlighted) BeldexGreen else BeldexLegBox,
                        shape = RoundedCornerShape(5.dp),
                    ) {
                        Text(
                            text = badge,
                            color = if (highlighted) BeldexGreenInk else TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = MonoFont,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(subtitle, color = TextMuted, fontSize = 11.sp, fontFamily = MonoFont)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = payout,
                    color = if (highlighted) BeldexGreen else TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = MonoFont,
                )
                Text(
                    text = rightSub,
                    color = if (highlighted) BeldexGreen else TextDim,
                    fontSize = 10.sp,
                    fontFamily = MonoFont,
                )
            }
        }
    }
}

@Composable
private fun IntervalMatrixTile(item: IntervalDiff, modifier: Modifier = Modifier) {
    val positive = item.diffInr >= 0.0
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BeldexBlack)
            .border(1.dp, if (item.highlighted) BeldexGreen.copy(alpha = 0.45f) else BeldexBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = item.label.uppercase(),
            color = if (item.highlighted) BeldexGreen else TextMuted,
            fontSize = 10.sp,
            fontFamily = MonoFont,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = formatSignedInr(item.diffInr, 2),
            color = if (positive) BeldexGreen else BeldexCoral,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontFamily = MonoFont,
        )
        Text(
            text = String.format(java.util.Locale.US, "%+.2f%%", item.diffPct),
            color = TextSecondary,
            fontSize = 10.sp,
            fontFamily = MonoFont,
        )
    }
}

@Composable
private fun LadderTierRow(label: String, priceInr: Double, qty: Double, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BeldexBlack)
            .border(1.dp, BeldexBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text = "${formatInr(priceInr, 2)} → ${formatInr(priceInr * qty, 0)}",
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFont,
        )
    }
}

// =========================================================================
// PAGE 3: ADMIN AUTH, SURGE SIMULATOR, SMTP/₹7.50 CONFIG & ALERT HISTORY
// =========================================================================
@Composable
private fun AlertsAndAdminPage(
    state: SentrixUiState,
    onOpenAdminDialog: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSaveSettings: (SentrixSettings) -> Unit,
    onSimulateSurge: (Double) -> Unit,
) {
    val scroll = rememberScrollState()
    var thresholdText by remember(state.settings) { mutableStateOf(state.settings.surgeThresholdPct.toString()) }
    var peakInrText by remember(state.settings) { mutableStateOf(state.settings.targetPeakInr.toString()) }
    var premiumInrText by remember(state.settings) { mutableStateOf(state.settings.nexusPremiumInr.toString()) }
    var cooldownText by remember(state.settings) { mutableStateOf(state.settings.emailCooldownMinutes.toString()) }
    var emailToText by remember(state.settings) { mutableStateOf(state.settings.emailTo) }
    var cloudUrlText by remember(state.settings) { mutableStateOf(state.settings.cloudBackendUrl) }
    var emailEnabled by remember(state.settings) { mutableStateOf(state.settings.emailEnabled) }
    var smsEnabled by remember(state.settings) { mutableStateOf(state.settings.smsEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Alerts, Config & Admin Controls", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)

        // Appearance Theme Card (Available to all users)
        SwapCardShell {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Appearance Theme", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Current: ${state.settings.themeMode.replaceFirstChar { it.uppercase() }}", color = BeldexGreen, fontSize = 11.sp, fontFamily = MonoFont)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "System", "light" to "Light Mode", "dark" to "Dark Mode").forEach { (modeKey, modeLabel) ->
                    QuickPresetChip(
                        label = modeLabel,
                        selected = state.settings.themeMode == modeKey,
                        onClick = { onSetThemeMode(modeKey) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Admin Gate Banner
        SwapCardShell(highlighted = state.isAdminUnlocked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (state.isAdminUnlocked) "Admin Session Active (${state.adminUsername ?: "admin"})" else "Admin Credentials Required",
                        color = if (state.isAdminUnlocked) BeldexGreen else TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (state.isAdminUnlocked) {
                            "Surge simulator, ₹7.50+ peak rules & Google SMTP unlocked."
                        } else {
                            "Sign in with your authorized Sentrix administrator credentials to configure alerts or run simulations."
                        },
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenAdminDialog,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isAdminUnlocked) BeldexLegBox else BeldexGreen,
                        contentColor = if (state.isAdminUnlocked) BeldexGreen else BeldexGreenInk,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(if (state.isAdminUnlocked) "Lock" else "Unlock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Surge Simulator Card
        SwapCardShell {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Simulate 30-Min Surge (Push + Log)",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                BeldexStatusPill("ADMIN ONLY", isActive = false, accentColor = BeldexAmber)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3.5 to "+3.5%", 5.0 to "+5.0%", 10.0 to "+10%", 22.0 to "Peak 7.5+").forEach { (pct, label) ->
                    Button(
                        onClick = { onSimulateSurge(pct) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pct >= 15.0) BeldexCoral.copy(alpha = 0.2f) else BeldexLegBox,
                            contentColor = if (pct >= 15.0) BeldexCoral else BeldexGreen,
                        ),
                        border = BorderStroke(1.dp, if (pct >= 15.0) BeldexCoral.copy(alpha = 0.5f) else BeldexBorderStrong),
                    ) {
                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFont, maxLines = 1)
                    }
                }
            }
        }

        // Alert Thresholds & Google SMTP Config (Editable when Admin unlocked)
        SwapCardShell {
            Text("INR Thresholds, Nexus Margin & Google SMTP", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactAdminField("30m Surge %", thresholdText, { thresholdText = it }, state.isAdminUnlocked, Modifier.weight(1f))
                CompactAdminField("Peak Target ₹", peakInrText, { peakInrText = it }, state.isAdminUnlocked, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactAdminField("Nexus Margin ₹", premiumInrText, { premiumInrText = it }, state.isAdminUnlocked, Modifier.weight(1f))
                CompactAdminField("Cooldown (Min)", cooldownText, { cooldownText = it }, state.isAdminUnlocked, Modifier.weight(1f))
            }
            CompactAdminField("Google SMTP Recipient", emailToText, { emailToText = it }, state.isAdminUnlocked, Modifier.fillMaxWidth(), isNumber = false)
            CompactAdminField("Cloud Backend URL (Optional https://...)", cloudUrlText, { cloudUrlText = it }, state.isAdminUnlocked, Modifier.fillMaxWidth(), isNumber = false)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Google SMTP (30m Digest & ₹7.50+ Header)", color = TextSecondary, fontSize = 12.sp)
                Switch(
                    checked = emailEnabled,
                    onCheckedChange = { if (state.isAdminUnlocked) emailEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = BeldexGreenInk, checkedTrackColor = BeldexGreen),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Twilio SMS Notifications", color = TextSecondary, fontSize = 12.sp)
                Switch(
                    checked = smsEnabled,
                    onCheckedChange = { if (state.isAdminUnlocked) smsEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = BeldexGreenInk, checkedTrackColor = BeldexGreen),
                )
            }

            Button(
                onClick = {
                    onSaveSettings(
                        state.settings.copy(
                            surgeThresholdPct = thresholdText.toDoubleOrNull() ?: state.settings.surgeThresholdPct,
                            targetPeakInr = peakInrText.toDoubleOrNull() ?: state.settings.targetPeakInr,
                            nexusPremiumInr = premiumInrText.toDoubleOrNull() ?: state.settings.nexusPremiumInr,
                            emailCooldownMinutes = cooldownText.toIntOrNull() ?: state.settings.emailCooldownMinutes,
                            emailTo = emailToText.trim(),
                            cloudBackendUrl = cloudUrlText.trim(),
                            emailEnabled = emailEnabled,
                            smsEnabled = smsEnabled,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BeldexGreen, contentColor = BeldexGreenInk),
            ) {
                Text(if (state.isAdminUnlocked) "Save Admin Config" else "Unlock Admin to Save", fontWeight = FontWeight.ExtraBold)
            }
        }

        // Dispatched Alerts Log
        SwapCardShell {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dispatched Alerts Log", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${state.alertsHistory.size} alerts", color = BeldexGreen, fontSize = 11.sp, fontFamily = MonoFont)
            }
            if (state.alertsHistory.isEmpty()) {
                Text(
                    text = "No surges dispatched yet. Use Simulate above (when unlocked) or wait for live ₹7.50+ / 30m surges.",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            } else {
                state.alertsHistory.forEach { alert ->
                    AlertHistoryCard(alert)
                }
            }
        }

        SentrixMarketsFooter(marginBadge = state.paiseSignedText)
    }
}

@Composable
private fun SentrixMarketsFooter(marginBadge: String = "+45p") {
    val context = LocalContext.current
    val markets = remember(marginBadge) {
        listOf(
            Triple("Nexus.vin", "Portal ($marginBadge)", "https://nexus.vin"),
            Triple("KuCoin", "BDX / USDT", "https://www.kucoin.com/trade/BDX-USDT"),
            Triple("CoinGecko", "BDX / INR", "https://www.coingecko.com/en/coins/beldex"),
            Triple("CoinDCX", "India Book", "https://coindcx.com/trade/BDXUSDT"),
            Triple("KoinBX", "BDX / INR", "https://koinbx.com/trade/BDX-INR"),
            Triple("CoinPaprika", "Global Feed", "https://coinpaprika.com/coin/bdx-beldex/"),
        )
    }

    SwapCardShell {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("LIVE BELDEX MARKETS", color = BeldexGreen, fontSize = 11.sp, fontFamily = MonoFont, fontWeight = FontWeight.Bold)
            BeldexStatusPill("2M SYNC", isActive = true)
        }

        markets.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { (name, desc, url) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BeldexBlack)
                            .border(1.dp, BeldexBorderStrong, RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("↗", color = BeldexGreen, fontSize = 12.sp, fontFamily = MonoFont, fontWeight = FontWeight.Bold)
                        }
                        Text(desc, color = TextMuted, fontSize = 10.sp, fontFamily = MonoFont)
                    }
                }
            }
        }

        HorizontalDivider(color = BeldexBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("SENTRIX • BDX", color = TextDim, fontSize = 10.sp, fontFamily = MonoFont)
            Text(
                text = "Designed & Loved with Braddy ♥",
                color = BeldexGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CompactAdminField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    isNumber: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        label = { Text(label, fontSize = 11.sp) },
        keyboardOptions = if (isNumber) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BeldexGreen,
            unfocusedBorderColor = BeldexBorderStrong,
            focusedLabelColor = BeldexGreen,
            unfocusedLabelColor = TextMuted,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            disabledTextColor = TextDim,
            disabledBorderColor = BeldexBorder,
        ),
        modifier = modifier,
    )
}

@Composable
private fun AlertHistoryCard(alert: AlertRecord) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BeldexBlack)
            .border(1.dp, BeldexBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(alert.alertType, color = BeldexGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFont)
            Text(alert.timestamp, color = TextDim, fontSize = 10.sp, fontFamily = MonoFont)
        }
        Text(
            text = "${formatInr(alert.priceInr, 2)} (${String.format(java.util.Locale.US, "%+.2f%%", alert.diffPct)}) • ${alert.channels.joinToString(", ")}",
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MonoFont,
        )
        Text(alert.message, color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun AdminLoginModalDialog(
    errorMsg: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BeldexCard,
        title = { Text("Sentrix Admin Login", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter authorized Sentrix administrator credentials to unlock settings & alerts.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeldexGreen,
                        focusedLabelColor = BeldexGreen,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeldexGreen,
                        focusedLabelColor = BeldexGreen,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg, color = BeldexCoral, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(username, password) },
                colors = ButtonDefaults.buttonColors(containerColor = BeldexGreen, contentColor = BeldexGreenInk),
            ) {
                Text("Unlock", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
    )
}

@Composable
private fun NexusSyncModalDialog(
    currentOverride: Double?,
    configuredMarginInr: Double,
    configPaiseText: String,
    onDismiss: () -> Unit,
    onApplyRate: (Double?) -> Unit,
) {
    var rateText by remember { mutableStateOf(currentOverride?.toString() ?: "") }
    val marginStr = String.format(java.util.Locale.US, "%.2f", configuredMarginInr)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BeldexCard,
        title = { Text("Nexus.vin Manual Sync Bridge", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Override Nexus.vin INR quote manually or leave blank to use Actual + ₹$marginStr formula:",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Nexus INR Quote (e.g. 6.95)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeldexGreen,
                        focusedLabelColor = BeldexGreen,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyRate(rateText.toDoubleOrNull()) },
                colors = ButtonDefaults.buttonColors(containerColor = BeldexGreen, contentColor = BeldexGreenInk),
            ) {
                Text("Apply Rate", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onApplyRate(null)
                onDismiss()
            }) {
                Text("Reset $configPaiseText Formula", color = TextMuted)
            }
        },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SentrixNexusFirstPagePreview() {
    SentrixTheme {
        SentrixMainScaffold(
            state = SentrixUiState(
                isLoading = false,
                snapshot = MarketSnapshot(
                    currentInr = 6.41,
                    currentUsd = 0.0697,
                    past30mInr = 6.32,
                    isLiveFeed = true,
                    updatedAtLabel = "09:10:00 PM",
                    intervals = listOf(
                        IntervalDiff("5m Diff", null, 0.01, 0.16),
                        IntervalDiff("10m Cycle", "10M", 0.03, 0.47, true),
                        IntervalDiff("15m Diff", null, 0.05, 0.78),
                        IntervalDiff("30m Target", "30M", 0.09, 1.42, true),
                    ),
                    chartPoints = listOf(
                        PricePoint("20:40", 6.31, 0.0686, 6.32, 0.0687),
                        PricePoint("20:50", 6.36, 0.0692, 6.32, 0.0687),
                        PricePoint("21:00", 6.41, 0.0697, 6.32, 0.0687),
                    ),
                ),
            ),
        )
    }
}
