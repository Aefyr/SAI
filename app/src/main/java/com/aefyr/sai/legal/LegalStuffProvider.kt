package com.aefyr.sai.legal

interface LegalStuffProvider {

    fun hasPrivacyPolicy(): Boolean

    fun getPrivacyPolicyUrl(): String?

    fun hasEula(): Boolean

    fun getEulaUrl(): String
}
