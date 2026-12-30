package com.taskflow.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun versionComparisonHandlesSemverAndVPrefix() {
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.4", "1.0.3"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.1.0", "1.0.3"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.0.10", "1.0.3"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.3", "1.0.3"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.0.2", "1.0.3"))
        assertFalse(AppUpdateChecker.isNewerVersion("invalid", "1.0.3"))
    }

    @Test
    fun evaluateDetectsNewerReleaseAndFiltersUntrustedUrls() {
        val json = """
            {
              "tag_name": "v1.1.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/zerone19/taskflow-android/releases/tag/v1.1.0",
              "body": "Tambahan fitur Plan dan perbaikan pengingat.",
              "assets": [
                {
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/SHA256SUMS.txt"
                },
                {
                  "name": "TaskFlow-v1.1.0.apk",
                  "browser_download_url": "https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val state = AppUpdateChecker.evaluate(json, "1.0.3")
        assertTrue(state is UpdateCheckState.UpdateAvailable)
        val release = (state as UpdateCheckState.UpdateAvailable).release
        assertEquals("1.1.0", release.versionName)
        assertEquals(
            "https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk",
            release.apkUrl
        )
        assertEquals("Tambahan fitur Plan dan perbaikan pengingat.", release.notes)

        val upToDate = AppUpdateChecker.evaluate(json, "1.1.0")
        assertEquals(UpdateCheckState.UpToDate("1.1.0"), upToDate)
    }

    @Test
    fun parseReleaseDropsUntrustedApkDownloadUrlAndSkipsDrafts() {
        val untrusted = """
            {
              "tag_name": "v1.2.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://evil.example/release",
              "assets": [
                {
                  "name": "TaskFlow.apk",
                  "browser_download_url": "https://evil.example/TaskFlow.apk"
                }
              ]
            }
        """.trimIndent()
        val release = AppUpdateChecker.parseRelease(untrusted).getOrThrow()
        assertEquals(AppUpdateChecker.RELEASES_PAGE, release.releaseUrl)
        assertNull(release.apkUrl)

        val draft = """{"tag_name":"v1.2.0","draft":true,"prerelease":false}"""
        assertTrue(AppUpdateChecker.parseRelease(draft).isFailure)
    }
}
