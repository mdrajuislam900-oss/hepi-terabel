package com.example.data.model

const val DEFAULT_UPDATE_APK_URL =
    "https://github.com/mdrajuislam900-oss/hepi-terabel/releases/latest/download/hepi-terabel-latest.apk"

const val UPDATE_CONFIG_RTDB_PATH = "app_config/latest_update"
const val UPDATE_VERSION_CODE_RTDB_PATH = "app_config/latest_version_code"
const val UPDATE_FORCE_RTDB_PATH = "app_config/force_update"
const val UPDATE_CONFIG_FALLBACK_RTDB_PATH = "appConfig/latestVersion"
const val ADMIN_AUTH_RTDB_PATH = "app_config/admin_auth"

const val DEFAULT_UPDATE_RELEASE_NOTES =
    "New features, speed improvements, and bug fixes."

data class AppUpdateConfig(
    val versionCode: Int = 1,
    val versionName: String = "1.0",
    val updateUrl: String = DEFAULT_UPDATE_APK_URL,
    val releaseNotes: String = DEFAULT_UPDATE_RELEASE_NOTES,
    val forceUpdate: Boolean = false,
    val updatedAt: Long = 0L,
    val sourcePath: String = UPDATE_CONFIG_RTDB_PATH
)

/**
 * Returns true if [remote] represents a newer app release than the installed
 * [installedVersionCode] / [installedVersionName].
 */
fun isUpdateAvailable(
    installedVersionCode: Int,
    installedVersionName: String,
    remote: AppUpdateConfig
): Boolean {
    if (remote.versionCode > installedVersionCode) return true
    return compareVersionNames(remote.versionName, installedVersionName) > 0
}

/**
 * Compares dot-separated version strings numerically (e.g. "1.10" > "1.2", "v1.1" > "1.0").
 */
fun compareVersionNames(remoteVersion: String, installedVersion: String): Int {
    val remoteParts = parseVersionParts(remoteVersion)
    val installedParts = parseVersionParts(installedVersion)
    val maxLen = maxOf(remoteParts.size, installedParts.size)
    if (maxLen == 0) return 0

    for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val l = installedParts.getOrElse(i) { 0 }
        if (r != l) return r.compareTo(l)
    }
    return 0
}

private fun parseVersionParts(raw: String): List<Int> {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V")
    if (cleaned.isEmpty()) return emptyList()
    return cleaned.split('.').mapNotNull { segment ->
        segment.trim().takeWhile { it.isDigit() }.toIntOrNull()
    }
}
