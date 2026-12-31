package com.aefyr.sai.backup2

import android.net.Uri
import android.os.Handler
import com.aefyr.sai.backup2.backuptask.config.BackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.model.apksource.ApkSource
import java.io.InputStream

interface BackupStorage {

    fun getStorageId(): String

    /**
     * List backup files in this storage
     *
     * @return
     */
    fun listBackupFiles(): List<Uri>

    /**
     * Get some kind of identifier for backup file content
     *
     * @param uri
     * @return
     */
    fun getBackupFileHash(uri: Uri): String

    /**
     * Retrieve meta for given backup uri
     *
     * @param uri
     * @return
     */
    fun getBackupByUri(uri: Uri): Backup

    fun getBackupIcon(iconUri: Uri): InputStream

    /**
     * Whether this [BackupStorage] supports exporting single APK files as .apk files, without managing them as backups.
     * APK export can be requested via [SingleBackupTaskConfig.Builder.setExportMode]
     *
     * @return true if apk export is supported
     */
    // Storage capability contract; the local storage implementation supports APK export.
    @Suppress("SameReturnValue")
    fun supportsApkExport(): Boolean

    /**
     * @param config
     * @return backup task token
     */
    fun createBackupTask(config: SingleBackupTaskConfig): String

    /**
     * @param config
     * @return backup task token
     */
    fun createBatchBackupTask(config: BatchBackupTaskConfig): String

    fun startBackupTask(taskToken: String)

    fun cancelBackupTask(taskToken: String)

    /**
     * Get task config for the given task token.
     * This method is only guaranteed to return a result if a task was created but hasn't been started yet.
     * Returned object class is [SingleBackupTaskConfig] for tasks created via [createBackupTask] and [BatchBackupTaskConfig] for tasks created via [createBatchBackupTask]
     *
     * @param taskToken token of the task to retrieve config for
     * @return task config or null if token is invalid or the task has been started
     */
    fun getTaskConfig(taskToken: String): BackupTaskConfig?

    fun addBackupProgressListener(progressListener: BackupProgressListener, progressListenerHandler: Handler)

    fun removeBackupProgressListener(progressListener: BackupProgressListener)

    fun addObserver(observer: Observer, observerHandler: Handler)

    fun removeObserver(observer: Observer)

    fun deleteBackup(backupUri: Uri)

    fun createApkSource(backupUri: Uri): ApkSource

    interface Observer {

        fun onBackupAdded(storageId: String, backup: Backup)

        fun onBackupRemoved(storageId: String, backupUri: Uri)

        fun onStorageUpdated(storageId: String)
    }

    interface BackupProgressListener {

        fun onBackupTaskStatusChanged(storageId: String, status: BackupTaskStatus)

        fun onBatchBackupTaskStatusChanged(storageId: String, status: BatchBackupTaskStatus)
    }

    enum class BackupTaskState {
        CREATED, QUEUED, IN_PROGRESS, CANCELLED, SUCCEEDED, FAILED
    }

    class BackupTaskStatus private constructor(
        private val mToken: String,
        private val mConfig: SingleBackupTaskConfig,
        private val mState: BackupTaskState,
        private val mCurrentProgress: Long,
        private val mGoal: Long,
        private val mBackup: Backup?,
        private val mException: Exception?
    ) {

        companion object {
            @JvmStatic
            fun created(token: String, config: SingleBackupTaskConfig): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.CREATED, 0, 0, null, null)
            }

