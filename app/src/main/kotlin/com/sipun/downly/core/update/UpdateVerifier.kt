package com.sipun.downly.core.update

import com.sipun.downly.utils.sha256Hex
import java.io.File

object UpdateVerifier {
    fun verifyDigest(file: File, expected: String): Boolean {
        val expectedHash = expected.substringAfter("sha256:", "").trim().lowercase()
        if (expectedHash.length != 64 || expectedHash.any { it !in "0123456789abcdef" }) {
            return false
        }
        return sha256Hex(file) == expectedHash
    }
}
