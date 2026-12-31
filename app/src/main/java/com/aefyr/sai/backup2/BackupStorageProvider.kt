package com.aefyr.sai.backup2

import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData

interface BackupStorageProvider {

    // Provider contract; the local provider currently returns its STORAGE_ID.
    @Suppress("SameReturnValue")
    fun getId(): String

    fun getName(): String

    fun isSetup(): Boolean

    fun getIsSetupLiveData(): LiveData<Boolean>

    fun createSetupFragment(): Fragment

    fun createSettingsFragment(): Fragment

    fun getStorage(): BackupStorage
}
