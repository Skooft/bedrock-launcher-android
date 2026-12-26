package com.bedrocklauncher.runtime

import com.bedrocklauncher.model.CompatibilityInfo
import com.bedrocklauncher.model.InstalledVersion
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.ReleaseChannel
import com.bedrocklauncher.model.WorldRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CompatibilityAndIntegrityTest {

    private val baseCompat = CompatibilityInfo(
        minSdk = 26,
        supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
        worldFormatVersion = 10
    )

    private val olderVersion = MinecraftVersion(
        id = "bedrock-1.20.81",
        versionName = "1.20.81",
        versionCode = 972008101L,
        channel = ReleaseChannel.RELEASE,
        releaseDate = "Apr 23, 2026",
        releaseNotes = "Legacy release",
        downloadUrl = "https://example.com/1.20.81.apk",
        fileSizeBytes = 584_900_000L,
        sha256 = "abc",
        compatibility = baseCompat
    )

    @Test
    fun evaluate_detectsDowngradeAndWorldRisk() {
        val checker = CompatibilityChecker(deviceSdk = 34, deviceAbis = listOf("arm64-v8a"))
        val installed = InstalledVersion(
            versionName = "1.21.50",
            versionCode = 972105001L,
            packageName = "com.mojang.minecraftpe"
        )

        val result = checker.evaluate(olderVersion, installed)

        assertTrue(result.isCompatible)
        assertTrue(result.isDowngrade)
        assertTrue(result.requiresUninstallFirst)
        assertEquals(WorldRiskLevel.HIGH, result.worldRiskLevel)
        assertTrue(result.warnings.isNotEmpty())
    }

    @Test
    fun evaluate_blocksIncompatibleAbi() {
        val checker = CompatibilityChecker(deviceSdk = 34, deviceAbis = listOf("x86_64"))
        val result = checker.evaluate(olderVersion, null)

        assertFalse(result.isCompatible)
        assertFalse(result.abiCompatible)
        assertTrue(result.blockingReasons.isNotEmpty())
    }

    @Test
    fun integrityVerifier_computesAndMatchesSha256() {
        val temp = File.createTempFile("bedrock_test_", ".bin")
        try {
            temp.writeText("bedrock-launcher-integrity-check")
            val hash = IntegrityVerifier.computeSha256(temp)
            assertTrue(IntegrityVerifier.verifyFile(temp, hash).isValid)
            assertFalse(IntegrityVerifier.verifyFile(temp, "deadbeef").isValid)
        } finally {
            temp.delete()
        }
    }
}
