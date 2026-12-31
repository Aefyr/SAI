package com.aefyr.sai.backup2.impl

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.Log

import androidx.annotation.MainThread
import androidx.annotation.Nullable
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.BackupStorage
import com.aefyr.sai.backup2.backuptask.config.BackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.NotificationHelper
import com.aefyr.sai.utils.Utils

import java.util.HashMap
import java.util.Objects
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

//TODO make this prettier
class BackupService2 : Service(), BackupStorage.BackupProgressListener {
    private lateinit var mNotificationHelper: NotificationHelper

    private val mTasks: MutableMap<String, BackupTaskInfo> = ConcurrentHashMap()
    private val mBatchTasks: MutableMap<String, BatchBackupTaskInfo> = ConcurrentHashMap()

    private val mHandler: Handler = Handler(Looper.getMainLooper())

    private lateinit var mProgressHandlerThread: HandlerThread
    private lateinit var mProgressHandler: Handler

    private lateinit var mBackupManager: BackupManager

    private val mStorageDependencies: MutableMap<String, AtomicInteger> = HashMap()

    override fun onCreate() {
        super.onCreate()
        mProgressHandlerThread = HandlerThread("BackupService2.Progress")
        mProgressHandlerThread.start()
        mProgressHandler = Handler(mProgressHandlerThread.getLooper())

        mBackupManager = DefaultBackupManager.getInstance(getApplicationContext())
        prepareNotificationsStuff()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        val serviceIntent = intent ?: throw NullPointerException()
        when (Objects.requireNonNull(serviceIntent.getAction())) {
            ACTION_ENQUEUE_BACKUP -> {
                val storageId = serviceIntent.getStringExtra(EXTRA_STORAGE_ID)!!
                val taskToken = serviceIntent.getStringExtra(EXTRA_TASK_TOKEN)!!
                enqueue(storageId, taskToken)
            }
            ACTION_CANCEL_BACKUP -> {
                val storageId = serviceIntent.getStringExtra(EXTRA_STORAGE_ID)!!
                val taskToken = serviceIntent.getStringExtra(EXTRA_TASK_TOKEN)!!
                cancelBackup(storageId, taskToken)
            }
        }


        return Service.START_NOT_STICKY
    }

