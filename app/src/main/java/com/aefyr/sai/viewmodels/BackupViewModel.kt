package com.aefyr.sai.viewmodels

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.aefyr.flexfilter.applier.ComplexCustomFilter
import com.aefyr.flexfilter.applier.CustomFilter
import com.aefyr.flexfilter.applier.LiveFilterApplier
import com.aefyr.flexfilter.builtin.DefaultCustomFilterFactory
import com.aefyr.flexfilter.builtin.filter.singlechoice.SingleChoiceFilterConfig
import com.aefyr.flexfilter.builtin.filter.sort.SortFilterConfig
import com.aefyr.flexfilter.config.core.ComplexFilterConfig
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.adapters.selection.SimpleKeyStorage
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.BackupStatus
import com.aefyr.sai.backup2.BackupStorageProvider
import com.aefyr.sai.backup2.impl.DefaultBackupManager
import com.aefyr.sai.model.backup.BackupPackagesFilterConfig
import com.aefyr.sai.utils.Stopwatch
import java.util.Locale

//TODO applier should have setConfig or something
class BackupViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "BackupVM"
    }

    private val mFilterPrefs: SharedPreferences =
        application.getSharedPreferences("backup_filter", Context.MODE_PRIVATE)

    private val mBackupManager: BackupManager
    private val mBackupRepoPackagesObserver: Observer<List<BackupApp>>

    private var mComplexFilterConfig: ComplexFilterConfig
    private val mFilterFactory: BackupCustomFilterFactory = BackupCustomFilterFactory()

    private var mCurrentSearchQuery: String = ""

    private val mPackagesLiveData: MutableLiveData<List<BackupApp>> = MutableLiveData()

    private val mBackupFilterConfig: MutableLiveData<BackupPackagesFilterConfig> = MutableLiveData()

    private val mKeyStorage: SimpleKeyStorage<String> = SimpleKeyStorage()
    private val mSelection: Selection<String> = Selection(mKeyStorage)

    private val mLiveFilterApplier: LiveFilterApplier<BackupApp> = LiveFilterApplier()
    private val mLiveFilterObserver: Observer<List<BackupApp>> = Observer { apps ->
        mPackagesLiveData.value = apps

        if (mSelection.hasSelection())
            reviseSelection(apps)
    }

    init {

        val filterConfig = BackupPackagesFilterConfig(mFilterPrefs)
        mBackupFilterConfig.value = filterConfig
        mComplexFilterConfig = filterConfig.toComplexFilterConfig(application)

        mPackagesLiveData.value = ArrayList()

        mBackupManager = DefaultBackupManager.getInstance(getApplication())
        mBackupRepoPackagesObserver = Observer { search(mCurrentSearchQuery) }
        mBackupManager.getApps().observeForever(mBackupRepoPackagesObserver)

        mLiveFilterApplier.asLiveData().observeForever(mLiveFilterObserver)
        mBackupFilterConfig.value = BackupPackagesFilterConfig(mComplexFilterConfig)
    }

    fun applyFilterConfig(config: ComplexFilterConfig) {
        mComplexFilterConfig = config

        val newFilterConfig = BackupPackagesFilterConfig(config)
        newFilterConfig.saveToPrefs(mFilterPrefs)
        mBackupFilterConfig.value = newFilterConfig

        search(mCurrentSearchQuery)
    }

    fun getRawFilterConfig(): ComplexFilterConfig {
        return mComplexFilterConfig
    }

    fun getPackages(): LiveData<List<BackupApp>> {
        return mPackagesLiveData
    }

    fun getBackupFilterConfig(): LiveData<BackupPackagesFilterConfig> {
        return mBackupFilterConfig
    }

    fun search(query: String) {
        mCurrentSearchQuery = query
        mLiveFilterApplier.apply(createComplexFilter(query), ArrayList(mBackupManager.getApps().getValue()!!))
    }

    fun getSelection(): Selection<String> {
        return mSelection
    }

    fun selectAllApps() {
        val packages = getPackages().getValue() ?: return

        val keys = ArrayList<String>(packages.size)
        for (pkg in packages) {
            keys.add(pkg.packageMeta().packageName!!)
        }

        getSelection().batchSetSelected(keys, true)
    }

    fun reindexBackups() {
        mBackupManager.reindex()
    }

    fun getIndexingStatus(): LiveData<BackupManager.IndexingStatus> {
        return mBackupManager.getIndexingStatus()
    }

    fun getDefaultStorageProvider(): BackupStorageProvider {
        return mBackupManager.getDefaultBackupStorageProvider()
    }

    private fun reviseSelection(newPackagesList: List<BackupApp>) {
        val sw = Stopwatch()

        val newPackageListPackages = HashSet<String>()
        for (app in newPackagesList) {
            if (app.isInstalled())
                newPackageListPackages.add(app.packageMeta().packageName!!)
        }

        val packagesToDeselect = ArrayList<String>()
        for (selectedPackage in mSelection.getSelectedKeys()) {
            if (!newPackageListPackages.contains(selectedPackage))
                packagesToDeselect.add(selectedPackage)
        }

        mSelection.batchSetSelected(packagesToDeselect, false)

        Log.d(TAG, String.format("Revised selection in %d ms.", sw.millisSinceStart()))
    }

    @Suppress("UNCHECKED_CAST")
    private fun createComplexFilter(searchQuery: String): ComplexCustomFilter<BackupApp> {
        return ComplexCustomFilter.Builder<BackupApp>()
            .with(mComplexFilterConfig, mFilterFactory)
            .add(SearchFilter(searchQuery))
            .build() as ComplexCustomFilter<BackupApp>
    }

    override fun onCleared() {
        mBackupManager.getApps().removeObserver(mBackupRepoPackagesObserver)
        mLiveFilterApplier.asLiveData().removeObserver(mLiveFilterObserver)
    }

    private class SearchFilter(query: String) : CustomFilter<BackupApp> {

        private val mQuery: String = query

        override fun filterSimple(app: BackupApp): Boolean {
            val query = mQuery.lowercase(Locale.getDefault())

            if (query.isEmpty())
                return false

            //Check if app label matches
            val wordsInLabel = app.packageMeta().label!!.lowercase(Locale.getDefault()).split(" ")
            var labelMatches = false
            for (word in wordsInLabel) {
                if (word.startsWith(query)) {
                    labelMatches = true
                    break
                }
            }

            //Check if app packages matches
            val packagesMatches = app.packageMeta().packageName!!.lowercase(Locale.getDefault()).startsWith(query)

            return !labelMatches && !packagesMatches
        }
    }

    //TODO clean this up
    private class BackupCustomFilterFactory : DefaultCustomFilterFactory<BackupApp> {

        override fun createCustomSingleChoiceFilter(config: SingleChoiceFilterConfig): CustomFilter<BackupApp> {
            when (config.id()) {
                BackupPackagesFilterConfig.FILTER_SPLIT ->
                    return createSplitFilter(config)
                BackupPackagesFilterConfig.FILTER_SYSTEM_APP ->
                    return createSystemAppFilter(config)
                BackupPackagesFilterConfig.FILTER_BACKUP_STATUS ->
                    return createBackupStatusFilter(config)
            }
            throw IllegalArgumentException("Unsupported filter: " + config.id())
        }

        override fun createCustomSortFilter(config: SortFilterConfig): CustomFilter<BackupApp> {
            return object : CustomFilter<BackupApp> {
                override fun filterComplex(list: MutableList<BackupApp>): MutableList<BackupApp> {
                    val selectedOption = config.getSelectedOption()
                    when (selectedOption.id()) {
                        BackupPackagesFilterConfig.SORT_NAME ->
                            list.sortWith { o1, o2 ->
                                (if (selectedOption.ascending()) 1 else -1) * o1.packageMeta().label!!.compareTo(
                                    o2.packageMeta().label!!,
                                    ignoreCase = true
                                )
                            }
                        BackupPackagesFilterConfig.SORT_INSTALL ->
                            list.sortWith { o1, o2 ->
                                (if (selectedOption.ascending()) 1 else -1) * o1.packageMeta().installTime.compareTo(
                                    o2.packageMeta().installTime
                                )
                            }
                        BackupPackagesFilterConfig.SORT_UPDATE ->
                            list.sortWith { o1, o2 ->
                                (if (selectedOption.ascending()) 1 else -1) * o1.packageMeta().updateTime.compareTo(
                                    o2.packageMeta().updateTime
                                )
                            }
                    }

                    return list
                }
            }
        }

        private fun createSplitFilter(config: SingleChoiceFilterConfig): CustomFilter<BackupApp> {
            return object : CustomFilter<BackupApp> {
                override fun filterSimple(app: BackupApp): Boolean {
                    val selectedOption = config.getSelectedOption().id()
                    when (selectedOption) {
                        BackupPackagesFilterConfig.FILTER_MODE_YES ->
                            return !app.packageMeta().hasSplits
                        BackupPackagesFilterConfig.FILTER_MODE_NO ->
                            return app.packageMeta().hasSplits
                    }

                    return false
                }
            }
        }

        private fun createSystemAppFilter(config: SingleChoiceFilterConfig): CustomFilter<BackupApp> {
            return object : CustomFilter<BackupApp> {
                override fun filterSimple(app: BackupApp): Boolean {
                    val selectedOption = config.getSelectedOption().id()
                    when (selectedOption) {
                        BackupPackagesFilterConfig.FILTER_MODE_YES ->
                            return !app.packageMeta().isSystemApp
                        BackupPackagesFilterConfig.FILTER_MODE_NO ->
                            return app.packageMeta().isSystemApp
                    }

                    return false
                }
            }
        }

        private fun createBackupStatusFilter(config: SingleChoiceFilterConfig): CustomFilter<BackupApp> {
            return object : CustomFilter<BackupApp> {
                override fun filterSimple(app: BackupApp): Boolean {
                    val selectedOption = config.getSelectedOption().id()
                    when (selectedOption) {
                        BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_NO_BACKUP ->
                            return app.backupStatus() != BackupStatus.NO_BACKUP
                        BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_SAME_VERSION ->
                            return app.backupStatus() != BackupStatus.SAME_VERSION
                        BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_HIGHER_VERSION ->
                            return app.backupStatus() != BackupStatus.HIGHER_VERSION
                        BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_LOWER_VERSION ->
                            return app.backupStatus() != BackupStatus.LOWER_VERSION
                        BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_APP_NOT_INSTALLED ->
                            return app.backupStatus() != BackupStatus.APP_NOT_INSTALLED
                    }

                    return false
                }
            }
        }
    }
}
