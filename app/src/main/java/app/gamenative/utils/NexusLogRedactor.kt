package app.gamenative.utils

/** Best-effort redaction; review all diagnostic exports before sharing. */
object NexusLogRedactor {
    private val secretLine = Regex(
        """(?i)(authorization|cookie|set-cookie|access[_ -]?token|refresh[_ -]?token|password|passwd|client[_ -]?secret|api[_ -]?key|session[_ -]?ticket|steam[_ -]?ticket|auth[_ -]?token)["']?\s*[:=]\s*.*"""
    )
    private val bearer = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/\-=]+""")
    private val jwt = Regex("""\beyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\b""")
    private val email = Regex("""(?i)\b[A-Z0-9._%+\-]+@[A-Z0-9.\-]+\.[A-Z]{2,}\b""")
    fun redact(input: String): String = input.lineSequence().joinToString("\n") { line ->
        email.replace(jwt.replace(bearer.replace(secretLine.replace(line) { it.groupValues[1] + "=[REDACTED]" }, "Bearer [REDACTED]"), "[REDACTED_JWT]"), "[REDACTED_EMAIL]")
    }
}
