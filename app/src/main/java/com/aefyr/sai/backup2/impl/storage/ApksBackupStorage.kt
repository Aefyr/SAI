package com.aefyr.sai.backup2.impl.storage

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.util.Log

import androidx.annotation.GuardedBy
import androidx.annotation.Nullable
import androidx.core.util.Pair

import com.aefyr.sai.BuildConfig
import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupComponent
import com.aefyr.sai.backup2.BackupStorage.BackupTaskStatus
import com.aefyr.sai.backup2.BackupStorage.BatchBackupTaskStatus
import com.aefyr.sai.backup2.backuptask.config.BackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.executor.BatchBackupTaskExecutor
import com.aefyr.sai.backup2.backuptask.executor.CancellableBackupTaskExecutor
import com.aefyr.sai.backup2.backuptask.executor.SingleBackupTaskExecutor
import com.aefyr.sai.backup2.impl.MutableBackup
import com.aefyr.sai.backup2.impl.components.SimpleBackupComponent
import com.aefyr.sai.backup2.impl.components.StandardComponentTypes
import com.aefyr.sai.model.backup.SaiExportedAppMeta
import com.aefyr.sai.model.backup.SaiExportedAppMeta2
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Collections
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

abstract class ApksBackupStorage protected constructor() : BaseBackupStorage() {

    private val mTaskExecutor: ExecutorService = Executors.newFixedThreadPool(4)

    @field:GuardedBy("mTasks")
    private val mTasks: MutableMap<String, SingleBackupTaskConfig> = HashMap()
    @field:GuardedBy("mTaskExecutors")
    private val mTaskExecutors: MutableMap<String, CancellableBackupTaskExecutor> = HashMap()

    @field:GuardedBy("mBatchTasks")
    private val mBatchTasks: MutableMap<String, BatchBackupTaskConfig> = HashMap()

    private val mTaskProgressHandlerThread: HandlerThread
    private val mTaskProgressHandler: Handler

    init {
        mTaskProgressHandlerThread = HandlerThread("ApksBackupStorage.TaskProgress")
        mTaskProgressHandlerThread.start()
        mTaskProgressHandler = Handler(mTaskProgressHandlerThread.getLooper())
    }

    protected abstract fun getContext(): Context

    protected abstract fun createFileForTask(config: SingleBackupTaskConfig): Uri

    protected abstract fun openFileOutputStream(uri: Uri): OutputStream

    protected abstract fun openFileInputStream(uri: Uri): InputStream

    protected abstract fun deleteFile(uri: Uri)

    protected abstract fun getFileSize(uri: Uri): Long

    override fun getBackupByUri(uri: Uri): Backup {

        var mutableBackup: MutableBackup? = null
        var cachedIconFile: File? = null
        ZipInputStream(openFileInputStream(uri)).use { zipInputStream ->
            while (true) {
                val zipEntry = zipInputStream.getNextEntry() ?: break
                if (zipEntry.getName() == SaiExportedAppMeta.META_FILE) {
                    if (mutableBackup != null)
                        continue

                    val appMeta = SaiExportedAppMeta.deserialize(IOUtils.readStreamNoClose(zipInputStream))
                    val backup = MutableBackup()
                    backup.uri = uri
                    backup.contentHash = getBackupFileHash(uri)

                    backup.pkg = appMeta.packageName()
                    backup.label = appMeta.label()
                    backup.versionCode = appMeta.versionCode()
                    backup.versionName = appMeta.versionName()
                    backup.exportTimestamp = appMeta.exportTime()
                    backup.storageId = getStorageId()
                    backup.components = Collections.singletonList<BackupComponent>(SimpleBackupComponent(StandardComponentTypes.TYPE_APK_FILES, getFileSize(uri)))
                    mutableBackup = backup
                } else if (zipEntry.getName() == SaiExportedAppMeta2.META_FILE) {
                    val appMeta = SaiExportedAppMeta2.deserialize(IOUtils.readStreamNoClose(zipInputStream))
                    val backup = MutableBackup()
                    backup.uri = uri
                    backup.contentHash = getBackupFileHash(uri)

                    backup.pkg = appMeta.packageName()
                    backup.label = appMeta.label()
                    backup.versionCode = appMeta.versionCode()
                    backup.versionName = appMeta.versionName()
                    backup.isSplitApk = appMeta.isSplitApk()
                    backup.exportTimestamp = appMeta.exportTime()
                    backup.storageId = getStorageId()


                    val backupComponents = ArrayList<BackupComponent>()
                    val components = appMeta.backupComponents()
                    if (components != null) {
                        for (backupComponent in components) {
                            backupComponents.add(SimpleBackupComponent(backupComponent.type(), backupComponent.size()))
                        }
                    }
                    backup.components = backupComponents
                    mutableBackup = backup
                } else if (zipEntry.getName() == SaiExportedAppMeta.ICON_FILE || zipEntry.getName() == SaiExportedAppMeta2.ICON_FILE) {
                    cachedIconFile = cacheBackupIcon(zipInputStream)
                }

                if (mutableBackup != null && cachedIconFile != null)
                    break
            }
        }

        val backup = mutableBackup ?: throw Exception("Meta file not found in archive")

        val iconFile = cachedIconFile
        if (iconFile != null) {
            backup.iconUri = wrapIconUri(uri, iconFile)
        } else {
            backup.iconUri = EMPTY_ICON
        }

        return backup
    }

