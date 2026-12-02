package com.tuonome.magnetometalli

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private val Orange = Color(0xFFFF8427)

class MainActivity : ComponentActivity() {
    private lateinit var graph: AppGraph.Graph
    private lateinit var billing: BillingGateway
    private lateinit var ads: AdsGateway
    private var notificationPermissionDenied by mutableStateOf(false)

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermissionDenied = !granted
        if (granted) enableBackgroundMonitoring()
    }

    override fun attachBaseContext(base: Context) {
        val prefs = base.getSharedPreferences("magnetometalli_prefs", Context.MODE_PRIVATE)
        val code = prefs.getString("app_language", "system") ?: "system"
        if (code == "system") {
            super.attachBaseContext(base)
        } else {
            val configuration = Configuration(base.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(code))
            super.attachBaseContext(base.createConfigurationContext(configuration))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        graph = AppGraph.get(this)
        billing = BillingGateway(this, graph.settings)
        ads = AdsGateway(this, graph.settings)
        MagnetometerNotifications.channels(this)
        billing.connect()
        ads.requestConsent()

        setContent {
            val configuration by graph.settings.state.collectAsState()
            val sensor by graph.engine.reading.collectAsState()
            val history by graph.engine.recent.collectAsState()
            val price by billing.price.collectAsState()
            val purchaseMessage by billing.message.collectAsState()
            val adReady by ads.ready.collectAsState()
            val showPrivacyChoices by ads.privacyOptionsRequired.collectAsState()
            val adMessage by ads.message.collectAsState()
            val backgroundEnabled by graph.engine.monitoring.collectAsState()
            var adClock by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(configuration.adsFreeUntilMs) {
                adClock = System.currentTimeMillis()
                val delayMs = configuration.adsFreeUntilMs - adClock
                if (delayMs > 0) {
                    delay(delayMs)
                    adClock = System.currentTimeMillis()
                }
            }
            val adsSuppressed = configuration.proVerifiedCache || configuration.adsFreeUntilMs > adClock
            val dark = when (configuration.theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            val scheme = if (dark) darkColorScheme(primary = Orange) else lightColorScheme(primary = Color(0xFFB45100))
            MaterialTheme(colorScheme = scheme) {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                var settingsPage by rememberSaveable { mutableStateOf("settings") }
                var confirmLocalWipe by rememberSaveable { mutableStateOf(false) }
                var wipingLocalData by remember { mutableStateOf(false) }
                val mainScope = rememberCoroutineScope()
                BackHandler(enabled = tab == 1 && settingsPage != "settings") {
                    settingsPage = "settings"
                }
                if (!configuration.onboardingDone) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text(stringResource(R.string.welcome)) },
                        text = { Text(stringResource(R.string.welcome_detail)) },
                        confirmButton = {
                            Button(onClick = { graph.settings.onboardingDone() }) { Text(stringResource(R.string.get_started)) }
                        }
                    )
                }
                Scaffold(
                    bottomBar = {
                        Column {
                            MagnetometerBanner(
                                visible = !adsSuppressed && (tab != 1 || settingsPage == "settings"),
                                allowed = adReady
                            )
                            NavigationBar {
                                listOf(R.string.nav_home, R.string.nav_settings, R.string.nav_pro).forEachIndexed { index, res ->
                                    NavigationBarItem(
                                        selected = tab == index,
                                        onClick = {
                                            tab = index
                                            if (index != 1) settingsPage = "settings"
                                        },
                                        icon = { Text(listOf("◉", "⚙", "★")[index]) },
                                        label = { Text(stringResource(res)) }
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    when (tab) {
                        0 -> HomePanel(
                            padding, configuration, graph.settings, graph.engine, sensor, history, backgroundEnabled,
                            notificationPermissionDenied,
                            onBackgroundChange = { enable ->
                                if (enable) requestBackgroundMonitoring() else stopBackgroundMonitoring()
                            },
                            onReward = { ads.reward24Hours() },
                            adsAllowed = adReady,
                            adsSuppressed = adsSuppressed
                        )
                        1 -> when (settingsPage) {
                            "privacy" -> PrivacyInformationScreen(
                                padding,
                                onBack = { settingsPage = "settings" },
                                onPublicPolicy = { openExternalLink(BuildConfig.PRIVACY_POLICY_URL) },
                                onSupport = { openDeveloperSupport() },
                                onGooglePrivacy = { openExternalLink("https://policies.google.com/privacy") }
                            )
                            "about" -> LegalAboutScreen(
                                padding,
                                onBack = { settingsPage = "settings" },
                                onSupport = { openDeveloperSupport() },
                                onSource = { openExternalLink("https://github.com/riccardopinato/Magnetometro") },
                                onPurchaseHelp = { openExternalLink("https://support.google.com/googleplay/answer/2479637") },
                                onLicenses = { openExternalLink("https://www.apache.org/licenses/LICENSE-2.0") },
                                onPermissions = { openAndroidAppDetails() }
                            )
                            else -> SettingsPanel(
                                padding, configuration, graph.settings,
                                onLanguage = { lang -> graph.settings.language(lang); recreate() },
                                showPrivacyOptions = showPrivacyChoices,
                                onPrivacyOptions = { ads.showPrivacyOptions() },
                                onOpenPrivacy = { settingsPage = "privacy" },
                                onOpenAbout = { settingsPage = "about" },
                                onPermissions = { openAndroidAppDetails() },
                                onDeleteLocalData = { confirmLocalWipe = true }
                            )
                        }
                        else -> ProPanel(padding, configuration, price, purchaseMessage, adMessage,
                            onBuy = { billing.buy() }, onRestore = { billing.restore() })
                    }
                }
                if (confirmLocalWipe) {
                    AlertDialog(
                        onDismissRequest = { confirmLocalWipe = false },
                        title = { Text(stringResource(R.string.legal_delete_local)) },
                        text = { Text(stringResource(R.string.legal_delete_warning)) },
                        confirmButton = {
                            Button(enabled = !wipingLocalData, onClick = {
                                confirmLocalWipe = false
                                wipingLocalData = true
                                stopBackgroundMonitoring()
                                graph.engine.setForegroundEnabled(false)
                                graph.engine.setBackgroundEnabled(false)
                                mainScope.launch {
                                    try {
                                        graph.engine.deleteLocalUserData()
                                        graph.settings.resetAllLocalSettings()
                                        billing.restore()
                                        Toast.makeText(this@MainActivity, R.string.legal_delete_success, Toast.LENGTH_LONG).show()
                                    } catch (_: Exception) {
                                        Toast.makeText(this@MainActivity, R.string.legal_delete_error, Toast.LENGTH_LONG).show()
                                    } finally { wipingLocalData = false }
                                }
                            }) { Text(stringResource(R.string.legal_delete_confirm)) }
                        },
                        dismissButton = {
                            OutlinedButton(onClick = { confirmLocalWipe = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStop() {
        if (::graph.isInitialized) graph.engine.setForegroundEnabled(false)
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        if (::graph.isInitialized && graph.settings.state.value.sessionRunning)
            graph.engine.setForegroundEnabled(true)
    }

    override fun onResume() {
        super.onResume()
        if (::billing.isInitialized) billing.restore()
    }

    private fun requestBackgroundMonitoring() {
        if (!graph.engine.available) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else enableBackgroundMonitoring()
    }

    private fun enableBackgroundMonitoring() {
        ContextCompat.startForegroundService(this, Intent(this, MagnetometerForegroundService::class.java))
    }

    private fun stopBackgroundMonitoring() {
        stopService(Intent(this, MagnetometerForegroundService::class.java))
    }

    private fun openExternalLink(url: String) {
        if (!url.startsWith("https://")) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.legal_open_failed, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.legal_open_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun openDeveloperSupport() {
        val email = BuildConfig.PRIVACY_CONTACT_EMAIL
        if (email.isBlank()) {
            openExternalLink("https://github.com/riccardopinato/Magnetometro/issues")
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null)))
        } catch (_: ActivityNotFoundException) {
            openExternalLink("https://github.com/riccardopinato/Magnetometro/issues")
        }
    }

    private fun openAndroidAppDetails() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.legal_open_failed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        if (::billing.isInitialized) billing.close()
        super.onDestroy()
    }
}

@Composable
private fun HomePanel(
    padding: PaddingValues,
    config: AppSettings,
    settings: SettingsStore,
    engine: MagnetometerEngine,
    reading: Reading?,
    history: List<Reading>,
    backgroundEnabled: Boolean,
    permissionDenied: Boolean,
    onBackgroundChange: (Boolean) -> Unit,
    onReward: () -> Unit,
    adsAllowed: Boolean,
    adsSuppressed: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var calibrating by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf(false) }
    var calibrationError by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val units = if (config.unit == "gauss") "G" else "µT"
    fun display(value: Float): String {
        val adjusted = if (config.unit == "gauss") value * 0.01f else value
        return String.format(Locale.getDefault(), if (config.unit == "gauss") "%.3f" else "%.1f", adjusted)
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        if (!engine.available) {
            Text(stringResource(R.string.sensor_missing), color = MaterialTheme.colorScheme.error)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.field_value))
                Text("${reading?.let { display(it.fieldMicroTesla) } ?: "—"} $units",
                    style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Text("${stringResource(R.string.anomaly)}: ${reading?.let { display(it.anomalyMicroTesla) } ?: "—"} $units")
                val alert = config.baseline != null && (reading?.anomalyMicroTesla ?: 0f) >= config.threshold
                Text(if (alert) stringResource(R.string.threshold_exceeded) else stringResource(R.string.normal),
                    color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                enabled = engine.available,
                onClick = {
                    val enabled = !config.sessionRunning
                    settings.sessionRunning(enabled)
                    engine.setForegroundEnabled(enabled)
                }
            ) { Text(stringResource(if (config.sessionRunning) R.string.stop else R.string.start)) }
            OutlinedButton(
                enabled = engine.available && config.sessionRunning && !calibrating,
                onClick = {
                    calibrating = true
                    scope.launch {
                        try { engine.measureBaseline(); calibrationError = false }
                        catch (_: Exception) { calibrationError = true }
                        finally { calibrating = false }
                    }
                }
            ) { Text(stringResource(if (calibrating) R.string.calibrating else R.string.baseline_button)) }
        }
        if (calibrationError) Text(stringResource(R.string.calibration_failed), color = MaterialTheme.colorScheme.error)
        Text(stringResource(if (config.baseline == null) R.string.baseline_needed else R.string.baseline_ready),
            style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        Text("${stringResource(R.string.threshold)}: ${String.format(Locale.getDefault(), "%.0f", config.threshold)} µT")
        Slider(
            value = config.threshold, onValueChange = { settings.threshold(it) },
            valueRange = 2f..200f, enabled = config.proVerifiedCache
        )
        if (!config.proVerifiedCache) Text(stringResource(R.string.pro_threshold), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.background_monitoring))
            Switch(
                checked = backgroundEnabled,
                enabled = engine.available,
                onCheckedChange = onBackgroundChange
            )
        }
        if (permissionDenied) Text(stringResource(R.string.notification_permission), color = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.background_explain), style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        Text(stringResource(R.string.history), style = MaterialTheme.typography.titleLarge)
        if (history.isEmpty()) Text(stringResource(R.string.no_history))
        else HistoryGraph(history, config.unit)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                enabled = config.proVerifiedCache && history.isNotEmpty(),
                onClick = {
                    scope.launch {
                        try {
                            val uri = withContext(Dispatchers.IO) { AppGraph.get(context).history.exportCsv() }
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                        } catch (_: Exception) { exportError = true }
                    }
                }
            ) { Text(stringResource(R.string.export_csv)) }
            OutlinedButton(enabled = history.isNotEmpty(), onClick = { confirmClear = true }) {
                Text(stringResource(R.string.clear_history))
            }
        }
        if (exportError) Text(stringResource(R.string.export_failed), color = MaterialTheme.colorScheme.error)
        if (!config.proVerifiedCache && !adsSuppressed && adsAllowed) {
            OutlinedButton(onClick = onReward) { Text(stringResource(R.string.rewarded_24h)) }
        }
        Text(stringResource(R.string.sensor_limit), style = MaterialTheme.typography.bodySmall)
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(R.string.clear_history)) },
        text = { Text(stringResource(R.string.clear_confirmation)) },
        confirmButton = {
            Button(onClick = { engine.clearHistory(); confirmClear = false }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = { OutlinedButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun HistoryGraph(values: List<Reading>, unit: String) {
    val displayed = values.takeLast(120)
    if (displayed.size < 2) return
    val minTime = displayed.first().timestampMs
    val spanTime = (displayed.last().timestampMs - minTime).coerceAtLeast(1L).toFloat()
    val fields = displayed.map { if (unit == "gauss") it.fieldMicroTesla * 0.01f else it.fieldMicroTesla }
    val floor = fields.minOrNull() ?: 0f
    val ceiling = fields.maxOrNull() ?: 1f
    val range = (ceiling - floor).coerceAtLeast(0.01f)
    Canvas(Modifier.fillMaxWidth().height(155.dp)) {
        for (i in 1 until displayed.size) {
            val x1 = size.width * (displayed[i - 1].timestampMs - minTime) / spanTime
            val x2 = size.width * (displayed[i].timestampMs - minTime) / spanTime
            val y1 = size.height * (1f - (fields[i - 1] - floor) / range)
            val y2 = size.height * (1f - (fields[i] - floor) / range)
            drawLine(Orange, Offset(x1, y1), Offset(x2, y2), strokeWidth = 3.dp.toPx())
        }
    }
}

@Composable
private fun SettingsPanel(
    padding: PaddingValues,
    settings: AppSettings,
    store: SettingsStore,
    onLanguage: (String) -> Unit,
    showPrivacyOptions: Boolean,
    onPrivacyOptions: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onPermissions: () -> Unit,
    onDeleteLocalData: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        ChoiceMenu(
            label = stringResource(R.string.language),
            selected = settings.language,
            choices = listOf(
                "system" to stringResource(R.string.system_default),
                "en" to "English", "it" to "Italiano", "fr" to "Français",
                "es" to "Español", "de" to "Deutsch", "pt" to "Português"
            ), onSelect = onLanguage
        )
        ChoiceMenu(
            label = stringResource(R.string.theme),
            selected = settings.theme,
            choices = listOf(
                "system" to stringResource(R.string.system_default),
                "light" to stringResource(R.string.light), "dark" to stringResource(R.string.dark)
            ), onSelect = store::theme
        )
        ChoiceMenu(
            label = stringResource(R.string.unit),
            selected = settings.unit,
            choices = listOf("ut" to "µT", "gauss" to "Gauss (G)"),
            onSelect = store::unit
        )
        HorizontalDivider()
        Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.privacy_explain))
        OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_policy_open))
        }
        if (showPrivacyOptions) {
            Text(stringResource(R.string.legal_ad_choices_desc), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onPrivacyOptions, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.privacy_choices))
            }
        }
        HorizontalDivider()
        Text(stringResource(R.string.legal_local_data_section), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.legal_local_data_description))
        OutlinedButton(onClick = onDeleteLocalData, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_delete_local))
        }
        HorizontalDivider()
        Text(stringResource(R.string.legal_about), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_about_open))
        }
        OutlinedButton(onClick = onPermissions, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_app_permissions))
        }
        if (BuildConfig.DEBUG) {
            Text(stringResource(R.string.release_notice), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ChoiceMenu(label: String, selected: String, choices: List<Pair<String, String>>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(choices.firstOrNull { it.first == selected }?.second ?: selected)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { (key, caption) ->
                    DropdownMenuItem(text = { Text(caption) }, onClick = {
                        expanded = false
                        onSelect(key)
                    })
                }
            }
        }
    }
}

@Composable
private fun ProPanel(
    padding: PaddingValues,
    config: AppSettings,
    price: String?,
    message: String,
    adMessage: String,
    onBuy: () -> Unit,
    onRestore: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.nav_pro), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.pro_features))
        if (config.proVerifiedCache) {
            Text(stringResource(R.string.pro_active), color = MaterialTheme.colorScheme.primary)
        } else {
            Text(price ?: stringResource(R.string.price_at_play))
            Button(onClick = onBuy) { Text(stringResource(R.string.buy_pro)) }
        }
        OutlinedButton(onClick = onRestore) { Text(stringResource(R.string.restore)) }
        if (message.isNotEmpty()) Text(message)
        if (adMessage.isNotEmpty()) Text(adMessage)
        Text(stringResource(R.string.play_restriction), style = MaterialTheme.typography.bodySmall)
    }
}
