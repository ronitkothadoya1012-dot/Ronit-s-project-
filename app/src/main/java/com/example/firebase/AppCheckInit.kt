package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckDiagnostics {
    @Volatile
    var activeProvider: String = "uninitialized"
        internal set

    @Volatile
    var lastTokenError: String? = null
        internal set
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )

            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit() ensures the debug secret is persisted before
                // DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.activeProvider = "debug_intent_token"
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else if (!prefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.activeProvider = "debug_saved_token"
                Log.d(TAG, "DebugAppCheckProviderFactory installed from persisted debug secret.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra; checking reCAPTCHA App Check fallback.")
                if (installRecaptchaProvider(context)) {
                    AppCheckDiagnostics.activeProvider = "recaptcha_fallback"
                    warmUpAppCheckToken()
                } else {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    AppCheckDiagnostics.activeProvider = "debug_unregistered"
                    Log.d(TAG, "Fallback DebugAppCheckProviderFactory installed.")
                }
            }
        } else {
            if (installRecaptchaProvider(context)) {
                AppCheckDiagnostics.activeProvider = "recaptcha_release"
                warmUpAppCheckToken()
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastTokenError = e.message ?: e::class.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun warmUpAppCheckToken() {
    try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
            .addOnSuccessListener {
                AppCheckDiagnostics.lastTokenError = null
                Log.d(TAG, "App Check token warm-up succeeded.")
            }
            .addOnFailureListener { error ->
                val detail = error.message ?: error::class.simpleName ?: "Unknown App Check error"
                AppCheckDiagnostics.lastTokenError = detail
                Log.w(TAG, "App Check token warm-up failed: $detail", error)
            }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastTokenError = e.message ?: e::class.simpleName
        Log.w(TAG, "App Check warm-up threw exception", e)
    }
}

private fun installRecaptchaProvider(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
