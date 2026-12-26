package com.bedrocklauncher.runtime

import java.io.File
import java.security.MessageDigest

data class VerificationResult(
    val isValid: Boolean,
    val expectedHash: String,
    val actualHash: String
)

object IntegrityVerifier {
    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered(DEFAULT_BUFFER_SIZE).use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyFile(file: File, expectedSha256: String): VerificationResult {
        if (!file.exists() || !file.isFile) {
            return VerificationResult(isValid = false, expectedHash = expectedSha256.lowercase(), actualHash = "")
        }
        val normalizedExpected = expectedSha256.trim().lowercase()
        val actual = computeSha256(file).lowercase()
        return VerificationResult(
            isValid = normalizedExpected.isNotEmpty() && actual == normalizedExpected,
            expectedHash = normalizedExpected,
            actualHash = actual
        )
    }
}
