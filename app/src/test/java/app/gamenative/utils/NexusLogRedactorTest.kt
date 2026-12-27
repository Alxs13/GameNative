package app.gamenative.utils

import org.junit.Assert.*
import org.junit.Test

class NexusLogRedactorTest {
    @Test fun stripsCommonCredentialsAndEmail() {
        val input = listOf("Authorization: Bearer token-private", "refresh_token=refresh-private", "password: secret-private", "owner@example.invalid", "Renderer initialized").joinToString("\n")
        val output = NexusLogRedactor.redact(input)
        listOf("token-private", "refresh-private", "secret-private", "owner@example.invalid").forEach { assertFalse(output.contains(it)) }
        assertTrue(output.contains("Renderer initialized"))
    }
}
