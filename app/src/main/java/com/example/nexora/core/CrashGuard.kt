package com.example.nexora.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.Toast
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedCrashReport(
    val timestamp: String,
    val threadName: String,
    val summary: String,
    val fullTrace: String
)

object CrashGuard {
    private const val TAG = "NexoraCrashGuard"
    private const val PREFS_NAME = "nexora_crash_guard"
    private const val KEY_TIMESTAMP = "last_crash_time"
    private const val KEY_THREAD = "last_crash_thread"
    private const val KEY_SUMMARY = "last_crash_summary"
    private const val KEY_TRACE = "last_crash_trace"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    saveCrash(appCtx, thread.name, throwable)
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed to persist crash report", t)
                } finally {
                    previous?.uncaughtException(thread, throwable)
                }
            }
            installed = true
        }
    }

    private fun saveCrash(context: Context, threadName: String, throwable: Throwable) {
        val rootCause = generateSequence(throwable) { it.cause }.last()
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val rootLine = "${rootCause.javaClass.name}: ${rootCause.message ?: "(no message)"}"
        val summary = if (rootCause !== throwable) {
            "Root: $rootLine\nTop: ${throwable.javaClass.name}: ${throwable.message ?: ""}"
        } else {
            rootLine
        }
        val trace = "Device: $deviceInfo\nTime: $time\nThread: $threadName\nRoot Cause: $rootLine\n\n${sw.toString().take(4000)}"

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TIMESTAMP, time)
            .putString(KEY_THREAD, threadName)
            .putString(KEY_SUMMARY, summary)
            .putString(KEY_TRACE, trace)
            .commit()
        Log.e(TAG, "Captured uncaught crash on $threadName: $summary", throwable)
    }

    fun readLastCrash(context: Context): SavedCrashReport? {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val trace = prefs.getString(KEY_TRACE, null) ?: return null
            if (trace.isBlank()) return null
            SavedCrashReport(
                timestamp = prefs.getString(KEY_TIMESTAMP, "") ?: "",
                threadName = prefs.getString(KEY_THREAD, "") ?: "",
                summary = prefs.getString(KEY_SUMMARY, "Unknown error") ?: "Unknown error",
                fullTrace = trace
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun clearLastCrash(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
        } catch (_: Throwable) {
        }
    }

    fun copyReport(context: Context, report: SavedCrashReport) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Bhabona Ai Crash Report", report.fullTrace))
            Toast.makeText(context, "Crash report copied", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
        }
    }

    fun resetLocalAppState(context: Context) {
        try {
            val appCtx = context.applicationContext
            // Remove DataStore file if corrupt
            val dsFile = File(appCtx.filesDir, "datastore/nexora_prefs.preferences_pb")
            if (dsFile.exists()) dsFile.delete()
            // Remove Room DB files if corrupt
            appCtx.deleteDatabase("nexora_ai_v1.db")
            appCtx.getSharedPreferences("nexora_prefs_mirror", Context.MODE_PRIVATE).edit().clear().commit()
            appCtx.getSharedPreferences("nexora_local_json_store", Context.MODE_PRIVATE).edit().clear().commit()
            clearLastCrash(appCtx)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed resetting local app state", t)
        }
    }
}
