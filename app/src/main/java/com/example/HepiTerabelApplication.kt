package com.example

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp

class HepiTerabelApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
    }

    companion object {
        fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
            val appContext = context.applicationContext ?: context
            return FirebaseApp.getApps(appContext).firstOrNull()
                ?: runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
        }
    }
}
