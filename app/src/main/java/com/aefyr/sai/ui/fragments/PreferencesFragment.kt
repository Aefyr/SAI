package com.aefyr.sai.ui.fragments

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View

import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreference

import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.analytics.AnalyticsProvider
import com.aefyr.sai.analytics.DefaultAnalyticsProvider
import com.aefyr.sai.shell.SuShell
import com.aefyr.sai.ui.activities.AboutActivity
import com.aefyr.sai.ui.activities.ApkActionViewProxyActivity
import com.aefyr.sai.ui.activities.BackupSettingsActivity
import com.aefyr.sai.ui.activities.DonateActivity
import com.aefyr.sai.ui.dialogs.DarkLightThemeSelectionDialogFragment
import com.aefyr.sai.ui.dialogs.FilePickerDialogFragment
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment
import com.aefyr.sai.ui.dialogs.SingleChoiceListDialogFragment
import com.aefyr.sai.ui.dialogs.ThemeSelectionDialogFragment
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.utils.AlertsUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.PreferencesKeys
import com.aefyr.sai.utils.PreferencesValues
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.utils.Utils
import com.github.angads25.filepicker.model.DialogConfigs
import com.github.angads25.filepicker.model.DialogProperties

import java.io.File
import java.util.Objects

import rikka.shizuku.Shizuku

class PreferencesFragment : PreferenceFragmentCompat(), FilePickerDialogFragment.OnFilesSelectedListener, SingleChoiceListDialogFragment.OnItemSelectedListener, BaseBottomSheetDialogFragment.OnDismissListener, SharedPreferences.OnSharedPreferenceChangeListener, DarkLightThemeSelectionDialogFragment.OnDarkLightThemesChosenListener, Shizuku.OnRequestPermissionResultListener {

    private lateinit var mHelper: PreferencesHelper
    private lateinit var mAnalyticsProvider: AnalyticsProvider
    private lateinit var mPm: PackageManager

    private lateinit var mHomeDirPref: Preference
    private lateinit var mFilePickerSortPref: Preference
    private lateinit var mInstallerPref: Preference
    private lateinit var mThemePref: Preference
    private lateinit var mAutoThemeSwitch: SwitchPreference
    private lateinit var mAutoThemePicker: Preference

    private var mPendingFilePicker: FilePickerDialogFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        mHelper = PreferencesHelper.getInstance(requireContext())
        mAnalyticsProvider = DefaultAnalyticsProvider.getInstance(requireContext())
        mPm = requireContext().getPackageManager()

        //Inject some prefs
        //Inject current auto theme status since it isn't managed by PreferencesKeys.AUTO_THEME key
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val prefsEditor = prefs.edit()
        prefsEditor.putBoolean(PreferencesKeys.AUTO_THEME, Theme.getInstance(requireContext()).getThemeMode() == Theme.Mode.AUTO_LIGHT_DARK).apply()

