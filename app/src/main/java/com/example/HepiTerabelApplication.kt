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
        fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
            val appContext = context.applicationContext ?: context
            val existing = FirebaseApp.getApps(appContext).firstOrNull()
            if (existing != null) return existing

            return runCatching {
                val options = FirebaseOptions.fromResource(appContext)
                if (options != null) {
                    FirebaseApp.initializeApp(appContext, options)
                } else {
                    FirebaseApp.initializeApp(appContext)
                }
            }.getOrNull()
        }
    }
}
