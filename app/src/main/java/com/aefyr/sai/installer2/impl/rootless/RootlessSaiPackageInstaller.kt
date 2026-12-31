package com.aefyr.sai.installer2.impl.rootless

import android.annotation.SuppressLint

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import androidx.core.content.ContextCompat
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.base.model.SaiPiSessionStatus
import com.aefyr.sai.installer2.impl.BaseSaiPackageInstaller
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.Locale

class RootlessSaiPackageInstaller private constructor(c: Context) : BaseSaiPackageInstaller(c), RootlessSaiPiBroadcastReceiver.EventObserver {

    private var mPackageInstaller: PackageInstaller = getContext().packageManager.packageInstaller
    private var mExecutor: ExecutorService = Executors.newFixedThreadPool(4)
    private val mWorkerThread = HandlerThread("RootlessSaiPi Worker")
    private val mWorkerHandler: Handler

    private var mAndroidPiSessionIdToSaiPiSessionId = ConcurrentHashMap<Int, String>()
    private var mSessionIdToAppTempName = ConcurrentHashMap<String, String>()

    private val mBroadcastReceiver: RootlessSaiPiBroadcastReceiver

    init {

        mWorkerThread.start()
        mWorkerHandler = Handler(mWorkerThread.getLooper())

        mBroadcastReceiver = RootlessSaiPiBroadcastReceiver(getContext())
        mBroadcastReceiver.addEventObserver(this)
        val filter = IntentFilter(RootlessSaiPiBroadcastReceiver.ACTION_DELIVER_PI_EVENT)
        ContextCompat.registerReceiver(getContext(), mBroadcastReceiver, filter, null, mWorkerHandler, ContextCompat.RECEIVER_NOT_EXPORTED)

        sInstance = this
    }

    override fun enqueueSession(sessionId: String) {
        val params = takeCreatedSession(sessionId)!!
        setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.QUEUED).appTempName(params.apkSource().getAppName()).build())
        mExecutor.submit { install(sessionId, params) }
    }

    private fun install(sessionId: String, params: SaiPiSessionParams) {
        var session: PackageInstaller.Session? = null
        var appTempName: String? = null
        try {
            params.apkSource().use { apkSource ->
                val tempName = apkSource.getAppName()
                appTempName = tempName
                if (tempName != null)
                    mSessionIdToAppTempName[sessionId] = tempName

                setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLING).appTempName(appTempName).build())

                val sessionParams = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                sessionParams.setInstallLocation(PreferencesHelper.getInstance(getContext()).getInstallLocation())
                sessionParams.setInstallReason(PackageManager.INSTALL_REASON_USER)

                val androidSessionId = mPackageInstaller.createSession(sessionParams)
                mAndroidPiSessionIdToSaiPiSessionId[androidSessionId] = sessionId

                val openedSession = mPackageInstaller.openSession(androidSessionId)
                session = openedSession
                var currentApkFile = 0
                while (apkSource.nextApk()) {
                    apkSource.openApkInputStream().use { inputStream ->
                        openedSession.openWrite(String.format(Locale.ROOT, "%d.apk", currentApkFile++), 0, apkSource.getApkLength()).use { outputStream ->
                            IOUtils.copyStream(inputStream, outputStream)
                            openedSession.fsync(outputStream)
                        }
                    }
                }

                val callbackIntent = Intent(RootlessSaiPiBroadcastReceiver.ACTION_DELIVER_PI_EVENT)
                callbackIntent.setPackage(getContext().packageName)
                val pendingIntent = PendingIntent.getBroadcast(getContext(), 0, callbackIntent, PendingIntent.FLAG_IMMUTABLE)
                openedSession.commit(pendingIntent.intentSender)
            }
        } catch (e: Exception) {
            Log.w(TAG, e)
            session?.abandon()

            setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_FAILED).appTempName(appTempName).error(e.localizedMessage, Utils.throwableToString(e)).build())
        } finally {
            session?.close()
        }
    }

    override fun onInstallationSucceeded(sessionId: Int, packageName: String?) {
        val saiSessionId = mAndroidPiSessionIdToSaiPiSessionId[sessionId] ?: return

        setSessionState(saiSessionId, SaiPiSessionState.Builder(saiSessionId, SaiPiSessionStatus.INSTALLATION_SUCCEED).packageName(packageName).resolvePackageMeta(getContext()).build())
    }

    override fun onInstallationFailed(sessionId: Int, shortError: String, fullError: String?) {
        val saiSessionId = mAndroidPiSessionIdToSaiPiSessionId[sessionId] ?: return

        setSessionState(saiSessionId, SaiPiSessionState.Builder(saiSessionId, SaiPiSessionStatus.INSTALLATION_FAILED)
            .appTempName(mSessionIdToAppTempName.remove(saiSessionId))
            .error(shortError, fullError)
            .build())
    }

    override fun tag(): String {
        return TAG
    }

    companion object {
        private const val TAG = "RootlessSaiPi"

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: RootlessSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootlessSaiPackageInstaller {
            synchronized(RootlessSaiPackageInstaller::class.java) {
                return sInstance ?: RootlessSaiPackageInstaller(c)
            }
        }
    }
}
