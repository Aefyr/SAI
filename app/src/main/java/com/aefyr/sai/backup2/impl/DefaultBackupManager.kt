package com.aefyr.sai.backup2.impl

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log

import androidx.annotation.WorkerThread
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.backup2.BackupAppDetails
import com.aefyr.sai.backup2.BackupIndex
import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.BackupStatus
import com.aefyr.sai.backup2.BackupStorage
import com.aefyr.sai.backup2.BackupStorageProvider
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.impl.db.DaoBackedBackupIndex
import com.aefyr.sai.backup2.impl.local.LocalBackupStorageProvider
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.impl.FlexSaiPackageInstaller
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Stopwatch
import com.aefyr.sai.utils.Utils

import java.io.InputStream
import java.util.Collections
import java.util.Objects
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class DefaultBackupManager private constructor(context: Context) : BackupManager, BackupStorage.Observer, BackupIndex.BackupIconProvider {
    private val mContext: Context = context.getApplicationContext()
    private val mStorageProvider: BackupStorageProvider = LocalBackupStorageProvider.getInstance(mContext)
    private val mStorage: BackupStorage = mStorageProvider.getStorage()
    private val mIndex: BackupIndex = DaoBackedBackupIndex.getInstance(mContext)
    private val mPrefsHelper: PreferencesHelper = PreferencesHelper.getInstance(mContext)
    private val mInstaller: FlexSaiPackageInstaller = FlexSaiPackageInstaller.getInstance(mContext)

    private lateinit var mInstalledApps: MutableMap<String, PackageMeta>
    private val mInstalledAppsLiveData: MutableLiveData<List<PackageMeta>> = MutableLiveData(Collections.emptyList<PackageMeta>())
    private val mWorkerHandler: Handler

    private lateinit var mApps: MutableMap<String, BackupApp>
    private val mAppsLiveData: MutableLiveData<List<BackupApp>> = MutableLiveData(Collections.emptyList<BackupApp>())

    private val mIndexingStatus: MutableLiveData<BackupManager.IndexingStatus> = MutableLiveData(BackupManager.IndexingStatus())

    private val mAppsObservers: MutableSet<AppsObserver> = HashSet()

    private val mMiscExecutor: ExecutorService = Executors.newCachedThreadPool()

    init {
        val workerThread = HandlerThread("DefaultBackupManager Worker Thread")
        workerThread.start()
        mWorkerHandler = Handler(workerThread.getLooper())

        mStorage.addObserver(this, mWorkerHandler)

        val packagesStuffIntentFilter = IntentFilter(Intent.ACTION_PACKAGE_ADDED)
        packagesStuffIntentFilter.addAction(Intent.ACTION_PACKAGE_CHANGED)
        packagesStuffIntentFilter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        packagesStuffIntentFilter.addDataScheme("package")
        mContext.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                updateAppInAppList(Objects.requireNonNull(intent.getData())!!.getSchemeSpecificPart())
            }
        }, packagesStuffIntentFilter, null, mWorkerHandler)

        mWorkerHandler.post { fetchPackages() }

        if (!mPrefsHelper.isInitialIndexingDone()) {
            mWorkerHandler.post { scanBackups() }
        }

        sInstance = this
    }

    override fun getInstalledPackages(): LiveData<List<PackageMeta>> {
        return mInstalledAppsLiveData
    }

    override fun getApps(): LiveData<List<BackupApp>> {
        return mAppsLiveData
    }

    override fun enqueueBackup(config: SingleBackupTaskConfig) {
        val storage = getBackupStorageProvider(config.getBackupStorageId()).getStorage()
        BackupService2.enqueueBackup(mContext, storage.getStorageId(), storage.createBackupTask(config))
    }

    override fun enqueueBackup(config: BatchBackupTaskConfig) {
        val storage = getBackupStorageProvider(config.getBackupStorageId()).getStorage()
        BackupService2.enqueueBackup(mContext, storage.getStorageId(), storage.createBatchBackupTask(config))
    }

    override fun reindex() {
        mPrefsHelper.setInitialIndexingDone(false)
        mWorkerHandler.post { scanBackups() }
    }

    override fun getIndexingStatus(): LiveData<BackupManager.IndexingStatus> {
        return mIndexingStatus
    }

    override fun getAppDetails(pkg: String): LiveData<BackupAppDetails> {
        return LiveAppDetails(pkg)
    }

    override fun deleteBackup(backupUri: Uri, callback: BackupManager.BackupDeletionCallback?, callbackHandler: Handler?) {
        mMiscExecutor.execute {
            try {
                mStorage.deleteBackup(backupUri)

                if (callback != null && callbackHandler != null)
                    callbackHandler.post { callback.onBackupDeleted(backupUri) }

            } catch (e: Exception) {
                Log.w(TAG, "Unable to delete backup", e)

                if (callback != null && callbackHandler != null)
                    callbackHandler.post { callback.onFailedToDeleteBackup(backupUri, e) }
            }
        }
    }

    override fun restoreBackup(backupUri: Uri) {
        mMiscExecutor.execute {
            val apkSource: ApkSource = mStorage.createApkSource(backupUri)
            mInstaller.enqueueSession(mInstaller.createSessionOnInstaller(mPrefsHelper.getInstaller(), SaiPiSessionParams(apkSource)))
        }
    }

    override fun getBackupStorageProviders(): List<BackupStorageProvider> {
        return Collections.singletonList(mStorageProvider)
    }

    override fun getBackupStorageProvider(storageId: String): BackupStorageProvider {
        if (mStorageProvider.getId() == storageId)
            return mStorageProvider

        throw IllegalArgumentException("Unknown storage provider")
    }

    override fun getDefaultBackupStorageProvider(): BackupStorageProvider {
        return mStorageProvider
    }

    @WorkerThread
    private fun getInstalledApp(pkg: String): PackageMeta? {
        enforceWorkerThread()
        return mInstalledApps.get(pkg)
    }

    @WorkerThread
    private fun getApp(pkg: String): BackupApp? {
        enforceWorkerThread()
        return mApps.get(pkg)
    }

    private fun addAppsObserver(observer: AppsObserver) {
        synchronized(mAppsObservers) {
            mAppsObservers.add(observer)
        }
    }

    private fun removeAppsObserver(observer: AppsObserver) {
        synchronized(mAppsObservers) {
            mAppsObservers.remove(observer)
        }
    }

    private fun notifyInstalledAppInvalidated(pkg: String) {
        synchronized(mAppsObservers) {
            for (observer in mAppsObservers)
                observer.onInstalledAppInvalidated(pkg)
        }
    }

    private fun notifyAppInvalidated(pkg: String) {
        synchronized(mAppsObservers) {
            for (observer in mAppsObservers)
                observer.onAppInvalidated(pkg)
        }
    }

    @WorkerThread
    private fun fetchPackages() {
        enforceWorkerThread()

        val start = System.currentTimeMillis()

        val pm = mContext.getPackageManager()
        val packageInfos = pm.getInstalledPackages(0)

        val packages = HashMap<String, PackageMeta>()
        for (packageInfo in packageInfos) {
            val applicationInfo = packageInfo.applicationInfo!!
            val splitPublicSourceDirs = applicationInfo.splitPublicSourceDirs

            val packageMeta = PackageMeta.Builder(applicationInfo.packageName)
                .setLabel(applicationInfo.loadLabel(pm).toString())
                .setHasSplits(splitPublicSourceDirs != null && splitPublicSourceDirs.size > 0)
                .setIsSystemApp((applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
                .setVersionCode(if (Utils.apiIsAtLeast(Build.VERSION_CODES.P)) packageInfo.getLongVersionCode() else packageInfo.versionCode.toLong())
                .setVersionName(packageInfo.versionName)
                .setIcon(applicationInfo.icon)
                .setInstallTime(packageInfo.firstInstallTime)
                .setUpdateTime(packageInfo.lastUpdateTime)
                .build()

            packages.put(packageMeta.packageName!!, packageMeta)
        }

        Log.d(TAG, String.format("Loaded packages in %d ms", (System.currentTimeMillis() - start)))

        mInstalledApps = packages
        mInstalledAppsLiveData.postValue(ArrayList(mInstalledApps.values))

        rebuildAppList()
    }

    @WorkerThread
    private fun scanBackups() {
        enforceWorkerThread()

        if (!mStorageProvider.isSetup()) {
            Log.w(TAG, "Storage provider is not configured, cancelling indexing")
            return
        }

        mIndexingStatus.postValue(BackupManager.IndexingStatus(0, 1))
        try {
            val sw = Stopwatch()
            Log.i(TAG, "Indexing backup storage...")

            val backups = ArrayList<Backup>()

            val backupFileUris = mStorage.listBackupFiles()
            for (i in 0 until backupFileUris.size) {
                val backupFileUri = backupFileUris.get(i)
                val fileHash = mStorage.getBackupFileHash(backupFileUri)

                Log.i(TAG, String.format("Indexing %s@%s", backupFileUri, fileHash))

                try {
                    val backup = mStorage.getBackupByUri(backupFileUri)
                    backups.add(backup)
                    Log.i(TAG, String.format("Indexed %s@%s", backupFileUri, fileHash))
                } catch (e: Exception) {
                    Log.w(TAG, String.format("Unable to get meta for %s@%s, skipping", backupFileUri, fileHash), e)
                }

                mIndexingStatus.postValue(BackupManager.IndexingStatus(i + 1, backupFileUris.size))
            }

            try {
                mIndex.rewrite(backups, this)
                Log.i(TAG, "Index rewritten")
            } catch (e: Exception) {
                Log.w(TAG, "Unable to rewrite index", e)
                throw e
            }

            mPrefsHelper.setInitialIndexingDone(true)
            Log.i(TAG, String.format("Backup storage indexed in %d ms.", sw.millisSinceStart()))
        } catch (e: Exception) {
            //TODO handle this
            throw RuntimeException(e)
        }

        mIndexingStatus.postValue(BackupManager.IndexingStatus())
        rebuildAppList()
    }

    @WorkerThread
    private fun rebuildAppList() {
        enforceWorkerThread()

        val sw = Stopwatch()

        val backupApps = HashMap<String, BackupApp>()

        for (packageMeta in mInstalledApps.values) {

            val backup = mIndex.getLatestBackupForPackage(packageMeta.packageName!!)
            if (backup != null) {
                backupApps.put(packageMeta.packageName!!, BackupAppImpl(packageMeta, true, BackupStatus.fromInstalledAppAndBackupVersions(packageMeta.versionCode, backup.versionCode())))
            } else {
                backupApps.put(packageMeta.packageName!!, BackupAppImpl(packageMeta, true, BackupStatus.NO_BACKUP))
            }
        }

        for (pkg in mIndex.getAllPackages()) {
            if (mInstalledApps.containsKey(pkg))
                continue

            val backup = mIndex.getLatestBackupForPackage(pkg)
            if (backup == null)
                continue

            backupApps.put(pkg, BackupAppImpl(backup.toPackageMeta(), false, BackupStatus.APP_NOT_INSTALLED))
        }

        mApps = backupApps
        mAppsLiveData.postValue(ArrayList(backupApps.values))

        Log.i(TAG, String.format("Invalidated list in %d ms.", sw.millisSinceStart()))
    }

    @WorkerThread
    private fun updateAppInAppList(pkg: String) {
        enforceWorkerThread()

        val packageMeta = PackageMeta.forPackage(mContext, pkg)
        if (packageMeta != null) {
            mInstalledApps.put(pkg, packageMeta)
        } else {
            mInstalledApps.remove(pkg)
        }
        notifyInstalledAppInvalidated(pkg)

        if (packageMeta != null) {
            val backup = mIndex.getLatestBackupForPackage(packageMeta.packageName!!)
            if (backup != null) {
                mApps.put(packageMeta.packageName!!, BackupAppImpl(packageMeta, true, BackupStatus.fromInstalledAppAndBackupVersions(packageMeta.versionCode, backup.versionCode())))
            } else {
                mApps.put(packageMeta.packageName!!, BackupAppImpl(packageMeta, true, BackupStatus.NO_BACKUP))
            }

            mAppsLiveData.postValue(ArrayList(mApps.values))
            notifyAppInvalidated(pkg)
        } else {
            val backup = mIndex.getLatestBackupForPackage(pkg)
            if (backup != null) {
                mApps.put(pkg, BackupAppImpl(backup.toPackageMeta(), false, BackupStatus.APP_NOT_INSTALLED))
            } else {
                mApps.remove(pkg)
            }

            mAppsLiveData.postValue(ArrayList(mApps.values))
            notifyAppInvalidated(pkg)
        }
    }

    private fun enforceWorkerThread() {
        if (Looper.myLooper() != mWorkerHandler.getLooper())
            throw RuntimeException("This method must be invoked on mWorkerHandler")
    }

    override fun onBackupAdded(storageId: String, backup: Backup) {
        val sw = Stopwatch()

        try {
            mIndex.addEntry(backup, this)
            updateAppInAppList(backup.pkg())
        } catch (e: Exception) {
            Log.e(TAG, "Unable to add backup to index, scheduling rescan", e)
            reindex()
        }

        Log.i(TAG, String.format("onBackupAdded handled in %d ms.", sw.millisSinceStart()))
    }

    override fun onBackupRemoved(storageId: String, backupUri: Uri) {
        val sw = Stopwatch()

        val backup = mIndex.deleteEntryByUri(backupUri)
        if (backup == null) {
            Log.w(TAG, String.format("Meta from deleteEntryByUri for uri %s in storage %s is null", backupUri.toString(), storageId))
            return
        }
        updateAppInAppList(backup.pkg())

        Log.i(TAG, String.format("onBackupRemoved handled in %d ms.", sw.millisSinceStart()))
    }

    override fun onStorageUpdated(storageId: String) {
        mPrefsHelper.setInitialIndexingDone(false)
        scanBackups()
    }

    override fun getIconInputStream(backup: Backup): InputStream {
        return mStorage.getBackupIcon(backup.iconUri())
    }

    private class BackupAppImpl(
        private val mPackageMeta: PackageMeta,
        private val mIsInstalled: Boolean,
        private val mBackupStatus: BackupStatus
    ) : BackupApp {

        override fun packageMeta(): PackageMeta {
            return mPackageMeta
        }

        override fun isInstalled(): Boolean {
            return mIsInstalled
        }

        override fun backupStatus(): BackupStatus {
            return mBackupStatus
        }
    }

    /**
     * Observers are called on [mWorkerHandler]
     */
    interface AppsObserver {

        fun onInstalledAppInvalidated(pkg: String)

        fun onAppInvalidated(pkg: String)

    }

    private class BackupAppDetailsImpl(
        private val mState: BackupAppDetails.State,
        private val mApp: BackupApp?,
        private val mBackups: List<Backup>?
    ) : BackupAppDetails {

        override fun state(): BackupAppDetails.State {
            return mState
        }

        override fun app(): BackupApp {
            return mApp!!
        }

        override fun backups(): List<Backup> {
            return mBackups!!
        }
    }

    private inner class LiveAppDetails(pkg: String) : LiveData<BackupAppDetails>(), Observer<List<Backup>>, AppsObserver {

        private var mPkg: String = pkg
        private var mMetasLiveData: LiveData<List<Backup>>? = null

        init {
            setValue(BackupAppDetailsImpl(BackupAppDetails.State.LOADING, null, null))
        }

        override fun onActive() {
            if (mMetasLiveData == null)
                mMetasLiveData = mIndex.getAllBackupsForPackageLiveData(mPkg)

            addAppsObserver(this)
            mMetasLiveData!!.observeForever(this)
        }

        override fun onInactive() {
            mMetasLiveData?.removeObserver(this)
            removeAppsObserver(this)

            if (!hasActiveObservers()) {
                mMetasLiveData = null
            }
        }

        override fun onChanged(backupFileMetas: List<Backup>) {
            invalidate()
        }

        override fun onInstalledAppInvalidated(pkg: String) {

        }

        override fun onAppInvalidated(pkg: String) {
            if (pkg == mPkg)
                invalidate()
        }

        private fun invalidate() {
            mWorkerHandler.post {
                val app = getApp(mPkg)
                if (app != null) {
                    postValue(BackupAppDetailsImpl(BackupAppDetails.State.READY, getApp(mPkg), mIndex.getAllBackupsForPackage(mPkg)))
                } else {
                    postValue(BackupAppDetailsImpl(BackupAppDetails.State.ERROR, null, null))
                }
            }
        }
    }

    companion object {
        private const val TAG = "DefaultBackupManager"

        private var sInstance: DefaultBackupManager? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultBackupManager {
            synchronized(DefaultBackupManager::class.java) {
                return sInstance ?: DefaultBackupManager(context)
            }
        }
    }
}
