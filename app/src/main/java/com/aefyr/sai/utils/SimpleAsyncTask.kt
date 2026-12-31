package com.aefyr.sai.utils

import android.os.Handler
import android.os.Looper

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

abstract class SimpleAsyncTask<Argument, Result>(private val mArgument: Argument) {

    private val mIsCancelled: AtomicBoolean = AtomicBoolean()
    private val mIsOngoing: AtomicBoolean = AtomicBoolean()

    /**
     * If invoked on main thread, guarantees that onWorkDone and onError will never be called
     */
    fun cancel() {
        mIsCancelled.set(true)
    }

    fun isCancelled(): Boolean {
        return mIsCancelled.get()
    }

    fun isOngoing(): Boolean {
        return mIsOngoing.get()
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : SimpleAsyncTask<Argument, Result>> execute(): T {
        if (isOngoing())
            throw IllegalStateException("Unable to execute a task that is already ongoing")

        mIsOngoing.set(true)
        sExecutor.submit(Runnable {
            try {
                val result = doWork(mArgument)
                sHandler.post {
                    if (isCancelled()) {
                        mIsOngoing.set(false)
                        return@post
                    }

                    onWorkDone(result)
                    mIsOngoing.set(false)
                }
            } catch (e: Exception) {
                sHandler.post {
                    if (isCancelled()) {
                        mIsOngoing.set(false)
                        return@post
                    }

                    onError(e)
                    mIsOngoing.set(false)
                }
            }
        })

        return this as T
    }

    @Throws(Exception::class)
    protected abstract fun doWork(argument: Argument): Result

    protected abstract fun onWorkDone(result: Result)

    protected abstract fun onError(exception: Exception)

    companion object {
        private val sExecutor: ExecutorService = Executors.newCachedThreadPool()
        private val sHandler: Handler = Handler(Looper.getMainLooper())
    }
}
