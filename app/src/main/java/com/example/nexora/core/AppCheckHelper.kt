package com.example.nexora.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import org.json.JSONObject

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var lastInitError: String? = null

private val initLock = Any()

/**
 * Returns the latest Firebase initialization diagnostic string (for error cards/settings).
 */
fun getFirebaseInitDiagnostic(): String? = lastInitError

/**
 * Ensures the default FirebaseApp is initialized (thread-safe).
 * 1) Reuses an existing default FirebaseApp if already initialized.
 * 2) Tries standard google-services generated string resources.
 * 3) Falls back to reading bundled app/src/main/assets/google-services.json
 *    (critical for IDEs like CodeAssist that may skip the google-services Gradle plugin).
 */
fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    synchronized(initLock) {
        return try {
            val defaultApp = runCatching { FirebaseApp.getInstance() }.getOrNull()
            if (defaultApp != null) {
                lastInitError = null
                return defaultApp
            }

            val existing = runCatching { FirebaseApp.getApps(appContext) }.getOrDefault(emptyList())
            if (existing.isNotEmpty()) {
                lastInitError = null
                return existing.first()
            }

            val fromRes = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
            if (fromRes != null) {
                lastInitError = null
                Log.i(TAG, "FirebaseApp initialized from generated Google Services resources.")
                return fromRes
            }

            val (options, errorDetail) = loadFallbackFirebaseOptionsFromAssets(appContext)
            if (options != null) {
                Log.i(TAG, "Initializing FirebaseApp from bundled assets/google-services.json fallback.")
                val initialized = FirebaseApp.initializeApp(appContext, options)
                lastInitError = null
                initialized
            } else {
                lastInitError = errorDetail
                    ?: "No Firebase resources or assets/google-services.json match found for ${appContext.packageName}."
                Log.w(TAG, lastInitError!!)
                null
            }
        } catch (t: Throwable) {
            lastInitError = "${t.javaClass.simpleName}: ${t.localizedMessage ?: "unknown error"}"
            Log.e(TAG, "ensureFirebaseInitialized failed", t)
            null
        }
    }
}

fun isFirebaseReady(context: Context): Boolean {
    return ensureFirebaseInitialized(context) != null
}

private fun loadFallbackFirebaseOptionsFromAssets(context: Context): Pair<FirebaseOptions?, String?> {
    return try {
        val raw = context.assets.open("google-services.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val projectInfo = root.optJSONObject("project_info")
            ?: return null to "google-services.json missing project_info."
        val projectId = projectInfo.optString("project_id").takeIf { it.isNotBlank() }
            ?: return null to "google-services.json missing project_id."
        val projectNumber = projectInfo.optString("project_number").takeIf { it.isNotBlank() }
        val storageBucket = projectInfo.optString("storage_bucket").takeIf { it.isNotBlank() }
        val firebaseUrl = projectInfo.optString("firebase_url").takeIf { it.isNotBlank() }

        val clients = root.optJSONArray("client")
            ?: return null to "google-services.json missing client array."
        val pkg = context.packageName
        var matchedClient: JSONObject? = null
        var bhabonaFallback: JSONObject? = null

        for (i in 0 until clients.length()) {
            val client = clients.optJSONObject(i) ?: continue
            val clientPkg = client.optJSONObject("client_info")
                ?.optJSONObject("android_client_info")
                ?.optString("package_name")
                .orEmpty()
            if (clientPkg == pkg) {
                matchedClient = client
                break
            }
            if (clientPkg == "com.bhaboba.ai") {
                bhabonaFallback = client
            }
        }

        val chosen = matchedClient ?: bhabonaFallback
            ?: return null to "No client entry in google-services.json for $pkg."
        val appId = chosen.optJSONObject("client_info")
            ?.optString("mobilesdk_app_id")
            ?.takeIf { it.isNotBlank() }
            ?: return null to "google-services.json client missing mobilesdk_app_id."
        val apiKey = chosen.optJSONArray("api_key")
            ?.optJSONObject(0)
            ?.optString("current_key")
            ?.takeIf { it.isNotBlank() }
            ?: return null to "google-services.json client missing api_key."

        val builder = FirebaseOptions.Builder()
            .setProjectId(projectId)
            .setApplicationId(appId)
            .setApiKey(apiKey)
        if (projectNumber != null) builder.setGcmSenderId(projectNumber)
        if (storageBucket != null) builder.setStorageBucket(storageBucket)
        if (firebaseUrl != null) builder.setDatabaseUrl(firebaseUrl)
        builder.build() to null
    } catch (t: Throwable) {
        Log.e(TAG, "Failed reading assets/google-services.json fallback", t)
        null to "assets/google-services.json unreadable: ${t.localizedMessage ?: t.javaClass.simpleName}"
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext ?: context
    try {
        val app = ensureFirebaseInitialized(appContext)
        if (app == null) {
            Log.w(TAG, "FirebaseApp unavailable; skipping App Check.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = appContext.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appContext.packageName
            )
            if (resId != 0) {
                val siteKey = appContext.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize Firebase App Check", t)
    }
}
