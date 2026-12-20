package com.example.data.model

const val DEFAULT_UPDATE_APK_URL =
    "https://github.com/mdrajuislam900-oss/hepi-terabel-releases/releases/download/v1.0/app-debug.apk"

data class AppUpdateConfig(
    val versionCode: Int = 1,
    val versionName: String = "1.0",
    val updateUrl: String = DEFAULT_UPDATE_APK_URL,
    val releaseNotes: String = "New features and bug fixes",
    val forceUpdate: Boolean = false,
    val updatedAt: Long = 0L
)
