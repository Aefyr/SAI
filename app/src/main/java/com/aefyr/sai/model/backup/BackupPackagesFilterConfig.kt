package com.aefyr.sai.model.backup

import android.content.Context
import android.content.SharedPreferences

import androidx.annotation.StringRes

import com.aefyr.flexfilter.builtin.filter.singlechoice.SingleChoiceFilterConfig
import com.aefyr.flexfilter.builtin.filter.singlechoice.SingleChoiceFilterConfigOption
import com.aefyr.flexfilter.builtin.filter.sort.SortFilterConfig
import com.aefyr.flexfilter.config.core.ComplexFilterConfig
import com.aefyr.flexfilter.config.core.FilterConfig
import com.aefyr.sai.R

class BackupPackagesFilterConfig {

    private lateinit var mSplitApkFilter: SimpleFilterMode
    private lateinit var mSystemAppFilter: SimpleFilterMode

    private lateinit var mSortMode: SortMode
    private var mSortAscending: Boolean = false

    private lateinit var mBackupStatusFilter: BackupStatusFilterMode

    constructor(config: ComplexFilterConfig) {
        for (filterConfig in config.filters()) {
            if (filterConfig is SingleChoiceFilterConfig) {
                when (filterConfig.id()) {
                    FILTER_SPLIT ->
                        mSplitApkFilter = SimpleFilterMode.from(filterConfig.getSelectedOption())
                    FILTER_SYSTEM_APP ->
                        mSystemAppFilter = SimpleFilterMode.from(filterConfig.getSelectedOption())
                    FILTER_BACKUP_STATUS ->
                        mBackupStatusFilter = BackupStatusFilterMode.from(filterConfig.getSelectedOption())
                }
                continue
            }

            if (filterConfig is SortFilterConfig) {
                val sortOption = filterConfig.getSelectedOption()
                mSortAscending = sortOption.ascending()
                when (sortOption.id()) {
                    SORT_NAME -> mSortMode = SortMode.NAME
                    SORT_INSTALL -> mSortMode = SortMode.INSTALL_TIME
                    SORT_UPDATE -> mSortMode = SortMode.UPDATE_TIME
                }
            }

        }
    }

    constructor(prefs: SharedPreferences) {
        mSortMode = SortMode.values()[prefs.getInt(FILTER_SORT, 0)]
        mSortAscending = prefs.getBoolean(SORT_ASCENDING, true)
        mSplitApkFilter = SimpleFilterMode.values()[prefs.getInt(FILTER_SPLIT, 1)]
        mSystemAppFilter = SimpleFilterMode.values()[prefs.getInt(FILTER_SYSTEM_APP, 0)]
        mBackupStatusFilter = BackupStatusFilterMode.values()[prefs.getInt(FILTER_BACKUP_STATUS, 0)]
    }

    fun saveToPrefs(prefs: SharedPreferences) {
        prefs.edit()
            .putInt(FILTER_SORT, getSort().ordinal)
            .putBoolean(SORT_ASCENDING, mSortAscending)
            .putInt(FILTER_SPLIT, getSplitApkFilter().ordinal)
            .putInt(FILTER_SYSTEM_APP, getSystemAppFilter().ordinal)
            .putInt(FILTER_BACKUP_STATUS, getBackupStatusFilter().ordinal)
            .apply()
    }

    private fun getString(c: Context, @StringRes id: Int): String {
        return c.getString(id)
    }

    private fun createYesNoWhateverFilterConfig(c: Context, id: String, name: CharSequence): SingleChoiceFilterConfig {
        return SingleChoiceFilterConfig(id, name)
            .addOption(FILTER_MODE_WHATEVER, getString(c, R.string.backup_filter_common_option_doesnt_matter))
            .addOption(FILTER_MODE_YES, getString(c, R.string.backup_filter_common_option_yes))
            .addOption(FILTER_MODE_NO, getString(c, R.string.no))
    }

