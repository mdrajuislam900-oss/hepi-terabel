package com.example

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class HepiTerabelApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching { ensureFirebaseInitialized(this) }
    }

    companion object {
        @Volatile
        var lastInitError: Throwable? = null
            private set

        /**
         * Returns the initialized default FirebaseApp, building FirebaseOptions directly
         * from generated com.example.R.string.* resources (google-services.json) if needed.
         * Avoids runtime getIdentifier() lookups that can fail when namespace != applicationId.
         */
        fun ensureFirebaseInitialized(context: Context): FirebaseApp {
            val appContext = context.applicationContext ?: context
            runCatching { FirebaseApp.getInstance() }.getOrNull()?.let { existing ->
                if (existing.options.applicationId.isNotBlank()) {
                    lastInitError = null
                    return existing
                }
            }
            FirebaseApp.getApps(appContext).firstOrNull()?.let { existing ->
                if (existing.options.applicationId.isNotBlank()) {
                    lastInitError = null
                    return existing
                }
            }

            return try {
                val options = FirebaseOptions.Builder()
                    .setApplicationId(appContext.getString(R.string.google_app_id).trim())
                    .setApiKey(appContext.getString(R.string.google_api_key).trim())
                    .setDatabaseUrl(appContext.getString(R.string.firebase_database_url).trim())
                    .setGcmSenderId(appContext.getString(R.string.gcm_defaultSenderId).trim())
                    .setProjectId(appContext.getString(R.string.project_id).trim())
                    .setStorageBucket(appContext.getString(R.string.google_storage_bucket).trim())
                    .build()

                val app = FirebaseApp.initializeApp(appContext, options)
                lastInitError = null
                app
            } catch (t: Throwable) {
                lastInitError = t
                throw t
            }
        }
    }
}
