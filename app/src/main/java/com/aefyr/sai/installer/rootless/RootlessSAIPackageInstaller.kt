package com.aefyr.sai.installer.rootless

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.util.SparseLongArray

import androidx.core.content.ContextCompat

import com.aefyr.sai.R
import com.aefyr.sai.installer.SAIPackageInstaller
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils

class RootlessSAIPackageInstaller private constructor(c: Context) : SAIPackageInstaller(c) {

    private val mFurtherInstallationEventsReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val sessionId = mSessionsMap.get(intent.getIntExtra(RootlessSAIPIService.EXTRA_SESSION_ID, -1), -1)
            if (sessionId == -1L)
                return
            when (intent.getIntExtra(RootlessSAIPIService.EXTRA_INSTALLATION_STATUS, -1)) {
                RootlessSAIPIService.STATUS_SUCCESS -> {
                    dispatchSessionUpdate(sessionId, SAIPackageInstaller.InstallationStatus.INSTALLATION_SUCCEED, intent.getStringExtra(RootlessSAIPIService.EXTRA_PACKAGE_NAME))
                    val ongoing = getOngoingInstallation()
                    if (ongoing != null && sessionId == ongoing.getId())
                        installationCompleted()
                }
                RootlessSAIPIService.STATUS_FAILURE -> {
                    dispatchSessionUpdate(sessionId, SAIPackageInstaller.InstallationStatus.INSTALLATION_FAILED, intent.getStringExtra(RootlessSAIPIService.EXTRA_ERROR_DESCRIPTION))
                    val ongoing = getOngoingInstallation()
                    if (ongoing != null && sessionId == ongoing.getId())
                        installationCompleted()
                }
            }
        }
    }

    private lateinit var mPackageInstaller: PackageInstaller

    /**
     * Maps Android PackageInstaller session id to SAIPackageInstaller QueuedInstallation id
     */
    private val mSessionsMap = SparseLongArray()

    init {
        mPackageInstaller = getContext().getPackageManager().getPackageInstaller()
        val filter = IntentFilter(RootlessSAIPIService.ACTION_INSTALLATION_STATUS_NOTIFICATION)
        ContextCompat.registerReceiver(getContext(), mFurtherInstallationEventsReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        sInstance = this
    }

    @SuppressLint("DefaultLocale")
    override fun installApkFiles(aApkSource: ApkSource) {
        cleanOldSessions()

        var session: PackageInstaller.Session? = null
        try {
            aApkSource.use { apkSource ->
                val sessionParams = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                sessionParams.setInstallLocation(PreferencesHelper.getInstance(getContext()).getInstallLocation())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    sessionParams.setInstallReason(PackageManager.INSTALL_REASON_USER)

                val sessionID = mPackageInstaller.createSession(sessionParams)
                mSessionsMap.put(sessionID, getOngoingInstallation()!!.getId())

                val openedSession = mPackageInstaller.openSession(sessionID)
                session = openedSession
                var currentApkFile = 0
                while (apkSource.nextApk()) {
                    apkSource.openApkInputStream().use { inputStream ->
                        openedSession.openWrite(String.format("%d.apk", currentApkFile++), 0, apkSource.getApkLength()).use { outputStream ->
                            IOUtils.copyStream(inputStream, outputStream)
                            openedSession.fsync(outputStream)
                        }
                    }
                }

                val callbackIntent = Intent(getContext(), RootlessSAIPIService::class.java)
                val pendingIntent = PendingIntent.getService(getContext(), 0, callbackIntent, PendingIntent.FLAG_IMMUTABLE)
                openedSession.commit(pendingIntent.getIntentSender())
            }
        } catch (e: Exception) {
            Log.w(TAG, e)
            dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_FAILED, getContext().getString(R.string.installer_error_rootless, Utils.throwableToString(e)))
            installationCompleted()
        } finally {
            session?.close()
        }
    }

    private fun cleanOldSessions() {
        var cleanedSessions = 0
        val start = System.currentTimeMillis()

        for (sessionInfo in mPackageInstaller.getMySessions()) {
            try {
                mPackageInstaller.abandonSession(sessionInfo.getSessionId())
                cleanedSessions++
            } catch (e: Exception) {
                Log.w(TAG, "Unable to abandon session", e)
            }
        }

        Log.d(TAG, String.format("Cleaned %d sessions in %d ms.", cleanedSessions, (System.currentTimeMillis() - start)))
    }

    companion object {
        private const val TAG = "RootlessSAIPI"

        @SuppressLint("StaticFieldLeak")//This is application context, lul
        private var sInstance: RootlessSAIPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootlessSAIPackageInstaller {
            return sInstance ?: RootlessSAIPackageInstaller(c)
        }
    }
}
