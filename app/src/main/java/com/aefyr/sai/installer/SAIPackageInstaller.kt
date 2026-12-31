package com.aefyr.sai.installer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.LongSparseArray

import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.Logs

import java.util.ArrayDeque
import java.util.ArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@SuppressLint("DefaultLocale")
abstract class SAIPackageInstaller protected constructor(c: Context) {
    enum class InstallationStatus {
        QUEUED, INSTALLING, INSTALLATION_SUCCEED, INSTALLATION_FAILED
    }

    private val mContext: Context = c.getApplicationContext()
    private val mHandler: Handler = Handler(Looper.getMainLooper())
    private val mExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val mInstallationQueue: ArrayDeque<QueuedInstallation> = ArrayDeque()
    private val mListeners: ArrayList<InstallationStatusListener> = ArrayList()
    private val mCreatedInstallationSessions: LongSparseArray<QueuedInstallation> = LongSparseArray()

    private var mInstallationInProgress: Boolean = false
    private var mLastInstallationID: Long = 0
    private var mOngoingInstallation: QueuedInstallation? = null

    protected fun getContext(): Context {
        return mContext
    }

    fun interface InstallationStatusListener {
        fun onStatusChanged(installationID: Long, status: InstallationStatus, packageNameOrErrorDescription: String?)
    }

    fun addStatusListener(listener: InstallationStatusListener) {
        mListeners.add(listener)
    }

    fun removeStatusListener(listener: InstallationStatusListener) {
        mListeners.remove(listener)
    }

    fun createInstallationSession(apkSource: ApkSource): Long {
        val installationID = mLastInstallationID++
        mCreatedInstallationSessions.put(installationID, QueuedInstallation(getContext(), apkSource, installationID))
        return installationID
    }

    fun startInstallationSession(sessionID: Long) {
        val installation = mCreatedInstallationSessions.get(sessionID)
        mCreatedInstallationSessions.remove(sessionID)
        if (installation == null)
            return

        mInstallationQueue.addLast(installation)
        dispatchSessionUpdate(installation.getId(), InstallationStatus.QUEUED, null)
        processQueue()
    }

    fun isInstallationInProgress(): Boolean {
        return mInstallationInProgress
    }

    private fun processQueue() {
        if (mInstallationQueue.size == 0 || mInstallationInProgress)
            return

        val installation = mInstallationQueue.removeFirst()
        mOngoingInstallation = installation
        mInstallationInProgress = true

        dispatchCurrentSessionUpdate(InstallationStatus.INSTALLING, null)

        mExecutor.execute { installApkFiles(installation.getApkSource()) }
    }

    protected abstract fun installApkFiles(apkSource: ApkSource)

    protected fun installationCompleted() {
        Logs.d(TAG, String.format("%s->installationCompleted(); mOngoingInstallation.id=%d", javaClass.getSimpleName(), dbgGetOngoingInstallationId()))
        mInstallationInProgress = false
        mOngoingInstallation = null
        processQueue()
    }

    protected fun dispatchSessionUpdate(sessionID: Long, status: InstallationStatus, packageNameOrError: String?) {
        mHandler.post {
            Logs.d(TAG, String.format("%s->dispatchSessionUpdate(%d, %s, %s)", javaClass.getSimpleName(), sessionID, status.name, packageNameOrError))
            for (listener in mListeners)
                listener.onStatusChanged(sessionID, status, packageNameOrError)
        }
    }

    protected fun dispatchCurrentSessionUpdate(status: InstallationStatus, packageNameOrError: String?) {
        Logs.d(TAG, String.format("%s->dispatchCurrentSessionUpdate(%s, %s); mOngoingInstallation.id=%d", javaClass.getSimpleName(), status.name, packageNameOrError, dbgGetOngoingInstallationId()))
        dispatchSessionUpdate(mOngoingInstallation!!.getId(), status, packageNameOrError)
    }

    private fun dbgGetOngoingInstallationId(): Long {
        return mOngoingInstallation?.getId() ?: -1L
    }

    protected fun getOngoingInstallation(): QueuedInstallation? {
        return mOngoingInstallation
    }

    companion object {
        private const val TAG = "SAIPI"
    }
}
