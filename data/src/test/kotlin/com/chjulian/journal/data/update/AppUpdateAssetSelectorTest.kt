package com.chjulian.journal.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateAssetSelectorTest {

    @Test
    fun `isAllowedDownloadUrl allows only https GitHub release hosts`() {
        assertTrue(
            AppUpdateRepositoryImpl.isAllowedDownloadUrl(
                "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/app-public-release.apk",
            ),
        )
        assertTrue(
            AppUpdateRepositoryImpl.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345",
            ),
        )
        assertFalse(
            AppUpdateRepositoryImpl.isAllowedDownloadUrl(
                "http://github.com/ChJulian13/Journal/releases/download/v1.1.0/app.apk",
            ),
        )
        assertFalse(
            AppUpdateRepositoryImpl.isAllowedDownloadUrl(
                "https://evil.example.com/app.apk",
            ),
        )
        assertFalse(AppUpdateRepositoryImpl.isAllowedDownloadUrl(""))
    }

    @Test
    fun `selectBestApkAsset prefers matching flavor and ignores non-apk or untrusted assets`() {
        val assets = listOf(
            GitHubReleaseAssetDto(
                name = "checksums.txt",
                browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/checksums.txt",
            ),
            GitHubReleaseAssetDto(
                name = "Journal-personal-release.apk",
                browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-personal-release.apk",
            ),
            GitHubReleaseAssetDto(
                name = "Journal-public-release.apk",
                browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-public-release.apk",
            ),
            GitHubReleaseAssetDto(
                name = "Journal-public-untrusted.apk",
                browserDownloadUrl = "https://untrusted.example.com/app.apk",
            ),
        )

        assertEquals(
            "Journal-public-release.apk",
            AppUpdateRepositoryImpl.selectBestApkAsset(assets, "public")?.name,
        )
        assertEquals(
            "Journal-personal-release.apk",
            AppUpdateRepositoryImpl.selectBestApkAsset(assets, "personal")?.name,
        )
        assertNull(
            AppUpdateRepositoryImpl.selectBestApkAsset(
                listOf(assets.first(), assets.last()),
                "public",
            ),
        )
    }

    @Test
    fun `selectBestApkAsset falls back to single apk when flavor name is absent`() {
        val single = GitHubReleaseAssetDto(
            name = "Journal-v1.1.0.apk",
            browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-v1.1.0.apk",
        )
        assertEquals(
            single,
            AppUpdateRepositoryImpl.selectBestApkAsset(listOf(single), "public"),
        )
    }

    @Test
    fun `selectBestApkAsset never cross-matches public and personal flavors`() {
        val publicApk = GitHubReleaseAssetDto(
            name = "Journal-public-v1.1.0.apk",
            browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-public-v1.1.0.apk",
        )
        val personalApk = GitHubReleaseAssetDto(
            name = "Journal-personal-v1.1.0.apk",
            browserDownloadUrl = "https://github.com/ChJulian13/Journal/releases/download/v1.1.0/Journal-personal-v1.1.0.apk",
        )

        assertNull(AppUpdateRepositoryImpl.selectBestApkAsset(listOf(publicApk), "personal"))
        assertNull(AppUpdateRepositoryImpl.selectBestApkAsset(listOf(personalApk), "public"))
    }
}
