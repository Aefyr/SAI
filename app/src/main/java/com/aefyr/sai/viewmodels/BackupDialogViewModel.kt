package com.aefyr.sai.viewmodels

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer

import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.adapters.selection.SimpleKeyStorage
import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.impl.DefaultBackupManager
import com.aefyr.sai.installerx.common.Category
import com.aefyr.sai.installerx.common.ParserContext
import com.aefyr.sai.installerx.common.SplitApkSourceMeta
import com.aefyr.sai.installerx.common.SplitPart
import com.aefyr.sai.installerx.postprocessing.Postprocessor
import com.aefyr.sai.installerx.postprocessing.SortPostprocessor
import com.aefyr.sai.installerx.resolver.appmeta.installedapp.InstalledAppAppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceMetaResolutionResult
import com.aefyr.sai.installerx.resolver.meta.impl.DefaultSplitApkSourceMetaResolver
import com.aefyr.sai.installerx.resolver.meta.impl.InstalledAppApkSourceFile
import com.aefyr.sai.model.backup.SplitApkPart
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.SimpleAsyncTask

import java.io.File
import java.util.ArrayList
import java.util.Collections

class BackupDialogViewModel(application: Application) : AndroidViewModel(application), Observer<Selection<String>> {

    private val mLoadingState: MutableLiveData<LoadingState> = MutableLiveData()
    private val mParts: MutableLiveData<List<SplitApkPart>> = MutableLiveData()

    private var mBackupManager: BackupManager = DefaultBackupManager.getInstance(getApplication())

    private lateinit var mPkgMeta: PackageMeta
    private var mLoadPackageTask: LoadPackageTask? = null

    private val mKeyStorage: SimpleKeyStorage<String> = SimpleKeyStorage()
    private val mSelection: Selection<String> = Selection(mKeyStorage)

    private val mIsApkExportOptionAvailable: MutableLiveData<Boolean> = MutableLiveData(false)
    private val mIsApkExportEnabled: MutableLiveData<Boolean> = MutableLiveData(false)

    private var mPrefsHelper: PreferencesHelper = PreferencesHelper.getInstance(getApplication())

    init {

        mLoadingState.value = LoadingState.EMPTY
        mParts.value = Collections.emptyList()

        mIsApkExportEnabled.value = mPrefsHelper.isSingleApkExportEnabled()

        mSelection.asLiveData().observeForever(this)
    }

    fun setPackage(pkg: PackageMeta) {
        mLoadPackageTask?.cancel()

        mPkgMeta = pkg

        mLoadingState.value = LoadingState.LOADING

        mLoadPackageTask = LoadPackageTask(pkg.packageName!!).execute()
    }

    fun getLoadingState(): LiveData<LoadingState> {
        return mLoadingState
    }

    fun getSplitParts(): LiveData<List<SplitApkPart>> {
        return mParts
    }

    fun getSelection(): Selection<String> {
        return mSelection
    }

    fun getSelectedSplitParts(): List<File> {
        val parts = mParts.getValue() ?: return Collections.emptyList()

        val selectedParts = ArrayList<File>()
        for (part in parts) {
            if (mSelection.isSelected(part.toKey()))
                selectedParts.add(part.getPath())
        }

        return selectedParts
    }

    fun getIsApkExportOptionAvailable(): LiveData<Boolean> {
        return mIsApkExportOptionAvailable
    }

    fun getIsApkExportEnabled(): LiveData<Boolean> {
        return mIsApkExportEnabled
    }

    fun setApkExportEnabled(enabled: Boolean) {
        if (mIsApkExportOptionAvailable.getValue() != true)
            return

        mPrefsHelper.setSingleApkExportEnabled(enabled)
        mIsApkExportEnabled.value = enabled
    }

    fun enqueueBackup() {
        val selectedSplitParts = getSelectedSplitParts()
        val config = SingleBackupTaskConfig.Builder(mBackupManager.getDefaultBackupStorageProvider().getId(), mPkgMeta)
            .addAllApks(selectedSplitParts)
            .setExportMode(selectedSplitParts.size == 1 && getIsApkExportEnabled().getValue() == true && storageSupportsApkExport())
            .build()

        mBackupManager.enqueueBackup(config)
    }

    override fun onCleared() {
        mSelection.asLiveData().removeObserver(this)
    }

    override fun onChanged(value: Selection<String>) {
        invalidateApkExportAvailability()
    }

    private fun invalidateApkExportAvailability() {
        mIsApkExportOptionAvailable.value = mSelection.size() <= 1 && storageSupportsApkExport()
    }

    private fun storageSupportsApkExport(): Boolean {
        return mBackupManager.getDefaultBackupStorageProvider().getStorage().supportsApkExport()
    }

    private inner class LoadPackageTask(s: String) : SimpleAsyncTask<String, List<SplitApkPart>>(s) {

        override fun doWork(argument: String): List<SplitApkPart> {
            return try {
                getParsedParts(argument)
            } catch (e: Exception) {
                Log.w("BackupVM", "Unable to get parsed pkg parts", e)
                getRawParts(argument)
            }
        }

        private fun getParsedParts(pkg: String): List<SplitApkPart> {
            val metaResolver = DefaultSplitApkSourceMetaResolver(getApplication(), InstalledAppAppMetaExtractor(getApplication()))
            metaResolver.addPostprocessor(SortPostprocessor())
            metaResolver.addPostprocessor(object : Postprocessor {
                override fun process(parserContext: ParserContext) {
                    val baseApkCategory = parserContext.getCategory(Category.BASE_APK)
                    if (baseApkCategory == null || baseApkCategory.getPartsList().isEmpty())
                        return

                    baseApkCategory.getPartsList()[0].setName(parserContext.getAppMeta().appName!!)
                }
            })
            val result: ApkSourceMetaResolutionResult = metaResolver.resolveFor(InstalledAppApkSourceFile(getApplication(), pkg))

            if (!result.isSuccessful())
                throw RuntimeException(result.error().message())

            val meta: SplitApkSourceMeta = result.meta()
            val parts = ArrayList<SplitApkPart>()
            for (splitPart: SplitPart in meta.flatSplits()) {
                parts.add(SplitApkPart(splitPart.name(), File(splitPart.localPath())))
            }

            return parts
        }

        private fun getRawParts(pkg: String): List<SplitApkPart> {
            val pm: PackageManager = getApplication<Application>().packageManager
            val appInfo: ApplicationInfo = pm.getApplicationInfo(pkg, 0)

            val parts = ArrayList<SplitApkPart>()
            parts.add(SplitApkPart(appInfo.loadLabel(pm).toString(), File(appInfo.publicSourceDir)))

            val splitPublicSourceDirs = appInfo.splitPublicSourceDirs
            if (splitPublicSourceDirs != null) {
                for (splitPath in splitPublicSourceDirs) {
                    val splitApkPartFile = File(splitPath)
                    parts.add(SplitApkPart(splitApkPartFile.getName(), splitApkPartFile))
                }
            }

            return parts
        }

        override fun onWorkDone(result: List<SplitApkPart>) {
            mSelection.clear()
            for (part in result)
                mSelection.setSelected(part.toKey(), true)

            mParts.value = result
            mLoadingState.value = LoadingState.LOADED
        }

        override fun onError(exception: Exception) {
            Log.w("BackupDialogVM", exception)
            mLoadingState.value = LoadingState.FAILED
        }
    }

    enum class LoadingState {
        EMPTY, LOADING, LOADED, FAILED
    }
}
