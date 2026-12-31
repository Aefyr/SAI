package com.aefyr.sai.viewmodels

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.adapters.selection.SimpleKeyStorage
import com.aefyr.sai.installer.ApkSourceBuilder
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.impl.FlexSaiPackageInstaller
import com.aefyr.sai.installerx.common.SplitApkSourceMeta
import com.aefyr.sai.installerx.postprocessing.DeviceInfoAwarePostprocessor
import com.aefyr.sai.installerx.postprocessing.HugeAppWarningPostprocessor
import com.aefyr.sai.installerx.postprocessing.SortPostprocessor
import com.aefyr.sai.installerx.resolver.appmeta.DefaultAppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.impl.DefaultSplitApkSourceMetaResolver
import com.aefyr.sai.installerx.resolver.urimess.SourceType
import com.aefyr.sai.installerx.resolver.urimess.UriHost
import com.aefyr.sai.installerx.resolver.urimess.UriMessResolutionResult
import com.aefyr.sai.installerx.resolver.urimess.UriMessResolver
import com.aefyr.sai.installerx.resolver.urimess.impl.AndroidUriHost
import com.aefyr.sai.installerx.resolver.urimess.impl.DefaultUriMessResolver
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.Logs
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.SimpleAsyncTask
import java.io.File

class InstallerXDialogViewModel(appContext: Context, uriHost: UriHost?) : ViewModel() {

    companion object {
        private const val TAG = "InstallerXVM"
    }

    private val mContext: Context = appContext

    private val mUriHost: UriHost
    private val mInstaller: FlexSaiPackageInstaller
    private val mPrefsHelper: PreferencesHelper

    private val mState: MutableLiveData<State> = MutableLiveData(State.NO_DATA)
    private val mMeta: MutableLiveData<SplitApkSourceMeta> = MutableLiveData()
    private var mWarning: Warning? = null

    private var mLoadMetaTask: LoadMetaTask? = null

    private val mPartsSelection: Selection<String> = Selection(SimpleKeyStorage<String>())
    private var mResolutionResults: List<UriMessResolutionResult>? = null

    init {
        mUriHost = uriHost ?: AndroidUriHost(mContext)

        mInstaller = FlexSaiPackageInstaller.getInstance(mContext)
        mPrefsHelper = PreferencesHelper.getInstance(mContext)
    }

    fun getState(): LiveData<State> {
        return mState
    }

    fun getMeta(): LiveData<SplitApkSourceMeta> {
        return mMeta
    }

    fun getWarning(): Warning? {
        return mWarning
    }

    fun getPartsSelection(): Selection<String> {
        return mPartsSelection
    }

    fun setApkSourceFiles(apkSourceFiles: List<File>) {
        if (mLoadMetaTask != null)
            mLoadMetaTask?.cancel()

        mState.setValue(State.LOADING)
        mResolutionResults = null
        mLoadMetaTask = LoadMetaTask(LoadMetaTaskInput(apkSourceFiles, null)).execute()
    }

    fun setApkSourceUris(apkSourceUris: List<Uri>) {
        if (mLoadMetaTask != null)
            mLoadMetaTask?.cancel()

        mState.setValue(State.LOADING)
        mResolutionResults = null
        mLoadMetaTask = LoadMetaTask(LoadMetaTaskInput(null, apkSourceUris)).execute()
    }

    fun cancelParsing() {
        val loadMetaTask = mLoadMetaTask
        if (loadMetaTask == null || !loadMetaTask.isOngoing())
            return

        loadMetaTask.cancel()
        mState.setValue(State.NO_DATA)
    }

    fun enqueueInstallation() {
        val resolutionResults = mResolutionResults
        if (resolutionResults == null)
            return

        if (resolutionResults.size == 1) {
            enqueueSingleFiltered(resolutionResults[0])
            return
        }

        for (resolutionResult in resolutionResults) {
            if (!resolutionResult.isSuccessful() && !resolutionResult.error().doesTryingToInstallNonethelessMakeSense())
                continue

            var apkSourceBuilder: ApkSourceBuilder? = null

            if (resolutionResult.sourceType() == SourceType.ZIP) {
                apkSourceBuilder = ApkSourceBuilder(mContext)
                    .fromZipContentUri(resolutionResult.uris()[0])
            } else if (resolutionResult.sourceType() == SourceType.APK_FILES) {
                apkSourceBuilder = ApkSourceBuilder(mContext)
                    .fromApkContentUris(resolutionResult.uris())
            }

            if (apkSourceBuilder != null) {
                apkSourceBuilder.setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
                    .setReadZipViaZipFileEnabled(mPrefsHelper.shouldUseZipFileApi())
                    .setSigningEnabled(mPrefsHelper.shouldSignApks())

                install(apkSourceBuilder.build())
            }
        }
    }