        //Inject apk proxy activity state since there's no guarantee preference value matches actual state
        val apkProxyActivityState = mPm.getComponentEnabledSetting(ApkActionViewProxyActivity.getComponentName(requireContext()))
        val isApkProxyActivityEnabled: Boolean
        when (apkProxyActivityState) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> isApkProxyActivityEnabled = true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> isApkProxyActivityEnabled = false
            else -> throw IllegalStateException(String.format("ApkProxyActivity state is %d", apkProxyActivityState))
        }
        prefsEditor.putBoolean(PreferencesKeys.ENABLE_APK_ACTION_VIEW, isApkProxyActivityEnabled)

        prefsEditor.apply()


        if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
            Shizuku.addRequestPermissionResultListener(this)
        }

        super.onCreate(savedInstanceState)
    }

    @SuppressLint("ApplySharedPref")
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_main, rootKey)

        mHomeDirPref = findPreference<Preference>("home_directory")!!
        updateHomeDirPrefSummary()
        mHomeDirPref.setOnPreferenceClickListener { _ ->
            selectHomeDir()
            true
        }

        mFilePickerSortPref = findPreference<Preference>("file_picker_sort")!!
        updateFilePickerSortSummary()
        mFilePickerSortPref.setOnPreferenceClickListener { _ ->
            SingleChoiceListDialogFragment.newInstance(getText(R.string.settings_main_file_picker_sort), R.array.file_picker_sort_variants, mHelper.getFilePickerRawSort()).show(getChildFragmentManager(), "sort")
            true
        }

        findPreference<Preference>("about")!!.setOnPreferenceClickListener { _ ->
            startActivity(Intent(requireContext(), AboutActivity::class.java))
            true
        }

        val donatePref = findPreference<Preference>("donate")!!
        donatePref.setOnPreferenceClickListener { _ ->
            startActivity(Intent(requireContext(), DonateActivity::class.java))
            true
        }
        donatePref.setVisible(!BuildConfig.HIDE_DONATE_BUTTON)

        mInstallerPref = findPreference<Preference>("installer")!!
        updateInstallerSummary()
        mInstallerPref.setOnPreferenceClickListener { _ ->
            SingleChoiceListDialogFragment.newInstance(getText(R.string.settings_main_installer), R.array.installers, mHelper.getInstaller()).show(getChildFragmentManager(), "installer")
            true
        }

        findPreference<Preference>(PreferencesKeys.BACKUP_SETTINGS)!!.setOnPreferenceClickListener { _ ->
            startActivity(Intent(requireContext(), BackupSettingsActivity::class.java))
            true
        }

        mThemePref = findPreference<Preference>(PreferencesKeys.THEME)!!
        updateThemeSummary()
        mThemePref.setOnPreferenceClickListener { _ ->
            ThemeSelectionDialogFragment.newInstance(requireContext()).show(getChildFragmentManager(), "theme")
            true
        }
        if (Theme.getInstance(requireContext()).getThemeMode() != Theme.Mode.CONCRETE) {
            mThemePref.setVisible(false)
        }

        mAutoThemeSwitch = findPreference<SwitchPreference>(PreferencesKeys.AUTO_THEME)!!
        mAutoThemePicker = findPreference<Preference>(PreferencesKeys.AUTO_THEME_PICKER)!!
        updateAutoThemePickerSummary()

        mAutoThemeSwitch.setOnPreferenceChangeListener { _, newValue ->
            val value = newValue as Boolean
            if (value) {
                if (!Utils.apiIsAtLeast(Build.VERSION_CODES.Q))
                    SimpleAlertDialogFragment.newInstance(requireContext(), R.string.settings_main_auto_theme, R.string.settings_main_auto_theme_pre_q_warning).show(getChildFragmentManager(), null)

                Theme.getInstance(requireContext()).setMode(Theme.Mode.AUTO_LIGHT_DARK)
            } else {
                Theme.getInstance(requireContext()).setMode(Theme.Mode.CONCRETE)
            }

            //Hack to not mess with hiding/showing preferences manually
            requireActivity().recreate()
            true
        }

        mAutoThemePicker.setOnPreferenceClickListener { _ ->
            DarkLightThemeSelectionDialogFragment.newInstance().show(getChildFragmentManager(), null)
            true
        }

        if (Theme.getInstance(requireContext()).getThemeMode() != Theme.Mode.AUTO_LIGHT_DARK) {
            mAutoThemePicker.setVisible(false)
        }

        val analyticsPref = findPreference<SwitchPreference>(PreferencesKeys.ENABLE_ANALYTICS)!!
        analyticsPref.setOnPreferenceChangeListener { _, newValue ->
            mAnalyticsProvider.setDataCollectionEnabled(newValue as Boolean)
            true
        }
        if (!mAnalyticsProvider.supportsDataCollection())
            analyticsPref.setVisible(false)

        val enableApkActionViewPref = findPreference<SwitchPreference>(PreferencesKeys.ENABLE_APK_ACTION_VIEW)!!
        enableApkActionViewPref.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            mPm.setComponentEnabledSetting(ApkActionViewProxyActivity.getComponentName(requireContext()), if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            true
        }


        getPreferenceManager().getSharedPreferences()!!.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setDividerHeight(0)
    }

    private fun openFilePicker(filePicker: FilePickerDialogFragment) {
        if (!PermissionsUtils.checkAndRequestStoragePermissions(this)) {
            mPendingFilePicker = filePicker
            return
        }
        filePicker.show(Objects.requireNonNull(getChildFragmentManager()), null)
    }

    private fun selectHomeDir() {
        val properties = DialogProperties()
        properties.selection_mode = DialogConfigs.SINGLE_MODE
        properties.selection_type = DialogConfigs.DIR_SELECT
        properties.root = Environment.getExternalStorageDirectory()

        openFilePicker(FilePickerDialogFragment.newInstance("home", getString(R.string.settings_main_pick_dir), properties))
    }

    private fun updateHomeDirPrefSummary() {
        mHomeDirPref.setSummary(getString(R.string.settings_main_home_directory_summary, mHelper.getHomeDirectory()))
    }

    private fun updateFilePickerSortSummary() {
        mFilePickerSortPref.setSummary(getString(R.string.settings_main_file_picker_sort_summary, getResources().getStringArray(R.array.file_picker_sort_variants)[mHelper.getFilePickerRawSort()]))
    }

    private fun updateInstallerSummary() {
        mInstallerPref.setSummary(getString(R.string.settings_main_installer_summary, getResources().getStringArray(R.array.installers)[mHelper.getInstaller()]))
    }

    private fun updateThemeSummary() {
        mThemePref.setSummary(Theme.getInstance(requireContext()).getConcreteTheme().getName(requireContext()))
    }

    private fun updateAutoThemePickerSummary() {
        val theme = Theme.getInstance(requireContext())
        mAutoThemePicker.setSummary(getString(R.string.settings_main_auto_theme_picker_summary, theme.getLightTheme().getName(requireContext()), theme.getDarkTheme().getName(requireContext())))
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PermissionsUtils.REQUEST_CODE_STORAGE_PERMISSIONS) {
            if (grantResults.size == 0 || grantResults[0] == PackageManager.PERMISSION_DENIED)
                AlertsUtils.showAlert(this, R.string.error, R.string.permissions_required_storage)
            else {
                val pendingFilePicker = mPendingFilePicker
                if (pendingFilePicker != null) {
                    openFilePicker(pendingFilePicker)
                    mPendingFilePicker = null
                }
            }
        }

        if (requestCode == PermissionsUtils.REQUEST_CODE_SHIZUKU) {
            if (grantResults.size == 0 || grantResults[0] == PackageManager.PERMISSION_DENIED)
                AlertsUtils.showAlert(this, R.string.error, R.string.permissions_required_shizuku)
            else {
                mHelper.setInstaller(PreferencesValues.INSTALLER_SHIZUKU)
                updateInstallerSummary()
            }
        }
    }

    override fun onFilesSelected(tag: String?, files: List<File>) {
        when (tag) {
            "home" -> {
                mHelper.setHomeDirectory(files.get(0).getAbsolutePath())
                updateHomeDirPrefSummary()
            }
        }
    }

    override fun onItemSelected(dialogTag: String, selectedItemIndex: Int) {
        when (dialogTag) {
            "sort" -> {
                mHelper.setFilePickerRawSort(selectedItemIndex)
                when (selectedItemIndex) {
                    0 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_NAME)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_NORMAL)
                    }
                    1 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_NAME)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_REVERSE)
                    }
                    2 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_LAST_MODIFIED)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_NORMAL)
                    }
                    3 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_LAST_MODIFIED)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_REVERSE)
                    }
                    4 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_SIZE)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_REVERSE)
                    }
                    5 -> {
                        mHelper.setFilePickerSortBy(DialogConfigs.SORT_BY_SIZE)
                        mHelper.setFilePickerSortOrder(DialogConfigs.SORT_ORDER_NORMAL)
                    }
                }
                updateFilePickerSortSummary()
            }
            "installer" -> {
                var installerSet = false
                when (selectedItemIndex) {
                    PreferencesValues.INSTALLER_ROOTLESS -> installerSet = true
                    PreferencesValues.INSTALLER_ROOTED -> {
                        if (!SuShell.getInstance().requestRoot()) {
                            AlertsUtils.showAlert(this, R.string.error, R.string.settings_main_use_root_error)
                            return
                        }
                        installerSet = true
                    }
                    PreferencesValues.INSTALLER_SHIZUKU -> {
                        if (!Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
                            AlertsUtils.showAlert(this, R.string.error, R.string.settings_main_installer_error_shizuku_pre_m)
                            return
                        }

                        if (!Shizuku.pingBinder()) {
                            AlertsUtils.showAlert(this, R.string.error, R.string.settings_main_installer_error_no_shizuku)
                            return
                        }

                        if (!Shizuku.isPreV11() && Shizuku.getVersion() >= 11) {
                            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                                installerSet = true
                            } else {
                                Shizuku.requestPermission(PermissionsUtils.REQUEST_CODE_SHIZUKU)
                            }
                        } else {
                            installerSet = PermissionsUtils.checkAndRequestShizukuPermissions(this)
                        }
                    }
                }
                if (installerSet) {
                    mHelper.setInstaller(selectedItemIndex)
                    updateInstallerSummary()
                }
            }
        }
    }

    override fun onDialogDismissed(dialogTag: String) {
        when (dialogTag) {
            "theme" -> updateThemeSummary()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        getPreferenceManager().getSharedPreferences()!!.unregisterOnSharedPreferenceChangeListener(this)

        if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
            Shizuku.removeRequestPermissionResultListener(this)
        }
    }

    @SuppressLint("ApplySharedPref")
    override fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?) {
        if (key == PreferencesKeys.USE_OLD_INSTALLER) {
            prefs.edit().putBoolean(PreferencesKeys.USE_OLD_INSTALLER, prefs.getBoolean(PreferencesKeys.USE_OLD_INSTALLER, false)).commit()
            Utils.hardRestartApp(requireContext())
        }
    }

    override fun onThemesChosen(tag: String?, lightTheme: Theme.ThemeDescriptor, darkTheme: Theme.ThemeDescriptor) {
        val theme = Theme.getInstance(requireContext())
        theme.setLightTheme(lightTheme)
        theme.setDarkTheme(darkTheme)
    }

    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
        when (requestCode) {
            PermissionsUtils.REQUEST_CODE_SHIZUKU -> {
                if (grantResult == PackageManager.PERMISSION_DENIED)
                    AlertsUtils.showAlert(this, R.string.error, R.string.permissions_required_shizuku)
                else {
                    mHelper.setInstaller(PreferencesValues.INSTALLER_SHIZUKU)
                    updateInstallerSummary()
                }
            }
        }
    }
}