    override fun getBackupIcon(iconUri: Uri): InputStream {
        if (iconUri == EMPTY_ICON) {
            return getContext().getAssets().open("placeholder_app_icon.png")
        }

        val cachedIconFileAndBackupUri = unwrapIconUri(iconUri)
        val cachedIconFile = cachedIconFileAndBackupUri.first
        if (cachedIconFile.exists()) {
            try {
                return FileInputStream(cachedIconFile)
            } catch (e: IOException) {
                Log.w(TAG, "Unable to open cached icon file", e)
            }
        }

        ZipInputStream(openFileInputStream(cachedIconFileAndBackupUri.second)).use { zipInputStream ->
            while (true) {
                val zipEntry = zipInputStream.getNextEntry() ?: break
                if (zipEntry.getName() == SaiExportedAppMeta.ICON_FILE || zipEntry.getName() == SaiExportedAppMeta2.ICON_FILE) {
                    return zipInputStream
                }
            }
        }

        throw IOException("Icon gone for icon uri " + iconUri.toString())
    }

    /**
     * Make icon uri from cached icon file and backup uri that can be used in [getBackupIcon]
     *
     * @param backupUri
     * @return
     */
    private fun wrapIconUri(backupUri: Uri, cachedIconFile: File): Uri {
        return Uri.Builder().scheme("absi")
            .authority(BuildConfig.APPLICATION_ID + "." + getStorageId())
            .appendQueryParameter("cached_icon", cachedIconFile.getAbsolutePath())
            .appendQueryParameter("backup", backupUri.toString())
            .build()
    }

    /**
     * Retrieve cached icon file and backup uri from an icon uri created with [wrapIconUri]
     *
     * @param iconUri
     * @return
     */
    private fun unwrapIconUri(iconUri: Uri): Pair<File, Uri> {
        if ("absi" != iconUri.getScheme() || (BuildConfig.APPLICATION_ID + "." + getStorageId()) != iconUri.getAuthority())
            throw IllegalArgumentException("Invalid icon uri - " + iconUri.toString())

        val cachedIconPath = iconUri.getQueryParameter("cached_icon")!!
        val backupUri = iconUri.getQueryParameter("backup")!!
        return Pair(File(cachedIconPath), Uri.parse(backupUri)!!)
    }

    private fun cacheBackupIcon(iconInputStream: InputStream): File {
        val cachedIconFile = Utils.createTempFileInCache(getContext(), "ApksBackupStorage.Icons", "png")
            ?: throw RuntimeException("Unable to create cached icon file")

        FileOutputStream(cachedIconFile).use { outputStream ->
            IOUtils.copyStream(iconInputStream, outputStream)
        }

        return cachedIconFile
    }

    override fun createBackupTask(config: SingleBackupTaskConfig): String {
        val token = UUID.randomUUID().toString()

        synchronized(mTasks) {
            mTasks[token] = config
            notifyBackupTaskStatusChanged(BackupTaskStatus.created(token, config))
        }

        return token
    }

    override fun createBatchBackupTask(config: BatchBackupTaskConfig): String {
        val token = UUID.randomUUID().toString()

        synchronized(mBatchTasks) {
            mBatchTasks[token] = config
            notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.created(token))
        }

