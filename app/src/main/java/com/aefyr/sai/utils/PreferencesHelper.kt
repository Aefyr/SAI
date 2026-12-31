package com.aefyr.sai.utils

import android.content.Context
import android.content.SharedPreferences
import android.os.Environment

import androidx.preference.PreferenceManager

import com.github.angads25.filepicker.model.DialogConfigs

class PreferencesHelper private constructor(c: Context) {

    private var mPrefs: SharedPreferences

    init {
        mPrefs = PreferenceManager.getDefaultSharedPreferences(c)
        sInstance = this
    }

    fun getPrefs(): SharedPreferences {
        return mPrefs
    }

    fun getHomeDirectory(): String {
        return mPrefs.getString(PreferencesKeys.HOME_DIRECTORY, Environment.getExternalStorageDirectory().getAbsolutePath())!!
    }

    fun setHomeDirectory(homeDirectory: String) {
        mPrefs.edit().putString(PreferencesKeys.HOME_DIRECTORY, homeDirectory).apply()
    }

    fun getFilePickerRawSort(): Int {
        return mPrefs.getInt(PreferencesKeys.FILE_PICKER_SORT_RAW, 0)
    }

    fun setFilePickerRawSort(rawSort: Int) {
        mPrefs.edit().putInt(PreferencesKeys.FILE_PICKER_SORT_RAW, rawSort).apply()
    }

    fun getFilePickerSortBy(): Int {
        return mPrefs.getInt(PreferencesKeys.FILE_PICKER_SORT_BY, DialogConfigs.SORT_BY_NAME)
    }

    fun setFilePickerSortBy(sortBy: Int) {
        mPrefs.edit().putInt(PreferencesKeys.FILE_PICKER_SORT_BY, sortBy).apply()
    }

    fun getFilePickerSortOrder(): Int {
        return mPrefs.getInt(PreferencesKeys.FILE_PICKER_SORT_ORDER, DialogConfigs.SORT_ORDER_NORMAL)
    }

    fun setFilePickerSortOrder(sortOrder: Int) {
        mPrefs.edit().putInt(PreferencesKeys.FILE_PICKER_SORT_ORDER, sortOrder).apply()
    }

    fun shouldSignApks(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.SIGN_APKS, false)
    }

    fun setShouldSignApks(signApks: Boolean) {
        mPrefs.edit().putBoolean(PreferencesKeys.SIGN_APKS, signApks).apply()
    }

    fun shouldExtractArchives(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.EXTRACT_ARCHIVES, false)
    }

    fun shouldUseZipFileApi(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.USE_ZIPFILE, false)
    }

    fun setInstaller(installer: Int) {
        mPrefs.edit().putInt(PreferencesKeys.INSTALLER, installer).apply()
    }

    fun getInstaller(): Int {
        return mPrefs.getInt(PreferencesKeys.INSTALLER, PreferencesValues.INSTALLER_ROOTLESS)
    }

    fun setBackupFileNameFormat(format: String) {
        mPrefs.edit().putString(PreferencesKeys.BACKUP_FILE_NAME_FORMAT, format).apply()
    }

    fun getBackupFileNameFormat(): String {
        return mPrefs.getString(PreferencesKeys.BACKUP_FILE_NAME_FORMAT, PreferencesValues.BACKUP_FILE_NAME_FORMAT_DEFAULT)!!
    }

    fun setInstallLocation(installLocation: Int) {
        mPrefs.edit().putString(PreferencesKeys.INSTALL_LOCATION, installLocation.toString()).apply()
    }

    fun getInstallLocation(): Int {
        val rawInstallLocation = mPrefs.getString(PreferencesKeys.INSTALL_LOCATION, "0") ?: "0"
        return try {
            Integer.parseInt(rawInstallLocation)
        } catch (e: NumberFormatException) {
            0
        }
    }

    fun useOldInstaller(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.USE_OLD_INSTALLER, false)
    }

    fun showInstallerDialogs(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.SHOW_INSTALLER_DIALOGS, true)
    }

    fun shouldShowAppFeatures(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.SHOW_APP_FEATURES, true)
    }

    fun shouldShowSafTip(): Boolean {
        return !mPrefs.getBoolean(PreferencesKeys.SAF_TIP_SHOWN, false)
    }

    fun setSafTipShown() {
        mPrefs.edit().putBoolean(PreferencesKeys.SAF_TIP_SHOWN, true).apply()
    }

    fun isInstallerXEnabled(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.USE_INSTALLERX, true)
    }

    fun isBruteParserEnabled(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.USE_BRUTE_PARSER, true)
    }

    fun isAnalyticsEnabled(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.ENABLE_ANALYTICS, true)
    }

    fun setAnalyticsEnabled(enabled: Boolean) {
        mPrefs.edit().putBoolean(PreferencesKeys.ENABLE_ANALYTICS, enabled).apply()
    }

    fun isInitialIndexingDone(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.INITIAL_INDEXING_RUN, false)
    }

    fun setInitialIndexingDone(done: Boolean) {
        mPrefs.edit().putBoolean(PreferencesKeys.INITIAL_INDEXING_RUN, done).apply()
    }

    fun isSingleApkExportEnabled(): Boolean {
        return mPrefs.getBoolean(PreferencesKeys.BACKUP_APK_EXPORT, false)
    }

    fun setSingleApkExportEnabled(enabled: Boolean) {
        mPrefs.edit().putBoolean(PreferencesKeys.BACKUP_APK_EXPORT, enabled).apply()
    }

    companion object {
        private var sInstance: PreferencesHelper? = null

        @JvmStatic
        fun getInstance(c: Context): PreferencesHelper {
            return sInstance ?: PreferencesHelper(c)
        }
    }
}
