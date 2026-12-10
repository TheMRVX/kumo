package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.GitHubRelease
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpdateCheckerManagerTest {

    @Test
    fun releaseApiUrlsPointToKumoRepository() {
        assertEquals(
            "https://api.github.com/repos/TheMRVX/kumo/releases/latest",
            UpdateCheckerManager.buildReleaseApiUrl(includePreRelease = false)
        )
        assertEquals(
            "https://api.github.com/repos/TheMRVX/kumo/releases",
            UpdateCheckerManager.buildReleaseApiUrl(includePreRelease = true)
        )
        assertEquals("https://github.com/TheMRVX/kumo", AppConfig.APP_URL)
        assertEquals("https://t.me/KUMO_VPN_NEWS", AppConfig.TG_CHANNEL_URL)
    }

    @Test
    fun compareVersionsHandlesSemverAndPreReleasesSafely() {
        assertTrue(UpdateCheckerManager.compareVersions("2.0.0", "1.9.9") > 0)
        assertTrue(UpdateCheckerManager.compareVersions("v1.2.0", "1.2.0") == 0)
        assertTrue(UpdateCheckerManager.compareVersions("1.2.0", "1.2.0-beta.1") > 0)
        assertTrue(UpdateCheckerManager.compareVersions("1.2.0-beta.2", "1.2.0-beta.1") > 0)
        assertTrue(UpdateCheckerManager.compareVersions("1.1.0", "1.2.0") < 0)
    }

    @Test
    fun resolveDownloadUrlMatchesAbiThenUniversalThenReleasePage() {
        val multiAssetRelease = GitHubRelease(
            tagName = "v1.5.0",
            body = "Release notes",
            assets = listOf(
                GitHubRelease.Asset("kumo-universal.apk", "https://example.com/universal.apk"),
                GitHubRelease.Asset("kumo-arm64-v8a.apk", "https://example.com/arm64.apk"),
                GitHubRelease.Asset("kumo-arm64-v8a-fdroid.apk", "https://example.com/arm64-fdroid.apk")
            ),
            htmlUrl = "https://github.com/TheMRVX/kumo/releases/tag/v1.5.0"
        )

        assertEquals(
            "https://example.com/arm64.apk",
            UpdateCheckerManager.resolveDownloadUrl(
                release = multiAssetRelease,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                isFdroidBuild = false
            )
        )

        assertEquals(
            "https://example.com/universal.apk",
            UpdateCheckerManager.resolveDownloadUrl(
                release = multiAssetRelease,
                supportedAbis = listOf("x86_64"),
                isFdroidBuild = false
            )
        )

        val noAssetsRelease = GitHubRelease(
            tagName = "v1.5.1",
            body = "",
            assets = emptyList(),
            htmlUrl = "https://github.com/TheMRVX/kumo/releases/tag/v1.5.1"
        )
        assertEquals(
            "https://github.com/TheMRVX/kumo/releases/tag/v1.5.1",
            UpdateCheckerManager.resolveDownloadUrl(
                release = noAssetsRelease,
                supportedAbis = listOf("arm64-v8a"),
                isFdroidBuild = false
            )
        )
    }
}