        return token
    }

    override fun startBackupTask(taskToken: String) {
        val config = synchronized(mTasks) {
            mTasks.remove(taskToken)
        }
        if (config != null) {
            startSingleBackupTask(taskToken, config)
            return
        }

        val batchConfig = synchronized(mBatchTasks) {
            mBatchTasks.remove(taskToken)
        }
        if (batchConfig != null) {
            startBatchBackupTask(taskToken, batchConfig)
        }

    }

    private fun startSingleBackupTask(taskToken: String, config: SingleBackupTaskConfig) {

        if (config.exportMode() && !supportsApkExport()) {
            notifyBackupTaskStatusChanged(BackupTaskStatus.queued(taskToken, config))
            notifyBackupTaskStatusChanged(BackupTaskStatus.inProgress(taskToken, config, 0, 1))
            notifyBackupTaskStatusChanged(BackupTaskStatus.failed(taskToken, config, IllegalArgumentException("APK export is not supported by this storage")))
            return
        }

        val delegatedFile = InternalDelegatedFile(config)
        val taskExecutor = ApksSingleBackupTaskExecutor(getContext(), config, delegatedFile)
        taskExecutor.setListener(object : SingleBackupTaskExecutor.Listener {
            override fun onStart() {
                notifyBackupTaskStatusChanged(BackupTaskStatus.inProgress(taskToken, config, 0, 1))
            }

            override fun onProgressChanged(current: Long, goal: Long) {
                notifyBackupTaskStatusChanged(BackupTaskStatus.inProgress(taskToken, config, current, goal))
            }

            override fun onCancelled() {
                notifyBackupTaskStatusChanged(BackupTaskStatus.cancelled(taskToken, config))
            }

            override fun onSuccess(backup: Backup?) {
                notifyBackupTaskStatusChanged(BackupTaskStatus.succeeded(taskToken, config, backup))

                if (!config.exportMode()) {
                    notifyBackupAdded(backup!!)
                }
            }

            override fun onError(e: Exception) {
                Log.w(TAG, String.format("Unable to export %s, task token is %s", config.packageMeta().packageName, taskToken), e)
                notifyBackupTaskStatusChanged(BackupTaskStatus.failed(taskToken, config, e))
            }
        }, mTaskProgressHandler)
        synchronized(mTaskExecutors) {
            mTaskExecutors[taskToken] = taskExecutor
        }
        notifyBackupTaskStatusChanged(BackupTaskStatus.queued(taskToken, config))
        taskExecutor.execute(mTaskExecutor)
    }

    private fun startBatchBackupTask(taskToken: String, batchConfig: BatchBackupTaskConfig) {
        val taskExecutor = BatchBackupTaskExecutor(getContext(), batchConfig, InternalSingleBackupTaskExecutorFactory())
        taskExecutor.setListener(object : BatchBackupTaskExecutor.Listener {

            private val mSucceededBackups: MutableMap<SingleBackupTaskConfig, Backup> = HashMap()
            private val mFailedBackups: MutableMap<SingleBackupTaskConfig, Exception> = HashMap()

            override fun onStart() {

            }

            override fun onAppBackupStarted(config: SingleBackupTaskConfig) {
                notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.inProgress(taskToken, config, batchConfig.configs().size, mSucceededBackups.size, mFailedBackups.size))
            }

            override fun onAppBackedUp(config: SingleBackupTaskConfig, backup: Backup) {
                mSucceededBackups[config] = backup
                notifyBackupAdded(backup)
            }

            override fun onAppBackupFailed(config: SingleBackupTaskConfig, e: Exception) {
                mFailedBackups[config] = e
            }

            override fun onCancelled(cancelledBackups: List<SingleBackupTaskConfig>) {
                notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.cancelled(taskToken, mSucceededBackups, mFailedBackups, cancelledBackups))
            }

            override fun onSuccess() {
                notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.succeeded(taskToken, mSucceededBackups, mFailedBackups))
            }

            override fun onError(e: Exception, remainingBackups: List<SingleBackupTaskConfig>) {
                notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.failed(taskToken, mSucceededBackups, mFailedBackups, remainingBackups, e))
            }
        }, mTaskProgressHandler)
        synchronized(mTaskExecutors) {
            mTaskExecutors[taskToken] = taskExecutor
        }
        notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.queued(taskToken))
        taskExecutor.execute()
    }

    override fun cancelBackupTask(taskToken: String) {
        synchronized(mTasks) {
            val config = mTasks.remove(taskToken)
            if (config != null) {
                notifyBackupTaskStatusChanged(BackupTaskStatus.cancelled(taskToken, config))
                return
            }
        }

        synchronized(mBatchTasks) {
            val batchConfig = mBatchTasks.remove(taskToken)
            if (batchConfig != null) {
                notifyBatchBackupTaskStatusChanged(BatchBackupTaskStatus.cancelled(taskToken, Collections.emptyMap<SingleBackupTaskConfig, Backup>(), Collections.emptyMap<SingleBackupTaskConfig, Exception>(), batchConfig.configs()))
                return
            }
        }

        synchronized(mTaskExecutors) {
            val taskExecutor = mTaskExecutors[taskToken]
            if (taskExecutor != null)
                taskExecutor.requestCancellation()
        }
    }

    @Nullable
    override fun getTaskConfig(taskToken: String): BackupTaskConfig? {
        //TODO use a single map for both classes or something
        synchronized(mTasks) {
            val config = mTasks[taskToken]
            if (config != null)
                return config
        }

        synchronized(mBatchTasks) {
            val batchConfig = mBatchTasks[taskToken]
            if (batchConfig != null)
                return batchConfig
        }

        return null
    }

    private inner class InternalDelegatedFile(private val mConfig: SingleBackupTaskConfig) : SingleBackupTaskExecutor.DelegatedFile {

        private var mUri: Uri? = null

        override fun openOutputStream(): OutputStream {
            val uri = createFileForTask(mConfig)
            mUri = uri
            return openFileOutputStream(uri)
        }

        override fun delete() {
            val uri = mUri ?: return

            deleteFile(uri)
        }

        override fun readMeta(): Backup {
            return getBackupByUri(mUri!!)
        }
    }

    private inner class InternalSingleBackupTaskExecutorFactory : BatchBackupTaskExecutor.SingleBackupTaskExecutorFactory {

        override fun createFor(config: SingleBackupTaskConfig): SingleBackupTaskExecutor {
            return ApksSingleBackupTaskExecutor(getContext(), config, InternalDelegatedFile(config))
        }
    }

    companion object {
        private const val TAG = "ApksBackupStorage"
        private val EMPTY_ICON: Uri = Uri.Builder().scheme("no").authority("icon").build()
    }
}
