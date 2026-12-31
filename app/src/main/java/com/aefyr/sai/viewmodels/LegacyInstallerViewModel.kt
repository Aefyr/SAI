package com.aefyr.sai.viewmodels

import android.app.Application
import android.content.Context
import android.net.Uri

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

import com.aefyr.sai.installer.ApkSourceBuilder
import com.aefyr.sai.installer.PackageInstallerProvider
import com.aefyr.sai.installer.SAIPackageInstaller
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.Event
import com.aefyr.sai.utils.PreferencesHelper

import java.io.File

class LegacyInstallerViewModel(application: Application) : AndroidViewModel(application), SAIPackageInstaller.InstallationStatusListener {

    companion object {
        const val EVENT_PACKAGE_INSTALLED = "package_installed"
        const val EVENT_INSTALLATION_FAILED = "installation_failed"
    }

    private var mInstaller: SAIPackageInstaller? = null
    private val mContext: Context
    private val mPrefsHelper: PreferencesHelper
    private var mOngoingSessionId: Long = 0

    enum class InstallerState {
        IDLE, INSTALLING
    }

    private val mState: MutableLiveData<InstallerState> = MutableLiveData()
    private val mEvents: MutableLiveData<Event<Array<String>>> = MutableLiveData()

    init {
        mContext = application
        mPrefsHelper = PreferencesHelper.getInstance(mContext)
        ensureInstallerActuality()
    }

    fun getState(): LiveData<InstallerState> {
        return mState
    }

    fun getEvents(): LiveData<Event<Array<String>>> {
        return mEvents
    }

    fun installPackages(apkFiles: List<File>) {
        ensureInstallerActuality()

        val apkSource = ApkSourceBuilder(mContext)
            .fromApkFiles(apkFiles)
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        val installer = mInstaller!!
        mOngoingSessionId = installer.createInstallationSession(apkSource)
        installer.startInstallationSession(mOngoingSessionId)
    }

    fun installPackagesFromZip(zipWithApkFiles: File) {
        ensureInstallerActuality()

        val apkSource = ApkSourceBuilder(mContext)
            .fromZipFile(zipWithApkFiles)
            .setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        val installer = mInstaller!!
        mOngoingSessionId = installer.createInstallationSession(apkSource)
        installer.startInstallationSession(mOngoingSessionId)
    }

    fun installPackagesFromContentProviderZip(zipContentUri: Uri) {
        ensureInstallerActuality()

        val apkSource = ApkSourceBuilder(mContext)
            .fromZipContentUri(zipContentUri)
            .setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        val installer = mInstaller!!
        mOngoingSessionId = installer.createInstallationSession(apkSource)
        installer.startInstallationSession(mOngoingSessionId)
    }

    fun installPackagesFromContentProviderUris(apkUris: List<Uri>) {
        ensureInstallerActuality()

        val apkSource = ApkSourceBuilder(mContext)
            .fromApkContentUris(apkUris)
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        val installer = mInstaller!!
        mOngoingSessionId = installer.createInstallationSession(apkSource)
        installer.startInstallationSession(mOngoingSessionId)
    }

    private fun ensureInstallerActuality() {
        val actualInstaller = PackageInstallerProvider.getInstaller(mContext)
        if (actualInstaller !== mInstaller) {
            mInstaller?.removeStatusListener(this)

            mInstaller = actualInstaller
            actualInstaller.addStatusListener(this)
            mState.setValue(if (actualInstaller.isInstallationInProgress()) InstallerState.INSTALLING else InstallerState.IDLE)
        }
    }

    override fun onCleared() {
        super.onCleared()
        mInstaller!!.removeStatusListener(this)
    }

    override fun onStatusChanged(installationID: Long, status: SAIPackageInstaller.InstallationStatus, packageNameOrErrorDescription: String?) {
        if (installationID != mOngoingSessionId)
            return

        when (status) {
            SAIPackageInstaller.InstallationStatus.QUEUED,
            SAIPackageInstaller.InstallationStatus.INSTALLING ->
                mState.setValue(InstallerState.INSTALLING)
            SAIPackageInstaller.InstallationStatus.INSTALLATION_SUCCEED -> {
                mState.setValue(InstallerState.IDLE)
                mEvents.setValue(Event<Array<String>>(eventPayload(EVENT_PACKAGE_INSTALLED, packageNameOrErrorDescription)))
            }
            SAIPackageInstaller.InstallationStatus.INSTALLATION_FAILED -> {
                mState.setValue(InstallerState.IDLE)
                mEvents.setValue(Event<Array<String>>(eventPayload(EVENT_INSTALLATION_FAILED, packageNameOrErrorDescription)))
            }
        }
    }

    //Event payload keeps Java's String[] semantics where the second element may be null
    @Suppress("UNCHECKED_CAST")
    private fun eventPayload(first: String, second: String?): Array<String> {
        val payload: Array<String?> = arrayOf(first, second)
        return payload as Array<String>
    }
}
