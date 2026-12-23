package com.sipun.downly.core.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class UpdateVerifierTest {
    @Test
    fun verifyDigestChecksSha256Correctly() {
        val temp = File.createTempFile("downly-verifier", ".bin")
        try {
            val content = "downly-update-payload".toByteArray()
            temp.writeBytes(content)
            val hash = MessageDigest.getInstance("SHA-256").digest(content)
                .joinToString("") { "%02x".format(it) }

            assertTrue(UpdateVerifier.verifyDigest(temp, "sha256:$hash"))
            assertFalse(UpdateVerifier.verifyDigest(temp, "sha256:" + "0".repeat(64)))
            assertFalse(UpdateVerifier.verifyDigest(temp, "sha256:not-hex"))
            assertFalse(UpdateVerifier.verifyDigest(temp, "md5:$hash"))
        } finally {
            temp.delete()
        }
    }
}