    private fun enqueueSingleFiltered(result: UriMessResolutionResult) {
        var apkSourceBuilder: ApkSourceBuilder? = null

        if (result.sourceType() == SourceType.ZIP) {
            apkSourceBuilder = ApkSourceBuilder(mContext)
                .fromZipContentUri(result.uris()[0])
        } else if (result.sourceType() == SourceType.APK_FILES) {
            apkSourceBuilder = ApkSourceBuilder(mContext)
                .fromApkContentUris(result.uris())
        }

        if (apkSourceBuilder != null) {
            apkSourceBuilder.setZipExtractionEnabled(mPrefsHelper.shouldExtractArchives())
                .setReadZipViaZipFileEnabled(mPrefsHelper.shouldUseZipFileApi())
                .setSigningEnabled(mPrefsHelper.shouldSignApks())

            if (result.isSuccessful())
                apkSourceBuilder.filterApksByLocalPath(HashSet(mPartsSelection.getSelectedKeys()), false)

            install(apkSourceBuilder.build())
        }
    }

    private fun install(apkSource: ApkSource) {
        mInstaller.enqueueSession(mInstaller.createSessionOnInstaller(mPrefsHelper.getInstaller(), SaiPiSessionParams(apkSource)))
    }

    enum class State {
        NO_DATA, LOADING, LOADED, WARNING, ERROR
    }

    private class LoadMetaTaskInput(
        val apkSourceFiles: List<File>?,
        val apkSourceContentUris: List<Uri>?
    )

    private class LoadMetaTaskResult(
        val meta: SplitApkSourceMeta?,
        val splitsToSelect: Set<String>?,
        val resolutionResults: List<UriMessResolutionResult>
    )

    private inner class LoadMetaTask(input: LoadMetaTaskInput) : SimpleAsyncTask<LoadMetaTaskInput, LoadMetaTaskResult>(input) {

        override fun doWork(input: LoadMetaTaskInput): LoadMetaTaskResult {
            val apkSourceUris = flattenInputToUris(input)
            if (apkSourceUris.size == 0)
                throw IllegalArgumentException("Expected at least 1 file in input")

            val metaResolver = DefaultSplitApkSourceMetaResolver(mContext, DefaultAppMetaExtractor(mContext))
            metaResolver.addPostprocessor(DeviceInfoAwarePostprocessor(mContext))
            metaResolver.addPostprocessor(HugeAppWarningPostprocessor(mContext))
            metaResolver.addPostprocessor(SortPostprocessor())

            val uriMessResolver: UriMessResolver = DefaultUriMessResolver(mContext, metaResolver)
            val resolutionResults = uriMessResolver.resolve(apkSourceUris, mUriHost)

            if (resolutionResults.size != 1) {
                return LoadMetaTaskResult(null, null, resolutionResults)
            }

            val resolutionResult = resolutionResults[0]
            if (resolutionResult.isSuccessful()) {
                val meta = resolutionResult.meta()
                val splitsToSelect = HashSet<String>()

                for (part in meta.flatSplits()) {
                    if (part.isRecommended())
                        splitsToSelect.add(part.localPath())
                }

                return LoadMetaTaskResult(meta, splitsToSelect, resolutionResults)
            }

            return LoadMetaTaskResult(null, null, resolutionResults)
        }

        private fun flattenInputToUris(input: LoadMetaTaskInput): List<Uri> {
            val uris = ArrayList<Uri>()

            if (input.apkSourceContentUris != null)
                uris.addAll(input.apkSourceContentUris)

            if (input.apkSourceFiles != null) {
                for (file in input.apkSourceFiles)
                    uris.add(Uri.fromFile(file))
            }

            return uris
        }

        override fun onWorkDone(result: LoadMetaTaskResult) {
            mResolutionResults = result.resolutionResults

            val resolutionResults = mResolutionResults!!
            if (resolutionResults.size == 0) {
                mWarning = Warning(mContext.getString(R.string.installerx_dialog_warn_no_files), false)
                mState.setValue(State.WARNING)
            } else if (resolutionResults.size == 1) {
                val uriMessResolutionResult = resolutionResults[0]
                if (uriMessResolutionResult.isSuccessful()) {
                    mState.setValue(State.LOADED)
                    mMeta.setValue(result.meta!!)
                    mPartsSelection.clear()
                    mPartsSelection.batchSetSelected(result.splitsToSelect!!, true)
                } else {
                    val error = uriMessResolutionResult.error()
                    if (error.doesTryingToInstallNonethelessMakeSense()) {
                        mWarning = Warning(mContext.getString(R.string.installerx_dialog_resolution_error_non_critical, error.message()), true)
                    } else {
                        mWarning = Warning(mContext.getString(R.string.installerx_dialog_resolution_error_critical, error.message()), false)
                    }
                    mState.setValue(State.WARNING)
                }
            } else {
                mWarning = Warning(mContext.getString(R.string.installerx_dialog_warn_multiple_files), true)
                mState.setValue(State.WARNING)
            }
        }

        override fun onError(exception: Exception) {
            Log.w(TAG, "Error while parsing meta for an apk", exception)
            Logs.logException(exception)

            mResolutionResults = null
            mState.setValue(State.ERROR)
        }
    }

    class Warning internal constructor(message: String, canInstallAnyway: Boolean) {
        var mMessage: String = message
        var mCanInstallAnyway: Boolean = canInstallAnyway

        fun message(): String {
            return mMessage
        }

        fun canInstallAnyway(): Boolean {
            return mCanInstallAnyway
        }
    }
}
