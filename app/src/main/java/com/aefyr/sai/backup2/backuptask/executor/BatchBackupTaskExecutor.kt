package com.aefyr.sai.backup2.backuptask.executor

import android.content.Context
import android.os.Handler
import android.os.HandlerThread

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig

import java.util.Objects
import java.util.Stack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class BatchBackupTaskExecutor(
    context: Context,
    config: BatchBackupTaskConfig,
    singleBackupTaskExecutorFactory: SingleBackupTaskExecutorFactory
) : CancellableBackupTaskExecutor {

    private val mContext: Context = context.getApplicationContext()
    private val mConfig: BatchBackupTaskConfig = config
    private val mSingleBackupTaskExecutorFactory: SingleBackupTaskExecutorFactory = singleBackupTaskExecutorFactory

    private val mRemainingConfigs: Stack<SingleBackupTaskConfig> = Stack()

    private lateinit var mWorkerHandlerThread: HandlerThread
    private lateinit var mWorkerHandler: Handler
    private val mExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private var mListener: Listener? = null
    private var mListenerHandler: Handler? = null

    private val mIsStarted: AtomicBoolean = AtomicBoolean(false)
    private val mIsCancelled: AtomicBoolean = AtomicBoolean(false)

    init {
        mRemainingConfigs.addAll(mConfig.configs())
    }

    fun setListener(listener: Listener, listenerHandler: Handler) {
        mListener = listener
        mListenerHandler = listenerHandler
    }

    override fun requestCancellation() {
        mIsCancelled.set(true)
    }

    fun execute() {
        if (mIsStarted.getAndSet(true))
            throw IllegalStateException("Unable to perform this action after execute has been called")

        mWorkerHandlerThread = HandlerThread("BatchBackupTaskExecutor.Worker")
        mWorkerHandlerThread.start()
        mWorkerHandler = Handler(mWorkerHandlerThread.getLooper())

        notifyStarted()
        mWorkerHandler.post(this::nextTask)
    }

    private fun nextTask() {
        if (mIsCancelled.get()) {
            notifyCancelled(ArrayList<SingleBackupTaskConfig>(mRemainingConfigs))
            cleanup()
            return
        }

        if (mRemainingConfigs.empty()) {
            notifySucceeded()
            cleanup()
            return
        }

        val config = mRemainingConfigs.pop()

        if (config.exportMode()) {
            notifyAppBackupFailed(config, IllegalArgumentException("exportMode is true, but that's not allowed for batch backups"))
            mWorkerHandler.post { nextTask() }
            return
        }

        val taskExecutor = mSingleBackupTaskExecutorFactory.createFor(config)
        taskExecutor.setListener(object : SingleBackupTaskExecutor.Listener {
            override fun onStart() {
                notifyAppBackupStarted(config)
            }

            override fun onProgressChanged(current: Long, goal: Long) {
            }

            override fun onCancelled() {
                nextTask()
            }

            override fun onSuccess(backup: Backup?) {
                notifyAppBackedUp(config, Objects.requireNonNull<Backup>(backup))
                nextTask()
            }

            override fun onError(e: Exception) {
                notifyAppBackupFailed(config, e)
                nextTask()
            }
        }, mWorkerHandler)
        taskExecutor.execute(mExecutor)
    }

    private fun cleanup() {
        mExecutor.shutdown()
        mWorkerHandlerThread.quitSafely()
    }

    private fun notifyStarted() {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onStart() }
    }

    private fun notifyAppBackupStarted(config: SingleBackupTaskConfig) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onAppBackupStarted(config) }
    }

    private fun notifyAppBackedUp(config: SingleBackupTaskConfig, backup: Backup) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onAppBackedUp(config, backup) }
    }

    private fun notifyAppBackupFailed(config: SingleBackupTaskConfig, e: Exception) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onAppBackupFailed(config, e) }
    }

    protected fun notifyCancelled(cancelledBackups: List<SingleBackupTaskConfig>) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onCancelled(cancelledBackups) }
    }

    private fun notifySucceeded() {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onSuccess() }
    }

    protected fun notifyFailed(e: Exception, remainingBackups: List<SingleBackupTaskConfig>) {
        val listener = mListener
        if (listener != null)
            mListenerHandler?.post { listener.onError(e, remainingBackups) }
    }

    interface Listener {

        fun onStart()

        fun onAppBackupStarted(config: SingleBackupTaskConfig)

        fun onAppBackedUp(config: SingleBackupTaskConfig, backup: Backup)

        fun onAppBackupFailed(config: SingleBackupTaskConfig, e: Exception)

        fun onCancelled(cancelledBackups: List<SingleBackupTaskConfig>)

        fun onSuccess()

        fun onError(e: Exception, remainingBackups: List<SingleBackupTaskConfig>)

    }

    interface SingleBackupTaskExecutorFactory {

        fun createFor(config: SingleBackupTaskConfig): SingleBackupTaskExecutor

    }
}
