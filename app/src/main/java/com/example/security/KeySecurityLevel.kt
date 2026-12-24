package com.example.security

enum class KeySecurityLevel(val apiValue: String, val displayLabel: String, val isHardwareBacked: Boolean) {
    STRONGBOX("STRONGBOX", "StrongBox Hardware Security Module", true),
    TEE("TEE", "Trusted Execution Environment (TEE)", true),
    SOFTWARE("SOFTWARE", "Software Keystore (Non-Hardware Fallback)", false),
    UNKNOWN("UNKNOWN", "Unverified Keystore Backing", false);

    companion object {
        fun fromApi(raw: String?): KeySecurityLevel =
            entries.firstOrNull { it.apiValue.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}
