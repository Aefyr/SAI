package com.aefyr.sai.backup2.backuptask.executor

import android.content.Context
import android.os.Handler

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig

import java.io.File
import java.io.OutputStream
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

abstract class SingleBackupTaskExecutor(
    context: Context,
    config: SingleBackupTaskConfig,
    delegatedFile: DelegatedFile
) : CancellableBackupTaskExecutor {

    private val mContext: Context = context.getApplicationContext()
    private val mConfig: SingleBackupTaskConfig = config
    private val mDelegatedFile: DelegatedFile = delegatedFile

    private var mListener: Listener? = null
    private var mListenerHandler: Handler? = null

    private val mIsStarted: AtomicBoolean = AtomicBoolean(false)
    private val mIsCancelled: AtomicBoolean = AtomicBoolean(false)

    fun setListener(listener: Listener, listenerHandler: Handler) {
        ensureNotStarted()

        mListener = listener
        mListenerHandler = listenerHandler
    }

    fun isStarted(): Boolean {
        return mIsStarted.get()
    }

    fun isCancelled(): Boolean {
        return mIsCancelled.get()
    }

    override fun requestCancellation() {
        mIsCancelled.set(true)
    }

    fun execute(executor: Executor) {
        if (mIsStarted.getAndSet(true)) {
            throw IllegalStateException("Unable to call this method after execution has been started")
        }

        executor.execute(this::executeInternal)
    }

    protected abstract fun executeInternal()

    fun getContext(): Context {
        return mContext
    }

    fun getConfig(): SingleBackupTaskConfig {
        return mConfig
    }

    fun getFile(): DelegatedFile {
        return mDelegatedFile
    }

    protected fun ensureNotStarted() {
        if (mIsStarted.get())
            throw IllegalStateException("Unable to call this method after execution has been started")
    }

    @Throws(TaskCancelledException::class)
    protected fun ensureNotCancelled() {
        if (isCancelled())
            throw TaskCancelledException()
    }

    @Throws(Exception::class)
    protected fun getAllApkFilesForPackage(pkg: String): List<File> {
        val applicationInfo = mContext.getPackageManager().getApplicationInfo(pkg, 0)

        val apkFiles = ArrayList<File>()
        apkFiles.add(File(applicationInfo.publicSourceDir))

        val splitPublicSourceDirs = applicationInfo.splitPublicSourceDirs
        if (splitPublicSourceDirs != null) {
            for (splitPath in splitPublicSourceDirs)
                apkFiles.add(File(splitPath))
        }

        return apkFiles
    }

    protected fun notifyStarted() {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onStart() }
    }

    protected fun notifyProgressChanged(current: Long, goal: Long) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onProgressChanged(current, goal) }
    }

    protected fun notifyCancelled() {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onCancelled() }
    }

    protected fun notifySucceeded(backup: Backup?) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onSuccess(backup) }
    }

    protected fun notifyFailed(e: Exception) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onError(e) }
    }

    interface DelegatedFile {

        @Throws(Exception::class)
        fun openOutputStream(): OutputStream

        fun delete()

        @Throws(Exception::class)
        fun readMeta(): Backup

    }

    interface Listener {

        fun onStart()

        fun onProgressChanged(current: Long, goal: Long)

        fun onCancelled()

        fun onSuccess(backup: Backup?)

        fun onError(e: Exception)

    }

    protected class TaskCancelledException : Exception() {

    }

}
