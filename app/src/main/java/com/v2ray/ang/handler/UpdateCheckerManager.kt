package com.v2ray.ang.handler

import android.os.Build
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.dto.CheckUpdateResult
import com.v2ray.ang.dto.GitHubRelease
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.extension.concatUrl
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object UpdateCheckerManager {
    suspend fun checkForUpdate(includePreRelease: Boolean = false): CheckUpdateResult = withContext(Dispatchers.IO) {
        val url = buildReleaseApiUrl(includePreRelease)

        val proxyUsername = SettingsManager.getSocksUsername()
        val proxyPassword = SettingsManager.getSocksPassword()

        var response = HttpUtil.getUrlContent(
            UrlContentRequest(
                url = url,
                timeout = 5000
            )
        )
        if (response.isNullOrEmpty()) {
            val httpPort = SettingsManager.getHttpPort()
            response = HttpUtil.getUrlContent(
                UrlContentRequest(
                    url = url,
                    timeout = 5000,
                    httpPort = httpPort,
                    proxyUsername = proxyUsername,
                    proxyPassword = proxyPassword
                )
            )
                ?: throw IllegalStateException("Failed to get response")
        }

        val latestRelease = if (includePreRelease) {
            JsonUtil.fromJsonSafe(response, Array<GitHubRelease>::class.java)
                ?.firstOrNull()
                ?: throw IllegalStateException("No pre-release found")
        } else {
            JsonUtil.fromJsonSafe(response, GitHubRelease::class.java)
        }
        if (latestRelease == null) {
            return@withContext CheckUpdateResult(hasUpdate = false)
        }

        val latestVersion = latestRelease.tagName.removePrefix("v").removePrefix("V")
        LogUtil.i(
            AppConfig.TAG,
            "Found new version: $latestVersion (current: ${BuildConfig.VERSION_NAME})"
        )

        return@withContext if (compareVersions(latestVersion, BuildConfig.VERSION_NAME) > 0) {
            val downloadUrl = resolveDownloadUrl(
                release = latestRelease,
                supportedAbis = Build.SUPPORTED_ABIS.toList(),
                isFdroidBuild = BuildConfig.APPLICATION_ID.contains("fdroid", ignoreCase = true)
            )
            CheckUpdateResult(
                hasUpdate = true,
                latestVersion = latestVersion,
                releaseNotes = latestRelease.body.orEmpty(),
                downloadUrl = downloadUrl,
                isPreRelease = latestRelease.prerelease
            )
        } else {
            CheckUpdateResult(hasUpdate = false)
        }
    }

    internal fun buildReleaseApiUrl(includePreRelease: Boolean): String =
        if (includePreRelease) {
            AppConfig.APP_API_URL
        } else {
            AppConfig.APP_API_URL.concatUrl("latest")
        }

    internal fun compareVersions(version1: String, version2: String): Int {
        val clean1 = version1.trim().removePrefix("v").removePrefix("V").substringBefore("+")
        val clean2 = version2.trim().removePrefix("v").removePrefix("V").substringBefore("+")

        val main1 = clean1.substringBefore("-")
        val main2 = clean2.substringBefore("-")
        val pre1 = clean1.substringAfter("-", "")
        val pre2 = clean2.substringAfter("-", "")

        val parts1 = main1.split(".")
        val parts2 = main2.split(".")

        for (i in 0 until maxOf(parts1.size, parts2.size)) {
            val num1 = parts1.getOrNull(i)?.toIntOrNull() ?: 0
            val num2 = parts2.getOrNull(i)?.toIntOrNull() ?: 0
            if (num1 != num2) return num1.compareTo(num2)
        }

        return when {
            pre1.isEmpty() && pre2.isEmpty() -> 0
            pre1.isEmpty() -> 1
            pre2.isEmpty() -> -1
            else -> pre1.compareTo(pre2, ignoreCase = true)
        }
    }

    internal fun resolveDownloadUrl(
        release: GitHubRelease,
        supportedAbis: List<String>,
        isFdroidBuild: Boolean
    ): String {
        val fDroid = "fdroid"
        val apkAssets = release.assets.orEmpty().filter {
            it.name.endsWith(".apk", ignoreCase = true)
        }
        val preferredPool = apkAssets.filter { asset ->
            if (isFdroidBuild) {
                asset.name.contains(fDroid, ignoreCase = true)
            } else {
                !asset.name.contains(fDroid, ignoreCase = true)
            }
        }.ifEmpty { apkAssets }

        for (abi in supportedAbis) {
            val abiMatch = preferredPool.firstOrNull { it.name.contains(abi, ignoreCase = true) }
            if (abiMatch != null) return abiMatch.browserDownloadUrl
        }

        val universalMatch = preferredPool.firstOrNull {
            it.name.contains("universal", ignoreCase = true)
        }
        if (universalMatch != null) return universalMatch.browserDownloadUrl

        val anyApk = preferredPool.firstOrNull()
        if (anyApk != null) return anyApk.browserDownloadUrl

        if (release.htmlUrl.isNotBlank()) return release.htmlUrl
        if (release.tagName.isNotBlank()) return "${AppConfig.APP_URL}/releases/tag/${release.tagName}"
        return "${AppConfig.APP_URL}/releases"
    }
}
