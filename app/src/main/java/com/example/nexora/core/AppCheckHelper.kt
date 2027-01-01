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

/**
 * Ensures the default FirebaseApp is initialized.
 * First relies on standard Google Services resources; if unavailable (for example,
 * when built in a lightweight IDE that skips the google-services Gradle plugin),
 * falls back to reading the bundled app/src/main/assets/google-services.json client entry.
 */
fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    return try {
        val existing = FirebaseApp.getApps(context)
        if (existing.isNotEmpty()) return existing.first()

        val fromRes = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
        if (fromRes != null) return fromRes

        val options = loadFallbackFirebaseOptionsFromAssets(context)
        if (options != null) {
            Log.i(TAG, "Initializing FirebaseApp from bundled assets/google-services.json fallback.")
            FirebaseApp.initializeApp(context, options)
        } else {
            Log.w(TAG, "No Firebase resources or assets/google-services.json match found for ${context.packageName}.")
            null
        }
    } catch (t: Throwable) {
        Log.e(TAG, "ensureFirebaseInitialized failed", t)
        null
    }
}

fun isFirebaseReady(context: Context): Boolean {
    return ensureFirebaseInitialized(context) != null
}

private fun loadFallbackFirebaseOptionsFromAssets(context: Context): FirebaseOptions? {
    return try {
        val raw = context.assets.open("google-services.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val projectInfo = root.optJSONObject("project_info") ?: return null
        val projectId = projectInfo.optString("project_id").takeIf { it.isNotBlank() } ?: return null
        val projectNumber = projectInfo.optString("project_number").takeIf { it.isNotBlank() }
        val storageBucket = projectInfo.optString("storage_bucket").takeIf { it.isNotBlank() }
        val firebaseUrl = projectInfo.optString("firebase_url").takeIf { it.isNotBlank() }

        val clients = root.optJSONArray("client") ?: return null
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

        val chosen = matchedClient ?: bhabonaFallback ?: return null
        val appId = chosen.optJSONObject("client_info")
            ?.optString("mobilesdk_app_id")
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val apiKey = chosen.optJSONArray("api_key")
            ?.optJSONObject(0)
            ?.optString("current_key")
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val builder = FirebaseOptions.Builder()
            .setProjectId(projectId)
            .setApplicationId(appId)
            .setApiKey(apiKey)
        if (projectNumber != null) builder.setGcmSenderId(projectNumber)
        if (storageBucket != null) builder.setStorageBucket(storageBucket)
        if (firebaseUrl != null) builder.setDatabaseUrl(firebaseUrl)
        builder.build()
    } catch (t: Throwable) {
        Log.e(TAG, "Failed reading assets/google-services.json fallback", t)
        null
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val app = ensureFirebaseInitialized(context)
        if (app == null) {
            Log.w(TAG, "FirebaseApp unavailable; skipping App Check.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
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
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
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
