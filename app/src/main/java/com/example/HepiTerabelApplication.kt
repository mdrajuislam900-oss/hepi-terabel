package com.example

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class HepiTerabelApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ensureFirebaseInitialized(this)
    }

    companion object {
        @Volatile
        var lastInitError: Throwable? = null
            private set

        fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
            val appContext = context.applicationContext ?: context
            val existing = FirebaseApp.getApps(appContext).firstOrNull()
            if (existing != null) {
                lastInitError = null
                return existing
            }

            return try {
                val options = FirebaseOptions.fromResource(appContext)
                val app = if (options != null) {
                    FirebaseApp.initializeApp(appContext, options)
                } else {
                    FirebaseApp.initializeApp(appContext)
                }
                lastInitError = null
                app
            } catch (t: Throwable) {
                lastInitError = t
                null
            }
        }

        fun hasGoogleAppIdResource(context: Context): Boolean {
            val appContext = context.applicationContext ?: context
            val resId = appContext.resources.getIdentifier(
                "google_app_id",
                "string",
                appContext.packageName
            )
            return resId != 0 && appContext.getString(resId).isNotBlank()
        }
    }
}
