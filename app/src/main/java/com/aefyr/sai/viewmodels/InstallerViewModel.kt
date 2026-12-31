package com.aefyr.sai.viewmodels

import android.app.Application
import android.net.Uri

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

import com.aefyr.sai.installer.ApkSourceBuilder
import com.aefyr.sai.installer2.base.SaiPiSessionObserver
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.base.model.SaiPiSessionStatus
import com.aefyr.sai.installer2.impl.FlexSaiPackageInstaller
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.Event2
import com.aefyr.sai.utils.PreferencesHelper

import java.io.File

class InstallerViewModel(application: Application) : AndroidViewModel(application), SaiPiSessionObserver {

    private var mInstaller: FlexSaiPackageInstaller = FlexSaiPackageInstaller.getInstance(getApplication())
    private var mPrefsHelper: PreferencesHelper = PreferencesHelper.getInstance(getApplication())

    private val mSessions: MutableLiveData<List<SaiPiSessionState>> = MutableLiveData()

    private val mEvents: MutableLiveData<Event2> = MutableLiveData()

    init {
        mInstaller.registerSessionObserver(this)
    }

    fun getEvents(): LiveData<Event2> {
        return mEvents
    }

    fun getSessions(): LiveData<List<SaiPiSessionState>> {
        return mSessions
    }

    fun installPackages(apkFiles: List<File>) {
        val apkSource = ApkSourceBuilder(getApplication())
            .fromApkFiles(apkFiles)
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        install(apkSource)
    }

    fun installPackagesFromZip(zipWithApkFiles: List<File>) {
        for (zipFile in zipWithApkFiles) {
            val apkSource = ApkSourceBuilder(getApplication())
                .fromZipFile(zipFile)
                .setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
                .setReadZipViaZipFileEnabled(mPrefsHelper.shouldUseZipFileApi())
                .setSigningEnabled(mPrefsHelper.shouldSignApks())
                .build()

            install(apkSource)
        }
    }

    fun installPackagesFromContentProviderZip(zipContentUri: Uri) {
        val apkSource = ApkSourceBuilder(getApplication())
            .fromZipContentUri(zipContentUri)
            .setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
            .setReadZipViaZipFileEnabled(mPrefsHelper.shouldUseZipFileApi())
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        install(apkSource)
    }

    fun installPackagesFromContentProviderUris(apkUris: List<Uri>) {
        val apkSource = ApkSourceBuilder(getApplication())
            .fromApkContentUris(apkUris)
            .setSigningEnabled(mPrefsHelper.shouldSignApks())
            .build()

        install(apkSource)
    }

    private fun install(apkSource: ApkSource) {
        mInstaller.enqueueSession(mInstaller.createSessionOnInstaller(mPrefsHelper.getInstaller(), SaiPiSessionParams(apkSource)))
    }

    override fun onCleared() {
        mInstaller.unregisterSessionObserver(this)
    }

    override fun onSessionStateChanged(state: SaiPiSessionState) {
        when (state.status()) {
            SaiPiSessionStatus.INSTALLATION_SUCCEED ->
                mEvents.value = Event2(EVENT_PACKAGE_INSTALLED, state.packageName())
            SaiPiSessionStatus.INSTALLATION_FAILED ->
                mEvents.value = Event2(EVENT_INSTALLATION_FAILED, arrayOf(state.shortError(), state.fullError()))
            else -> {
            }
        }

        mSessions.value = mInstaller.getSessions()
    }

    companion object {
        const val EVENT_PACKAGE_INSTALLED = "package_installed"

        /**
         * Payload is a `String[2]` with shortError at 0 and fullError or null at 1
         */
        const val EVENT_INSTALLATION_FAILED = "installation_failed"
    }
}
