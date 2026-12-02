package com.tuonome.magnetometalli

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class HistoryStore(private val context: Context) :
    SQLiteOpenHelper(context.applicationContext, "magnetometalli_history.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE readings(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, field REAL NOT NULL, anomaly REAL NOT NULL, accuracy INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_readings_ts ON readings(ts)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    init { migratePreviousHistory() }

    @Synchronized
    fun insert(reading: Reading, isPro: Boolean) {
        val values = ContentValues().apply {
            put("ts", reading.timestampMs)
            put("field", reading.fieldMicroTesla)
            put("anomaly", reading.anomalyMicroTesla)
            put("accuracy", reading.accuracy)
        }
        writableDatabase.insertOrThrow("readings", null, values)
        if (!isPro) {
            writableDatabase.execSQL("DELETE FROM readings WHERE id NOT IN (SELECT id FROM readings ORDER BY id DESC LIMIT 300)")
        }
    }

    @Synchronized
    fun recent(limit: Int = 300): List<Reading> {
        val result = mutableListOf<Reading>()
        readableDatabase.rawQuery("SELECT ts,field,anomaly,accuracy FROM readings ORDER BY id DESC LIMIT ?", arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) {
                result.add(Reading(c.getLong(0), c.getFloat(1), c.getFloat(2), c.getInt(3)))
            }
        }
        return result.asReversed()
    }

    @Synchronized
    fun clear() { writableDatabase.delete("readings", null, null) }

    @Synchronized
    fun exportCsv(): Uri {
        val output = File(context.cacheDir, "magnetometalli-${System.currentTimeMillis()}.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)
        fmt.timeZone = TimeZone.getDefault()
        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine("timestamp_iso,timestamp_ms,field_microtesla,anomaly_microtesla,accuracy")
            readableDatabase.rawQuery("SELECT ts,field,anomaly,accuracy FROM readings ORDER BY id ASC", null).use { c ->
                while (c.moveToNext()) {
                    val ts = c.getLong(0)
                    writer.append(fmt.format(Date(ts))).append(',')
                        .append(ts.toString()).append(',')
                        .append(c.getFloat(1).toString()).append(',')
                        .append(c.getFloat(2).toString()).append(',')
                        .append(c.getInt(3).toString()).append('\n')
                }
            }
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.files", output)
    }

    // One-time migration of JSON readings from previous ZIP versions.
    private fun migratePreviousHistory() {
        val prefs = context.getSharedPreferences("magnetometalli_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("history_json", null) ?: return
        if (raw.isBlank()) return
        try {
            val readings = JSONArray(raw)
            val db = writableDatabase
            db.beginTransaction()
            try {
                for (i in 0 until readings.length()) {
                    val item = readings.optJSONObject(i) ?: continue
                    val values = ContentValues().apply {
                        put("ts", item.optLong("timestampMs", System.currentTimeMillis()))
                        put("field", item.optDouble("valueMicroTesla", 0.0).toFloat())
                        put("anomaly", 0f)
                        put("accuracy", 0)
                    }
                    db.insert("readings", null, values)
                }
                db.setTransactionSuccessful()
            } finally { db.endTransaction() }
            prefs.edit().remove("history_json").apply()
        } catch (_: Exception) {
            // Keep the original JSON untouched if parsing failed.
        }
    }
}