    @Nullable
    override fun onBind(intent: Intent): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        clearStorageDependencies()
        mProgressHandlerThread.quitSafely()
    }

    @MainThread
    private fun cancelBackup(storageId: String, taskToken: String) {
        mBackupManager.getBackupStorageProvider(storageId).getStorage().cancelBackupTask(taskToken)
    }

    @MainThread
    private fun enqueue(storageId: String, taskToken: String) {

        val storage = mBackupManager.getBackupStorageProvider(storageId).getStorage()

        val config: BackupTaskConfig = storage.getTaskConfig(taskToken) ?: return

        if (config is SingleBackupTaskConfig) {
            val taskConfig = config
            mTasks.put(taskToken, BackupTaskInfo(config.getBackupStorageId(), taskConfig.packageMeta(), taskToken, taskToken))
        } else if (config is BatchBackupTaskConfig) {
            mBatchTasks.put(taskToken, BatchBackupTaskInfo(config.getBackupStorageId(), taskToken, taskToken))
        } else {
            Log.w(TAG, String.format("Got unsupported task config class - %s, task token - %s, ignoring", config.javaClass.canonicalName, taskToken))
        }

        addStorageDependency(storageId)
        updateStatus()
        storage.startBackupTask(taskToken)
    }

    @MainThread
    private fun taskFinished(taskTag: String) {
        val backupTaskInfo = mTasks.remove(taskTag)
        if (backupTaskInfo != null) {
            removeStorageDependency(backupTaskInfo.storageId)
        }

        val batchBackupTaskInfo = mBatchTasks.remove(taskTag)
        if (batchBackupTaskInfo != null) {
            removeStorageDependency(batchBackupTaskInfo.storageId)
        }

        updateStatus()
    }

    @MainThread
    private fun updateStatus() {
        if (mTasks.isEmpty() && mBatchTasks.isEmpty()) {
            die()
        } else {
            startForeground(NOTIFICATION_ID, buildStatusNotification())
        }
    }

    private fun die() {
        stopForeground(true)
        stopSelf()
    }

    @MainThread
    private fun addStorageDependency(storageId: String) {
        var dependenciesCount = mStorageDependencies.get(storageId)
        if (dependenciesCount == null) {
            dependenciesCount = AtomicInteger(0)
            mStorageDependencies.put(storageId, dependenciesCount)
        }

        if (dependenciesCount.incrementAndGet() == 1) {
            mBackupManager.getBackupStorageProvider(storageId).getStorage().addBackupProgressListener(this, mProgressHandler)
        }
    }

    @MainThread
    private fun removeStorageDependency(storageId: String) {
        val dependenciesCount = mStorageDependencies.get(storageId)
        if (dependenciesCount == null)
            return

        if (dependenciesCount.decrementAndGet() == 0) {
            mStorageDependencies.remove(storageId)
            mBackupManager.getBackupStorageProvider(storageId).getStorage().removeBackupProgressListener(this)
        }
    }

    @MainThread
    private fun clearStorageDependencies() {
        for (storageId in mStorageDependencies.keys) {
            mBackupManager.getBackupStorageProvider(storageId).getStorage().removeBackupProgressListener(this)
        }

        mStorageDependencies.clear()
    }

    private fun prepareNotificationsStuff() {
        val notificationManager = NotificationManagerCompat.from(this)
        mNotificationHelper = NotificationHelper.getInstance(this)

        if (Utils.apiIsAtLeast(Build.VERSION_CODES.O)) {
            notificationManager.createNotificationChannel(NotificationChannel(NOTIFICATION_CHANNEL_ID, getString(R.string.backup_backup), NotificationManager.IMPORTANCE_DEFAULT))
        }

        startForeground(NOTIFICATION_ID, buildStatusNotification())
    }

    private fun buildStatusNotification(): Notification {
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_backup)
            .setContentTitle(getString(R.string.backup_backup))
            .setContentText(getString(R.string.backup_backup_export_in_progress_2, mTasks.size + mBatchTasks.size))
            .build()
    }

    private fun publishProgress(taskInfo: BackupTaskInfo, current: Int, goal: Int) {
        if (System.currentTimeMillis() - taskInfo.lastProgressUpdate < PROGRESS_NOTIFICATION_UPDATE_CD)
            return

        taskInfo.lastProgressUpdate = System.currentTimeMillis()

        var cancelTaskPendingIntent: PendingIntent? = taskInfo.cachedCancelPendingIntent
        if (cancelTaskPendingIntent == null) {
            val cancelTaskIntent = Intent(this, BackupService2::class.java)
            cancelTaskIntent.setData(Uri.Builder().scheme("cancel").path(taskInfo.taskToken).build())
            cancelTaskIntent.setAction(ACTION_CANCEL_BACKUP)
            cancelTaskIntent.putExtra(EXTRA_STORAGE_ID, taskInfo.storageId)
            cancelTaskIntent.putExtra(EXTRA_TASK_TOKEN, taskInfo.taskToken)

            cancelTaskPendingIntent = PendingIntent.getService(this, 0, cancelTaskIntent, PendingIntent.FLAG_UPDATE_CURRENT)
            taskInfo.cachedCancelPendingIntent = cancelTaskPendingIntent
        }

        val notification = NotificationCompat.Builder(this@BackupService2, NOTIFICATION_CHANNEL_ID)
            .setOnlyAlertOnce(true)
            .setWhen(taskInfo.creationTime)
            .setOngoing(true)
            .setSmallIcon(R.drawable.ic_backup)
            .setContentTitle(getString(R.string.backup_backup))
            .setProgress(goal, current, false)
            .setContentText(getString(R.string.backup_backup_in_progress, taskInfo.packageMeta.label))
            .addAction(NotificationCompat.Action(null, getString(R.string.cancel), cancelTaskPendingIntent))
            .build()

        mNotificationHelper.notify(taskInfo.notificationTag, 0, notification, taskInfo.firstProgressNotificationFired)
        taskInfo.firstProgressNotificationFired = true
    }

    private fun notifyBackupCancelled(taskInfo: BackupTaskInfo) {
        taskInfo.cachedCancelPendingIntent?.cancel()

        mNotificationHelper.cancel(taskInfo.notificationTag, 0)
    }

    private fun notifyBackupCompleted(taskInfo: BackupTaskInfo, successfully: Boolean) {
        taskInfo.cachedCancelPendingIntent?.cancel()

        val builder = NotificationCompat.Builder(this@BackupService2, NOTIFICATION_CHANNEL_ID)
            .setWhen(System.currentTimeMillis())
            .setOnlyAlertOnce(false)
            .setOngoing(false)
            .setSmallIcon(R.drawable.ic_backup)
            .setContentTitle(getString(R.string.backup_backup))

        if (successfully) {
            builder.setContentText(getString(R.string.backup_backup_success, taskInfo.packageMeta.label))
        } else {
            builder.setContentText(getString(R.string.backup_backup_failed, taskInfo.packageMeta.label))
        }

        mNotificationHelper.notify(taskInfo.notificationTag, 0, builder.build(), false)
    }

    override fun onBackupTaskStatusChanged(storageId: String, status: BackupStorage.BackupTaskStatus) {
        when (status.state()) {
            BackupStorage.BackupTaskState.CREATED,
            BackupStorage.BackupTaskState.QUEUED -> {
            }
            BackupStorage.BackupTaskState.IN_PROGRESS -> {
                val progress = (status.currentProgress().toFloat() / (status.progressGoal().toFloat() / 100f)).toInt()
                publishProgress(mTasks.get(status.token())!!, progress, 100)
            }
            BackupStorage.BackupTaskState.CANCELLED -> {
                notifyBackupCancelled(mTasks.get(status.token())!!)
                mHandler.post { taskFinished(status.token()) }
            }
            BackupStorage.BackupTaskState.SUCCEEDED -> {
                notifyBackupCompleted(mTasks.get(status.token())!!, true)
                mHandler.post { taskFinished(status.token()) }
            }
            BackupStorage.BackupTaskState.FAILED -> {
                notifyBackupCompleted(mTasks.get(status.token())!!, false)
                mHandler.post { taskFinished(status.token()) }
            }
        }
    }

    private fun publishBatchProgress(taskInfo: BatchBackupTaskInfo, current: Int, goal: Int, currentBackupConfig: SingleBackupTaskConfig) {
        if (System.currentTimeMillis() - taskInfo.lastProgressUpdate < PROGRESS_NOTIFICATION_UPDATE_CD)
            return

        taskInfo.lastProgressUpdate = System.currentTimeMillis()

        var cancelTaskPendingIntent: PendingIntent? = taskInfo.cachedCancelPendingIntent
        if (cancelTaskPendingIntent == null) {
            val cancelTaskIntent = Intent(this, BackupService2::class.java)
            cancelTaskIntent.setData(Uri.Builder().scheme("cancel").path(taskInfo.taskToken).build())
            cancelTaskIntent.setAction(ACTION_CANCEL_BACKUP)
            cancelTaskIntent.putExtra(EXTRA_STORAGE_ID, taskInfo.storageId)
            cancelTaskIntent.putExtra(EXTRA_TASK_TOKEN, taskInfo.taskToken)

            cancelTaskPendingIntent = PendingIntent.getService(this, 0, cancelTaskIntent, PendingIntent.FLAG_UPDATE_CURRENT)
            taskInfo.cachedCancelPendingIntent = cancelTaskPendingIntent
        }

        val notification = NotificationCompat.Builder(this@BackupService2, NOTIFICATION_CHANNEL_ID)
            .setOnlyAlertOnce(true)
            .setWhen(taskInfo.creationTime)
            .setOngoing(true)
            .setSmallIcon(R.drawable.ic_backup)
            .setContentTitle(getString(R.string.backup_batch_backup))
            .setProgress(goal, current, false)
            .setContentText(getString(R.string.backup_backup_in_progress, currentBackupConfig.packageMeta().label))
            .addAction(NotificationCompat.Action(null, getString(R.string.cancel), cancelTaskPendingIntent))
            .build()

        mNotificationHelper.notify(taskInfo.notificationTag, 0, notification, taskInfo.firstProgressNotificationFired)
        taskInfo.firstProgressNotificationFired = true
    }

    private fun notifyBatchBackupCompleted(taskInfo: BatchBackupTaskInfo, status: BackupStorage.BatchBackupTaskStatus) {
        taskInfo.cachedCancelPendingIntent?.cancel()

        val builder = NotificationCompat.Builder(this@BackupService2, NOTIFICATION_CHANNEL_ID)
            .setWhen(System.currentTimeMillis())
            .setOnlyAlertOnce(false)
            .setOngoing(false)
            .setSmallIcon(R.drawable.ic_backup)
            .setContentTitle(getString(R.string.backup_batch_backup_completed))
            .setStyle(NotificationCompat.BigTextStyle())

        val resultSb = StringBuilder()
        if (!status.succeededBackups().isEmpty()) {
            appendWithNewLine(resultSb, getString(R.string.backup_batch_backup_result_succeeded, status.succeededBackups().size))
        }

        if (!status.failedBackups().isEmpty()) {
            appendWithNewLine(resultSb, getString(R.string.backup_batch_backup_result_failed, status.failedBackups().size))
        }

        if ((status.state() == BackupStorage.BackupTaskState.CANCELLED || status.state() == BackupStorage.BackupTaskState.FAILED) && !status.cancelledBackups().isEmpty()) {
            appendWithNewLine(resultSb, getString(R.string.backup_batch_backup_result_cancelled, status.cancelledBackups().size))
        }

        builder.setContentText(resultSb.toString())

        mNotificationHelper.notify(taskInfo.notificationTag, 0, builder.build(), false)
    }

    private fun appendWithNewLine(sb: StringBuilder, text: CharSequence) {
        if (sb.length > 0)
            sb.append("\n")

        sb.append(text)
    }

    override fun onBatchBackupTaskStatusChanged(storageId: String, status: BackupStorage.BatchBackupTaskStatus) {
        when (status.state()) {
            BackupStorage.BackupTaskState.CREATED,
            BackupStorage.BackupTaskState.QUEUED -> {
            }
            BackupStorage.BackupTaskState.IN_PROGRESS -> {
                publishBatchProgress(mBatchTasks.get(status.token())!!, status.completedBackupsCount(), status.totalBackupsCount(), status.currentConfig())
            }
            BackupStorage.BackupTaskState.CANCELLED,
            BackupStorage.BackupTaskState.SUCCEEDED,
            BackupStorage.BackupTaskState.FAILED -> {
                notifyBatchBackupCompleted(mBatchTasks.get(status.token())!!, status)
                mHandler.post { taskFinished(status.token()) }
            }
        }
    }

    private class BackupTaskInfo(
        var storageId: String,
        var packageMeta: PackageMeta,
        var taskToken: String,
        var notificationTag: String
    ) {
        var lastProgressUpdate: Long = 0
        var creationTime: Long = System.currentTimeMillis()
        var cachedCancelPendingIntent: PendingIntent? = null
        var firstProgressNotificationFired: Boolean = false
    }

    private class BatchBackupTaskInfo(
        var storageId: String,
        var taskToken: String,
        var notificationTag: String
    ) {
        var lastProgressUpdate: Long = 0
        var creationTime: Long = System.currentTimeMillis()
        var cachedCancelPendingIntent: PendingIntent? = null
        var firstProgressNotificationFired: Boolean = false
    }

    companion object {
        private const val TAG = "BackupService"
        private const val NOTIFICATION_ID = 322
        private const val NOTIFICATION_CHANNEL_ID = "backup_service"
        private const val PROGRESS_NOTIFICATION_UPDATE_CD = 500

        const val ACTION_ENQUEUE_BACKUP = BuildConfig.APPLICATION_ID + ".action.BackupService2.ENQUEUE_BACKUP"

        const val ACTION_CANCEL_BACKUP = BuildConfig.APPLICATION_ID + ".action.BackupService2.CANCEL_BACKUP"
        const val EXTRA_STORAGE_ID = "storage_id"
        const val EXTRA_TASK_TOKEN = "task_token"

        const val NOTIFICATION_GROUP_BACKUP_ONGOING = BuildConfig.APPLICATION_ID + ".notification_group.BACKUP_ONGOING"
        const val NOTIFICATION_GROUP_BACKUP_DONE = BuildConfig.APPLICATION_ID + ".notification_group.BACKUP_DONE"

        @JvmStatic
        fun enqueueBackup(c: Context, storageId: String, taskToken: String) {
            val intent = Intent(c, BackupService2::class.java)
            intent.setAction(ACTION_ENQUEUE_BACKUP)
            intent.putExtra(EXTRA_STORAGE_ID, storageId)
            intent.putExtra(EXTRA_TASK_TOKEN, taskToken)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                c.startForegroundService(intent)
            } else {
                c.startService(intent)
            }
        }
    }
}