            @JvmStatic
            fun queued(token: String, config: SingleBackupTaskConfig): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.QUEUED, 0, 0, null, null)
            }

            @JvmStatic
            fun inProgress(token: String, config: SingleBackupTaskConfig, currentProgress: Long, goal: Long): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.IN_PROGRESS, currentProgress, goal, null, null)
            }

            @JvmStatic
            fun cancelled(token: String, config: SingleBackupTaskConfig): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.CANCELLED, 0, 0, null, null)
            }

            @JvmStatic
            fun succeeded(token: String, config: SingleBackupTaskConfig, backup: Backup?): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.SUCCEEDED, 0, 0, backup, null)
            }

            @JvmStatic
            fun failed(token: String, config: SingleBackupTaskConfig, e: Exception): BackupTaskStatus {
                return BackupTaskStatus(token, config, BackupTaskState.FAILED, 0, 0, null, e)
            }
        }

        fun token(): String {
            return mToken
        }

        fun config(): SingleBackupTaskConfig {
            return mConfig
        }

        fun state(): BackupTaskState {
            return mState
        }

        fun currentProgress(): Long {
            return mCurrentProgress
        }

        fun progressGoal(): Long {
            return mGoal
        }

        /**
         * Available only in [BackupTaskState.SUCCEEDED] and if [config]'s [SingleBackupTaskConfig.exportMode] is true
         *
         * @return backup meta
         */
        fun backup(): Backup? {
            return mBackup
        }

        fun exception(): Exception? {
            return mException
        }
    }

    class BatchBackupTaskStatus private constructor(
        private val mToken: String,
        private val mState: BackupTaskState
    ) {

        private var mCurrentConfig: SingleBackupTaskConfig? = null

        private var mTotalBackupsCount: Int = 0
        private var mSucceededBackupsCount: Int = 0
        private var mFailedBackupsCount: Int = 0

        private var mSucceededBackups: Map<SingleBackupTaskConfig, Backup> = emptyMap()
        private var mFailedBackups: Map<SingleBackupTaskConfig, Exception> = emptyMap()
        private var mCancelledBackups: List<SingleBackupTaskConfig> = emptyList()

        private var mException: Exception? = null

        companion object {
            @JvmStatic
            fun created(token: String): BatchBackupTaskStatus {
                return BatchBackupTaskStatus(token, BackupTaskState.CREATED)
            }

            @JvmStatic
            fun queued(token: String): BatchBackupTaskStatus {
                return BatchBackupTaskStatus(token, BackupTaskState.QUEUED)
            }

            @JvmStatic
            fun inProgress(
                token: String,
                currentConfig: SingleBackupTaskConfig,
                totalBackupsCount: Int,
                succeededBackupsCount: Int,
                failedBackupsCount: Int
            ): BatchBackupTaskStatus {
                val status = BatchBackupTaskStatus(token, BackupTaskState.IN_PROGRESS)
                status.mCurrentConfig = currentConfig
                status.mTotalBackupsCount = totalBackupsCount
                status.mSucceededBackupsCount = succeededBackupsCount
                status.mFailedBackupsCount = failedBackupsCount

                return status
            }

            @JvmStatic
            fun cancelled(
                token: String,
                succeededBackups: Map<SingleBackupTaskConfig, Backup>,
                failedBackups: Map<SingleBackupTaskConfig, Exception>,
                cancelledBackups: List<SingleBackupTaskConfig>
            ): BatchBackupTaskStatus {
                val status = BatchBackupTaskStatus(token, BackupTaskState.CANCELLED)
                status.mSucceededBackups = succeededBackups
                status.mFailedBackups = failedBackups
                status.mCancelledBackups = cancelledBackups

                return status
            }

            @JvmStatic
            fun succeeded(
                token: String,
                succeededBackups: Map<SingleBackupTaskConfig, Backup>,
                failedBackups: Map<SingleBackupTaskConfig, Exception>
            ): BatchBackupTaskStatus {
                val status = BatchBackupTaskStatus(token, BackupTaskState.SUCCEEDED)
                status.mSucceededBackups = succeededBackups
                status.mFailedBackups = failedBackups

                return status
            }

            @JvmStatic
            fun failed(
                token: String,
                succeededBackups: Map<SingleBackupTaskConfig, Backup>,
                failedBackups: Map<SingleBackupTaskConfig, Exception>,
                remainingBackups: List<SingleBackupTaskConfig>,
                exception: Exception
            ): BatchBackupTaskStatus {
                val status = BatchBackupTaskStatus(token, BackupTaskState.FAILED)
                status.mSucceededBackups = succeededBackups
                status.mFailedBackups = failedBackups
                status.mCancelledBackups = remainingBackups
                status.mException = exception

                return status
            }
        }

        /**
         * Available in any state
         *
         * @return task token
         */
        fun token(): String {
            return mToken
        }

        /**
         * Available in any state
         *
         * @return state of this batch backup task
         */
        fun state(): BackupTaskState {
            return mState
        }

        /**
         * Available only in [BackupTaskState.IN_PROGRESS] state
         *
         * @return config for the task that is currently being executed
         */
        fun currentConfig(): SingleBackupTaskConfig {
            return mCurrentConfig!!
        }

        /**
         * Available only in [BackupTaskState.IN_PROGRESS] state
         *
         * @return total count of backup tasks in this batch backup task
         */
        fun totalBackupsCount(): Int {
            return mTotalBackupsCount
        }

        /**
         * Available only in [BackupTaskState.IN_PROGRESS] state
         *
         * @return number of backup tasks that have succeeded
         */
        fun succeededBackupsCount(): Int {
            return mSucceededBackupsCount
        }

        /**
         * Available only in [BackupTaskState.IN_PROGRESS] state
         *
         * @return number of backup tasks that have failed
         */
        fun failedBackupsCount(): Int {
            return mFailedBackupsCount
        }

        /**
         * Available only in [BackupTaskState.IN_PROGRESS] state
         *
         * @return number of completed backups (succeeded + failed backups)
         */
        fun completedBackupsCount(): Int {
            return succeededBackupsCount() + failedBackupsCount()
        }

        /**
         * Available in [BackupTaskState.CANCELLED], [BackupTaskState.SUCCEEDED] and [BackupTaskState.FAILED] states
         *
         * @return task config to backup file meta map of successful tasks
         */
        fun succeededBackups(): Map<SingleBackupTaskConfig, Backup> {
            return mSucceededBackups
        }

        /**
         * Available in [BackupTaskState.CANCELLED], [BackupTaskState.SUCCEEDED] and [BackupTaskState.FAILED] states
         *
         * @return task config to exception map of failed tasks
         */
        fun failedBackups(): Map<SingleBackupTaskConfig, Exception> {
            return mFailedBackups
        }

        /**
         * Available in [BackupTaskState.CANCELLED] and [BackupTaskState.FAILED] states
         *
         * @return list of task configs that never got executed because batch backup task was cancelled
         */
        fun cancelledBackups(): List<SingleBackupTaskConfig> {
            return mCancelledBackups
        }

        /**
         * Available only in [BackupTaskState.FAILED] state
         *
         * @return exception that caused the whole batch backup task to fail
         */
        fun exception(): Exception? {
            return mException
        }
    }
}