    fun toComplexFilterConfig(c: Context): ComplexFilterConfig {
        val filters = ArrayList<FilterConfig>()

        //Sort
        val sortFilter = SortFilterConfig(FILTER_SORT, getString(c, R.string.backup_filter_sort))
            .addOption(SORT_NAME, getString(c, R.string.backup_filter_sort_option_name))
            .addOption(SORT_INSTALL, getString(c, R.string.backup_filter_sort_option_installed))
            .addOption(SORT_UPDATE, getString(c, R.string.backup_filter_sort_option_updated))

        val selectedSortOption = sortFilter.options()[getSort().ordinal]
        selectedSortOption.setSelected()
        selectedSortOption.setAscending(mSortAscending)

        filters.add(sortFilter)

        //Split APK
        val splitApkFilter = createYesNoWhateverFilterConfig(c, FILTER_SPLIT, getString(c, R.string.backup_filter_split_apk))
        splitApkFilter.options()[getSplitApkFilter().ordinal].setSelected()
        filters.add(splitApkFilter)

        //System app
        val systemAppFilter = createYesNoWhateverFilterConfig(c, FILTER_SYSTEM_APP, getString(c, R.string.backup_filter_system_app))
        systemAppFilter.options()[getSystemAppFilter().ordinal].setSelected()
        filters.add(systemAppFilter)

        //Backup status
        val backupStatusFilter = SingleChoiceFilterConfig(FILTER_BACKUP_STATUS, getString(c, R.string.backup_filter_backup_status))
            .addOption(FILTER_BACKUP_STATUS_MODE_WHATEVER, getString(c, R.string.backup_filter_common_option_doesnt_matter))
            .addOption(FILTER_BACKUP_STATUS_MODE_NO_BACKUP, getString(c, R.string.backup_filter_backup_status_option_no_backup))
            .addOption(FILTER_BACKUP_STATUS_MODE_SAME_VERSION, getString(c, R.string.backup_filter_backup_status_option_same_version))
            .addOption(FILTER_BACKUP_STATUS_MODE_HIGHER_VERSION, getString(c, R.string.backup_filter_backup_status_option_higher_version))
            .addOption(FILTER_BACKUP_STATUS_MODE_LOWER_VERSION, getString(c, R.string.backup_filter_backup_status_option_lower_version))
            .addOption(FILTER_BACKUP_STATUS_MODE_APP_NOT_INSTALLED, getString(c, R.string.backup_filter_backup_status_option_app_not_installed))
        backupStatusFilter.options()[getBackupStatusFilter().ordinal].setSelected()
        filters.add(backupStatusFilter)

        return ComplexFilterConfig(filters)
    }

    fun getSplitApkFilter(): SimpleFilterMode {
        return mSplitApkFilter
    }

    fun getSystemAppFilter(): SimpleFilterMode {
        return mSystemAppFilter
    }

    fun getSort(): SortMode {
        return mSortMode
    }

    fun getBackupStatusFilter(): BackupStatusFilterMode {
        return mBackupStatusFilter
    }

    enum class SimpleFilterMode {
        WHATEVER, YES, NO;

        companion object {

            @JvmStatic
            fun from(option: SingleChoiceFilterConfigOption): SimpleFilterMode {
                when (option.id()) {
                    BackupPackagesFilterConfig.FILTER_MODE_YES ->
                        return SimpleFilterMode.YES
                    BackupPackagesFilterConfig.FILTER_MODE_NO ->
                        return SimpleFilterMode.NO
                }

                return SimpleFilterMode.WHATEVER
            }

        }
    }

    enum class SortMode {
        NAME, INSTALL_TIME, UPDATE_TIME
    }

    enum class BackupStatusFilterMode {
        WHATEVER, NO_BACKUP, SAME_VERSION, HIGHER_VERSION, LOWER_VERSION, APP_NOT_INSTALLED;

        companion object {

            @JvmStatic
            fun from(option: SingleChoiceFilterConfigOption): BackupStatusFilterMode {
                when (option.id()) {
                    BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_NO_BACKUP ->
                        return BackupStatusFilterMode.NO_BACKUP
                    BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_SAME_VERSION ->
                        return BackupStatusFilterMode.SAME_VERSION
                    BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_HIGHER_VERSION ->
                        return BackupStatusFilterMode.HIGHER_VERSION
                    BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_LOWER_VERSION ->
                        return BackupStatusFilterMode.LOWER_VERSION
                    BackupPackagesFilterConfig.FILTER_BACKUP_STATUS_MODE_APP_NOT_INSTALLED ->
                        return BackupStatusFilterMode.APP_NOT_INSTALLED
                }

                return BackupStatusFilterMode.WHATEVER
            }

        }
    }

    companion object {

        const val FILTER_SORT = "sort"

        const val SORT_NAME = "name"
        const val SORT_INSTALL = "install"
        const val SORT_UPDATE = "update"

        const val FILTER_SPLIT = "split"
        const val FILTER_SYSTEM_APP = "system_app"

        const val FILTER_MODE_YES = "yes"
        const val FILTER_MODE_NO = "no"
        const val FILTER_MODE_WHATEVER = "whatever"

        const val FILTER_BACKUP_STATUS = "backup_status"
        const val FILTER_BACKUP_STATUS_MODE_WHATEVER = "whatever"
        const val FILTER_BACKUP_STATUS_MODE_NO_BACKUP = "no_backup"
        const val FILTER_BACKUP_STATUS_MODE_SAME_VERSION = "same_version"
        const val FILTER_BACKUP_STATUS_MODE_HIGHER_VERSION = "higher_version"
        const val FILTER_BACKUP_STATUS_MODE_LOWER_VERSION = "lower_version"
        const val FILTER_BACKUP_STATUS_MODE_APP_NOT_INSTALLED = "app_not_installed"

        private const val SORT_ASCENDING = "sort_ascending"

    }

}
