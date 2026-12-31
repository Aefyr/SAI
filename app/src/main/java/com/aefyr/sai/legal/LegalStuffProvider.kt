package com.aefyr.sai.legal

interface LegalStuffProvider {

    // Implementations return flavor-specific constants.
    @Suppress("SameReturnValue")
    fun hasPrivacyPolicy(): Boolean

    @Suppress("SameReturnValue")
    fun getPrivacyPolicyUrl(): String?

    @Suppress("SameReturnValue")
    fun hasEula(): Boolean

    @Suppress("SameReturnValue")
    fun getEulaUrl(): String
}
