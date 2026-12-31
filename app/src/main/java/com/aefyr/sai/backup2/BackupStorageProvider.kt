package com.aefyr.sai.backup2

import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData

interface BackupStorageProvider {

    fun getId(): String

    fun getName(): String

    fun isSetup(): Boolean

    fun getIsSetupLiveData(): LiveData<Boolean>

    fun createSetupFragment(): Fragment

    fun createSettingsFragment(): Fragment

    fun getStorage(): BackupStorage
}
