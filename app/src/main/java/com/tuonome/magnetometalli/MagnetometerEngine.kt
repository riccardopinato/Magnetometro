package com.tuonome.magnetometalli

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

class MagnetometerEngine(
    context: Context,
    private val settings: SettingsStore,
    private val history: HistoryStore
) : SensorEventListener {
    private val app = context.applicationContext
    private val manager = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableReading = MutableStateFlow<Reading?>(null)
    val reading: StateFlow<Reading?> = mutableReading
    private val mutableRecent = MutableStateFlow(history.recent())
    val recent: StateFlow<List<Reading>> = mutableRecent
    private val samples = MutableSharedFlow<Float>(extraBufferCapacity = 32)

    val available: Boolean get() = sensor != null
    private val mutableMonitoring = MutableStateFlow(false)
    val monitoring: StateFlow<Boolean> = mutableMonitoring
    @Volatile private var foreground = false
    @Volatile private var background = false
    private var registered = false
    private var lastSaveElapsed = 0L
    private var lastAlertElapsed = 0L

    @Synchronized
    fun setForegroundEnabled(enabled: Boolean) {
        foreground = enabled
        refreshRegistration()
    }

    @Synchronized
    fun setBackgroundEnabled(enabled: Boolean) {
        background = enabled
        mutableMonitoring.value = enabled
        refreshRegistration()
    }

    private fun refreshRegistration() {
        val needed = foreground || background
        if (needed && !registered && sensor != null) {
            registered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } else if (!needed && registered) {
            manager.unregisterListener(this)
            registered = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_MAGNETIC_FIELD || event.values.size < 3) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = MagnetoMath.field(x, y, z)
        if (!magnitude.isFinite()) return
        samples.tryEmit(magnitude)
        val config = settings.state.value
        val delta = MagnetoMath.anomaly(magnitude, config.baseline)
        val reading = Reading(System.currentTimeMillis(), magnitude, delta, event.accuracy)
        mutableReading.value = reading
        val now = SystemClock.elapsedRealtime()
        if (now - lastSaveElapsed >= 500) {
            lastSaveElapsed = now
            scope.launch {
                if (foreground || background) {
                    history.insert(reading, config.proVerifiedCache)
                    mutableRecent.value = history.recent()
                }
            }
        }
        if (background && config.baseline != null && delta >= config.threshold && now - lastAlertElapsed > 30_000) {
            lastAlertElapsed = now
            MagnetometerNotifications.alert(app, delta)
        }
    }

    // A reference measurement of the local environmental field, NOT an
    // axis-offset sensor calibration. It must be redone when changing location.
    suspend fun measureBaseline(): Float {
        if (!available) throw IllegalStateException("Magnetometer unavailable")
        val collected = mutableListOf<Float>()
        withTimeout(12_000) { samples.take(20).toList(collected) }
        val average = collected.average().toFloat()
        settings.baseline(average)
        return average
    }

    /** Stop listening, delete app-owned readings and cached exports. Called before resetting preferences. */
    suspend fun deleteLocalUserData() {
        setForegroundEnabled(false)
        setBackgroundEnabled(false)
        withContext(Dispatchers.IO) {
            history.clear()
            app.cacheDir.listFiles()?.filter { it.name.startsWith("magnetometalli-") && it.name.endsWith(".csv") }
                ?.forEach { it.delete() }
        }
        mutableReading.value = null
        mutableRecent.value = emptyList()
    }

    fun clearHistory() {
        scope.launch {
            history.clear()
            mutableRecent.value = emptyList()
        }
    }
}

object AppGraph {
    @Volatile private var instance: Graph? = null
    data class Graph(val settings: SettingsStore, val history: HistoryStore, val engine: MagnetometerEngine)

    fun get(context: Context): Graph = instance ?: synchronized(this) {
        instance ?: run {
            val settings = SettingsStore(context.applicationContext)
            val history = HistoryStore(context.applicationContext)
            Graph(settings, history, MagnetometerEngine(context.applicationContext, settings, history)).also { instance = it }
        }
    }
}
