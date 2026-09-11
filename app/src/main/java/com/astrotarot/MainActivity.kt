package com.astrotarot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.astrotarot.billing.BillingManager
import com.astrotarot.billing.PlayBillingManager
import com.astrotarot.daily.DailySkyScheduler
import com.astrotarot.data.DailySkyStore
import com.astrotarot.data.NatalStore
import com.astrotarot.data.ReminderTime
import com.astrotarot.engine.domain.model.NatalChart
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.ReadingViewModel
import com.astrotarot.ui.SoundManager
import com.astrotarot.ui.screens.DiscardReadingDialog
import com.astrotarot.ui.screens.InfoScreen
import com.astrotarot.ui.screens.LoadingScreen
import com.astrotarot.ui.screens.ReadingScreen
import com.astrotarot.ui.screens.WelcomeScreen
import com.astrotarot.ui.theme.AstroTarotTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var soundManager: SoundManager

    // Composition root for billing (see docs/monetization.md): the real Play
    // Billing-backed manager, not the Noop stub — swapping this line back to
    // NoopBillingManager(applicationContext) is the entire rollback path if
    // the real integration ever needs to be pulled.
    private lateinit var billingManager: BillingManager

    // "Your Sky": the reader's on-device birth data (see docs and NatalStore).
    private lateinit var natalStore: NatalStore

    // "The Daily Sky": opt-in daily reminder settings (see DailySkyStore/Scheduler).
    private lateinit var dailySkyStore: DailySkyStore

    // Set true when the app is launched (or re-entered) from the Daily Sky reminder
    // notification, so the composition can fire off a Today's Sky draw. A Compose
    // state so both the cold-start read below and onNewIntent can drive it.
    private var pendingTodaysSky by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        soundManager = SoundManager(applicationContext)
        billingManager = PlayBillingManager(applicationContext)
        billingManager.startConnection()
        natalStore = NatalStore(applicationContext)
        dailySkyStore = DailySkyStore(applicationContext)
        pendingTodaysSky = intent?.getBooleanExtra(EXTRA_OPEN_TODAYS_SKY, false) == true
        enableEdgeToEdge()
        setContent {
            AstroTarotTheme {
                CompositionLocalProvider(LocalSoundManager provides soundManager) {
                // Draw-time gate for "Your Sky": a natal chart reaches the engine ONLY
                // when the Full Sky is purchased AND the toggle is on AND birth data is
                // set — otherwise null, so the natal weighting stays behind the purchase.
                // The chart itself is memoized in NatalStore (keyed by birth data), so a
                // daily-cadence draw no longer recomputes a full ephemeris pass each time.
                val natalChartProvider: () -> NatalChart? = {
                    if (billingManager.fullSkyUnlocked.value &&
                        natalStore.isReadAgainstChart() &&
                        natalStore.currentBirthData() != null
                    ) {
                        natalStore.natalChart()
                    } else {
                        null
                    }
                }
                val vm: ReadingViewModel = viewModel(
                    factory = ReadingViewModel.factory(applicationContext, natalChartProvider),
                )
                val state by vm.state.collectAsState()
                val history by vm.history.collectAsState()
                val fullSkyUnlocked by billingManager.fullSkyUnlocked.collectAsState()
                val natalEnabled by natalStore.readAgainstChart.collectAsState()
                val birthData by natalStore.birthData.collectAsState()
                val dailySkyEnabled by dailySkyStore.enabled.collectAsState()
                val dailySkyTime by dailySkyStore.reminderTime.collectAsState()
                var showInfo by remember { mutableStateOf(false) }
                // True while a "Discard this reading?" prompt is up, guarding the exit
                // from an unsaved Success state (New Reading button or back gesture).
                var pendingDiscard by remember { mutableStateOf(false) }
                // Set true when the reader enables the reminder but denies the
                // POST_NOTIFICATIONS permission, so the UI can explain it stayed off.
                var notificationsDenied by remember { mutableStateOf(false) }
                val billingScope = rememberCoroutineScope()

                // Fires a Today's Sky draw when we arrive from the reminder notification:
                // a single card, natal-weighted if eligible, cast at the current location
                // via the normal GPS/last-known flow (startReading). Guarded so it runs
                // once per launch intent.
                LaunchedEffect(pendingTodaysSky) {
                    if (pendingTodaysSky) {
                        pendingTodaysSky = false
                        vm.startReading(System.currentTimeMillis(), Spreads.SINGLE)
                    }
                }

                // Casts Today's Sky from the Welcome screen's one-tap entry (same draw
                // as the notification path).
                val onTodaysSky: () -> Unit = {
                    vm.startReading(System.currentTimeMillis(), Spreads.SINGLE)
                }

                // POST_NOTIFICATIONS is a runtime permission on Android 13+. We ask for
                // it the first time the reader enables the reminder; if it is denied, the
                // reminder stays off with a short explanation rather than silently failing.
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        notificationsDenied = false
                        dailySkyStore.setEnabled(true)
                        DailySkyScheduler.enable(applicationContext, dailySkyStore.currentTime())
                    } else {
                        dailySkyStore.setEnabled(false)
                        notificationsDenied = true
                    }
                }

                val onDailySkyEnabledChange: (Boolean) -> Unit = { enabled ->
                    if (!enabled) {
                        dailySkyStore.setEnabled(false)
                        DailySkyScheduler.disable(applicationContext)
                        notificationsDenied = false
                    } else {
                        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                this@MainActivity, Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            notificationsDenied = false
                            dailySkyStore.setEnabled(true)
                            DailySkyScheduler.enable(applicationContext, dailySkyStore.currentTime())
                        } else {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                val onDailySkyTimeChange: (Int, Int) -> Unit = { hour, minute ->
                    dailySkyStore.setReminderTime(hour, minute)
                    if (dailySkyStore.isEnabled()) {
                        DailySkyScheduler.reschedule(applicationContext, ReminderTime(hour, minute))
                    }
                }

                // Leaves the reading on screen, confirming first if it was never kept —
                // shared by the "New Reading" button and the back gesture below.
                val requestLeaveReading: () -> Unit = leave@ {
                    val current = state as? ReadingUiState.Success ?: return@leave
                    if (current.isSaved) vm.reset() else pendingDiscard = true
                }

                // System back should return to the Welcome screen from Reading/Info
                // instead of exiting the app; on Welcome itself, default behavior (exit)
                // is left untouched. While a reading is loading, back cancels the
                // in-flight work instead of exiting the app entirely.
                BackHandler(enabled = showInfo) { showInfo = false }
                BackHandler(
                    enabled = !showInfo &&
                        (state is ReadingUiState.FetchingLocation || state is ReadingUiState.Calculating),
                ) { vm.cancel() }
                BackHandler(enabled = !showInfo && state is ReadingUiState.Success) { requestLeaveReading() }

                if (pendingDiscard) {
                    DiscardReadingDialog(
                        onConfirm = { pendingDiscard = false; vm.reset() },
                        onDismiss = { pendingDiscard = false },
                    )
                }

                if (showInfo) {
                    InfoScreen(
                        onBack = { showInfo = false },
                        modifier = Modifier.fillMaxSize(),
                        // Debug-only dev unlock: flip the Full Sky entitlement locally,
                        // no purchase, to test premium features and their locked states.
                        showDevTools = BuildConfig.DEBUG,
                        devUnlocked = fullSkyUnlocked,
                        onToggleDevUnlock = { billingManager.setEntitlementForTesting(it) },
                    )
                } else {
                    when (val s = state) {
                        is ReadingUiState.Idle,
                        is ReadingUiState.Error ->
                            WelcomeScreen(
                                state = s,
                                onReadingRequested = { ts, spread -> vm.startReading(ts, spread) },
                                onManualCoordinates = { lat, lon, ts, spread -> vm.startReadingAt(lat, lon, ts, spread) },
                                onShowInfo = { showInfo = true },
                                history = history,
                                onRestoreReading = { vm.restoreReading(it) },
                                onDeleteReading = { vm.deleteReading(it) },
                                fullSkyUnlocked = fullSkyUnlocked,
                                onUnlockRequested = {
                                    billingScope.launch { billingManager.purchaseFullSky(this@MainActivity) }
                                },
                                onRestorePurchasesRequested = {
                                    billingScope.launch { billingManager.restorePurchases() }
                                },
                                natalEnabled = natalEnabled,
                                onNatalEnabledChange = { natalStore.setReadAgainstChart(it) },
                                birthData = birthData,
                                onSaveBirthData = { natalStore.setBirthData(it) },
                                onClearBirthData = { natalStore.clearBirthData() },
                                onTodaysSky = onTodaysSky,
                                dailySkyEnabled = dailySkyEnabled,
                                dailySkyTime = dailySkyTime,
                                onDailySkyEnabledChange = onDailySkyEnabledChange,
                                onDailySkyTimeChange = onDailySkyTimeChange,
                                dailySkyPermissionDenied = notificationsDenied,
                                modifier = Modifier.fillMaxSize(),
                            )

                        is ReadingUiState.FetchingLocation,
                        is ReadingUiState.Calculating ->
                            LoadingScreen(
                                state = s,
                                onCancel = { vm.cancel() },
                                modifier = Modifier.fillMaxSize(),
                            )

                        is ReadingUiState.Success ->
                            ReadingScreen(
                                state = s,
                                onNewReading = requestLeaveReading,
                                onKeepReading = { vm.saveCurrentReading() },
                                modifier = Modifier.fillMaxSize(),
                            )
                    }
                }
                } // CompositionLocalProvider
            }
        }
    }

    // The activity is singleTop, so a reminder tap while it is already running
    // arrives here rather than through onCreate. Re-arm the Today's Sky draw.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_TODAYS_SKY, false)) {
            pendingTodaysSky = true
        }
    }

    override fun onPause() {
        super.onPause()
        soundManager.pauseDrone()
    }

    override fun onResume() {
        super.onResume()
        soundManager.resumeDrone()
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
        billingManager.endConnection()
    }

    companion object {
        /**
         * Launch-intent extra set by the Daily Sky reminder's PendingIntent
         * (see DailySkyWorker). When present, MainActivity casts Today's Sky.
         */
        const val EXTRA_OPEN_TODAYS_SKY = "open_todays_sky"
    }
}
