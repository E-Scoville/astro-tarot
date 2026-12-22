package com.astrotarot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.astrotarot.billing.BillingManager
import com.astrotarot.billing.PlayBillingManager
import com.astrotarot.billing.purchaseMessage
import com.astrotarot.billing.restoreMessage
import com.astrotarot.daily.DailySkyScheduler
import com.astrotarot.data.DailySkyStore
import com.astrotarot.data.NatalStore
import com.astrotarot.data.ReminderTime
import com.astrotarot.engine.domain.model.NatalChart
import com.astrotarot.engine.domain.model.Spreads
import com.astrotarot.ui.FullSkyDialog
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.ReadingUiState
import com.astrotarot.ui.ReadingViewModel
import com.astrotarot.ui.SoundManager
import com.astrotarot.ui.screens.DiscardReadingDialog
import com.astrotarot.ui.screens.InfoScreen
import com.astrotarot.ui.screens.LoadingScreen
import com.astrotarot.ui.screens.ReadingScreen
import com.astrotarot.ui.screens.SettingsScreen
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
        // Only a fresh launch counts. After a rotation, or when the app is reopened from the
        // recent-apps list, Android hands back the same old intent, and acting on it again
        // would draw over whatever reading is open.
        if (savedInstanceState == null) takeReminderTap(intent)
        // The app is dark whatever the phone's own theme is, so the status bar icons must
        // always be the light ones.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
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
                val choices by vm.choices.collectAsState()
                var showInfo by rememberSaveable { mutableStateOf(false) }
                var showSettings by rememberSaveable { mutableStateOf(false) }
                // True while a "Discard this reading?" prompt is up, guarding the exit
                // from an unsaved Success state (New Reading button or back gesture).
                var pendingDiscard by rememberSaveable { mutableStateOf(false) }
                // What that prompt leads to: Today's Card when it was a reminder tap that
                // interrupted the reading, otherwise the Welcome screen.
                var todaysSkyAfterDiscard by rememberSaveable { mutableStateOf(false) }
                // Which draw is waiting on the location permission prompt.
                var todaysSkyAwaitsPermission by rememberSaveable { mutableStateOf(false) }

                // The Full Sky page, and what the store last answered.
                var showFullSky by rememberSaveable { mutableStateOf(false) }
                var storeMessage by rememberSaveable { mutableStateOf<String?>(null) }
                var storeBusy by remember { mutableStateOf(false) }
                var fullSkyPrice by remember { mutableStateOf<String?>(null) }
                // Set true when the reader enables the reminder but denies the
                // POST_NOTIFICATIONS permission, so the UI can explain it stayed off.
                var notificationsDenied by rememberSaveable { mutableStateOf(false) }
                val billingScope = rememberCoroutineScope()

                // Draws now, from the chosen place or from where the phone is. The phone's
                // location is only touched when no place was chosen.
                fun castDraw(todaysSky: Boolean) {
                    val timestamp = if (todaysSky) System.currentTimeMillis() else choices.timestamp()
                    val spread = if (todaysSky) Spreads.SINGLE else choices.spread
                    val place = choices.place
                    if (place != null) {
                        vm.startReadingAt(place.latitude, place.longitude, timestamp, spread, place.name)
                    } else {
                        vm.startReading(timestamp, spread)
                    }
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    // Either level will do: planets move too slowly for a street address to matter.
                    if (results.values.any { it }) castDraw(todaysSkyAwaitsPermission)
                    else vm.onLocationDenied()
                }

                fun requestDraw(todaysSky: Boolean) {
                    // The picker never selects a locked spread, but one can still be selected
                    // if the unlock is ever lost, and a locked spread is never cast.
                    if (!todaysSky && choices.spread.premium && !fullSkyUnlocked) {
                        storeMessage = null
                        showFullSky = true
                        return
                    }
                    if (choices.place != null || hasLocationPermission()) {
                        castDraw(todaysSky)
                    } else {
                        todaysSkyAwaitsPermission = todaysSky
                        locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
                    }
                }

                // A reminder tap draws Today's Card. If a reading is open that has not been
                // saved, it asks before replacing it, just as leaving by hand would.
                LaunchedEffect(pendingTodaysSky) {
                    if (pendingTodaysSky) {
                        pendingTodaysSky = false
                        showInfo = false
                        showSettings = false
                        val open = state as? ReadingUiState.Success
                        if (open != null && !open.isSaved) {
                            todaysSkyAfterDiscard = true
                            pendingDiscard = true
                        } else {
                            requestDraw(todaysSky = true)
                        }
                    }
                }

                LaunchedEffect(showFullSky, fullSkyUnlocked) {
                    if (showFullSky && !fullSkyUnlocked && fullSkyPrice == null) {
                        fullSkyPrice = billingManager.fullSkyPrice()
                    }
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
                    if (current.isSaved) vm.reset() else {
                        todaysSkyAfterDiscard = false
                        pendingDiscard = true
                    }
                }

                // System back should return to the Welcome screen from Reading/Info
                // instead of exiting the app; on Welcome itself, default behavior (exit)
                // is left untouched. While a reading is loading, back cancels the
                // in-flight work instead of exiting the app entirely.
                BackHandler(enabled = showInfo) { showInfo = false }
                BackHandler(enabled = showSettings) { showSettings = false }
                BackHandler(
                    enabled = !showInfo && !showSettings &&
                        (state is ReadingUiState.FetchingLocation || state is ReadingUiState.Calculating),
                ) { vm.cancel() }
                BackHandler(enabled = !showInfo && !showSettings && state is ReadingUiState.Success) { requestLeaveReading() }

                if (pendingDiscard) {
                    DiscardReadingDialog(
                        onConfirm = {
                            pendingDiscard = false
                            vm.reset()
                            if (todaysSkyAfterDiscard) {
                                todaysSkyAfterDiscard = false
                                requestDraw(todaysSky = true)
                            }
                        },
                        onDismiss = { pendingDiscard = false },
                    )
                }

                fun restorePurchases() {
                    billingScope.launch {
                        storeBusy = true
                        storeMessage = null
                        storeMessage = restoreMessage(billingManager.restorePurchases())
                        storeBusy = false
                    }
                }

                if (showFullSky) {
                    FullSkyDialog(
                        unlocked = fullSkyUnlocked,
                        price = fullSkyPrice,
                        busy = storeBusy,
                        message = storeMessage,
                        onBuy = {
                            billingScope.launch {
                                storeBusy = true
                                storeMessage = null
                                val result = billingManager.purchaseFullSky(this@MainActivity)
                                storeMessage = purchaseMessage(
                                    // What is owned now settles it, however the sheet closed.
                                    if (billingManager.fullSkyUnlocked.value) Result.success(true) else result
                                )
                                storeBusy = false
                            }
                        },
                        onRestore = { restorePurchases() },
                        onDismiss = { showFullSky = false },
                    )
                }

                // One screen fades into the next. The key is which screen it is, not the
                // state itself, so saving a reading does not fade it into itself.
                val screen = when {
                    showInfo -> Screen.INFO
                    showSettings -> Screen.SETTINGS
                    state is ReadingUiState.Success -> Screen.READING
                    state is ReadingUiState.FetchingLocation || state is ReadingUiState.Calculating -> Screen.LOADING
                    else -> Screen.WELCOME
                }
                Crossfade(screen, animationSpec = tween(350), label = "screen") { shown ->
                // While fading out, a screen keeps the last state that belonged to it.
                val s = rememberStateFor(shown, state)
                if (shown == Screen.INFO) {
                    InfoScreen(
                        onBack = { showInfo = false },
                        modifier = Modifier.fillMaxSize(),
                        // Debug-only dev unlock: flip the Full Sky entitlement locally,
                        // no purchase, to test premium features and their locked states.
                        showDevTools = BuildConfig.DEBUG,
                        devUnlocked = fullSkyUnlocked,
                        onToggleDevUnlock = { billingManager.setEntitlementForTesting(it) },
                    )
                } else if (shown == Screen.SETTINGS) {
                    SettingsScreen(
                        onBack = { showSettings = false },
                        modifier = Modifier.fillMaxSize(),
                        fullSkyUnlocked = fullSkyUnlocked,
                        onShowFullSky = { storeMessage = null; showFullSky = true },
                        // The answer is shown on the Full Sky page.
                        onRestorePurchases = { showFullSky = true; restorePurchases() },
                        natalEnabled = natalEnabled,
                        onNatalEnabledChange = { natalStore.setReadAgainstChart(it) },
                        birthData = birthData,
                        onSaveBirthData = { natalStore.setBirthData(it) },
                        onClearBirthData = { natalStore.clearBirthData() },
                        reminderEnabled = dailySkyEnabled,
                        onReminderEnabledChange = onDailySkyEnabledChange,
                        reminderTime = dailySkyTime,
                        onReminderTimeChange = onDailySkyTimeChange,
                        notificationsDenied = notificationsDenied,
                    )
                } else {
                    when (s) {
                        is ReadingUiState.Idle,
                        is ReadingUiState.Error ->
                            WelcomeScreen(
                                state = s,
                                choices = choices,
                                onChoicesChange = { vm.updateChoices(it) },
                                onDraw = { requestDraw(todaysSky = false) },
                                onTodaysCard = { requestDraw(todaysSky = true) },
                                onShowInfo = { showInfo = true },
                                onShowSettings = { showSettings = true },
                                history = history,
                                onRestoreReading = { vm.restoreReading(it) },
                                onDeleteReading = { vm.deleteReading(it) },
                                fullSkyUnlocked = fullSkyUnlocked,
                                onUnlockRequested = { storeMessage = null; showFullSky = true },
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
                } // Crossfade
                } // CompositionLocalProvider
            }
        }
    }

    // The activity is singleTop, so a reminder tap while it is already running
    // arrives here rather than through onCreate. Re-arm the Today's Sky draw.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeReminderTap(intent)
    }

    /** Notes a reminder tap once, and removes it from [intent] so it cannot be read twice. */
    private fun takeReminderTap(intent: Intent?) {
        if (intent == null) return
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (!fromRecents && intent.getBooleanExtra(EXTRA_OPEN_TODAYS_SKY, false)) {
            pendingTodaysSky = true
        }
        intent.removeExtra(EXTRA_OPEN_TODAYS_SKY)
    }

    private fun hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onPause() {
        super.onPause()
        soundManager.pauseDrone()
    }

    override fun onResume() {
        super.onResume()
        soundManager.resumeDrone()
        // Reconnects if the store has dropped the line, and picks up a payment that cleared
        // while the app was in the background.
        billingManager.startConnection()
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
        billingManager.endConnection()
    }

    companion object {
        private val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )

        /**
         * Launch-intent extra set by the Daily Sky reminder's PendingIntent
         * (see DailySkyWorker). When present, MainActivity casts Today's Sky.
         */
        const val EXTRA_OPEN_TODAYS_SKY = "open_todays_sky"
    }
}

private enum class Screen { WELCOME, LOADING, READING, INFO, SETTINGS }

private fun ReadingUiState.belongsTo(screen: Screen): Boolean = when (this) {
    is ReadingUiState.Idle, is ReadingUiState.Error -> screen == Screen.WELCOME
    is ReadingUiState.FetchingLocation, is ReadingUiState.Calculating -> screen == Screen.LOADING
    is ReadingUiState.Success -> screen == Screen.READING
}

/** The latest state that belongs on [screen], so a screen on its way out does not change. */
@Composable
private fun rememberStateFor(screen: Screen, state: ReadingUiState): ReadingUiState {
    val last = remember { arrayOf(state) }
    if (state.belongsTo(screen)) last[0] = state
    return last[0]
}
