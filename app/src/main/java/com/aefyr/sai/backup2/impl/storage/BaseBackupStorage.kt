package com.aefyr.sai.backup2.impl.storage

import android.net.Uri
import android.os.Handler

import androidx.core.util.Consumer

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupStorage
import com.aefyr.sai.backup2.BackupStorage.BackupProgressListener
import com.aefyr.sai.backup2.BackupStorage.BackupTaskStatus
import com.aefyr.sai.backup2.BackupStorage.BatchBackupTaskStatus
import com.aefyr.sai.backup2.BackupStorage.Observer

import java.util.concurrent.ConcurrentHashMap

abstract class BaseBackupStorage : BackupStorage {

    private val mProgressListeners: MutableMap<BackupProgressListener, ProgressListenerHandlerWrapper> = ConcurrentHashMap()
    private val mObservers: MutableMap<Observer, ObserverHandlerWrapper> = ConcurrentHashMap()


    override fun addBackupProgressListener(progressListener: BackupProgressListener, progressListenerHandler: Handler) {
        mProgressListeners[progressListener] = ProgressListenerHandlerWrapper(progressListener, progressListenerHandler)
    }

    override fun removeBackupProgressListener(progressListener: BackupProgressListener) {
        mProgressListeners.remove(progressListener)
    }

    override fun addObserver(observer: Observer, observerHandler: Handler) {
        mObservers[observer] = ObserverHandlerWrapper(observer, observerHandler)
    }

    override fun removeObserver(observer: Observer) {
        mObservers.remove(observer)
    }

    protected fun onEachProgressListener(action: Consumer<BackupProgressListener>) {
        for (listener in mProgressListeners.values)
            action.accept(listener)
    }

    protected fun notifyBackupTaskStatusChanged(status: BackupTaskStatus) {
        onEachProgressListener { it.onBackupTaskStatusChanged(getStorageId(), status) }
    }

    protected fun notifyBatchBackupTaskStatusChanged(status: BatchBackupTaskStatus) {
        onEachProgressListener { it.onBatchBackupTaskStatusChanged(getStorageId(), status) }
    }

    protected fun onEachObserver(action: Consumer<Observer>) {
        for (observer in mObservers.values)
            action.accept(observer)
    }

    protected fun notifyBackupAdded(backup: Backup) {
        onEachObserver { it.onBackupAdded(getStorageId(), backup) }
    }

    protected fun notifyBackupRemoved(backupUri: Uri) {
        onEachObserver { it.onBackupRemoved(getStorageId(), backupUri) }
    }

    protected fun notifyStorageChanged() {
        onEachObserver { it.onStorageUpdated(getStorageId()) }
    }

    private class ProgressListenerHandlerWrapper(private val mWrappedListener: BackupProgressListener, private val mHandler: Handler) : BackupProgressListener {

        override fun onBackupTaskStatusChanged(storageId: String, status: BackupTaskStatus) {
            mHandler.post { mWrappedListener.onBackupTaskStatusChanged(storageId, status) }
        }

        override fun onBatchBackupTaskStatusChanged(storageId: String, status: BatchBackupTaskStatus) {
            mHandler.post { mWrappedListener.onBatchBackupTaskStatusChanged(storageId, status) }
        }
    }

    private class ObserverHandlerWrapper(private val mWrappedObserver: Observer, private val mHandler: Handler) : Observer {

        override fun onBackupAdded(storageId: String, backup: Backup) {
            mHandler.post { mWrappedObserver.onBackupAdded(storageId, backup) }
        }

        override fun onBackupRemoved(storageId: String, backupUri: Uri) {
            mHandler.post { mWrappedObserver.onBackupRemoved(storageId, backupUri) }
        }

        override fun onStorageUpdated(storageId: String) {
            mHandler.post { mWrappedObserver.onStorageUpdated(storageId) }
        }
    }
}
