package com.example.messages.data.otp

/**
 * Physical handover codes often arrive days before a parcel, gas cylinder or pickup.
 * Do not infer that the delivery happened; the original SMS is never auto-cleaned.
 * An evident physical context is enough to preserve a message even if its wording is unusual.
 */
object DeliveryOtpPolicy {
    const val ORDINARY_RETENTION_MS = 24L * 60 * 60 * 1000
    const val DELIVERY_RETENTION_MS = 7L * ORDINARY_RETENTION_MS
    private val physicalContext = Regex(
        """\b(?:deliver(?:y|ies|ed|ing)|courier|parcel|shipment|package|pick[ -]?up|hand[ -]?over|delivery\s+(?:person|partner|agent|associate)|cylinder|indane|bharatgas|hp\s*gas|collect(?:ion)?\s+(?:your\s+)?(?:order|parcel|package)|rider)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val codeContext = Regex(
        """\b(?:otp|dac|one[- ]time\s+(?:password|code)|passcode|pin|code)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val explicitDacCode = Regex("""\bDAC\b\s*\)?\s*(?:is\b\s*)?[:#=–-]?\s*[0-9]{6}\b""", RegexOption.IGNORE_CASE)
    fun protectsOriginal(body: String): Boolean = explicitDacCode.containsMatchIn(body) ||
        (physicalContext.containsMatchIn(body) && codeContext.containsMatchIn(body))

    fun retentionMs(body: String) = if (protectsOriginal(body)) DELIVERY_RETENTION_MS else ORDINARY_RETENTION_MS
}
