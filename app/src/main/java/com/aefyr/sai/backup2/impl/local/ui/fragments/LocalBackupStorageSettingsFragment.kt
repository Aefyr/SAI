package com.aefyr.sai.backup2.impl.local.ui.fragments

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.aefyr.sai.R
import com.aefyr.sai.backup2.impl.local.LocalBackupStorageProvider
import com.aefyr.sai.backup2.impl.local.prefs.LocalBackupStoragePrefConstants
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.ui.dialogs.NameFormatBuilderDialogFragment
import com.aefyr.sai.ui.dialogs.UriDirectoryPickerDialogFragment
import com.aefyr.sai.utils.BackupNameFormat
import java.util.Objects

class LocalBackupStorageSettingsFragment : PreferenceFragmentCompat(),
    UriDirectoryPickerDialogFragment.OnDirectoryPickedListener,
    NameFormatBuilderDialogFragment.OnFormatBuiltListener {

    private lateinit var mBackupNameFormatPref: Preference
    private lateinit var mBackupDirPref: Preference

    private lateinit var mProvider: LocalBackupStorageProvider

    private lateinit var mDemoMeta: PackageMeta

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setDividerHeight(0)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        mProvider = LocalBackupStorageProvider.getInstance(requireContext())
        mDemoMeta = Objects.requireNonNull(PackageMeta.forPackage(requireContext(), requireContext().getPackageName()))!!

        val prefManager: PreferenceManager = getPreferenceManager()
        prefManager.setSharedPreferencesName(LocalBackupStoragePrefConstants.PREFS_NAME)

        addPreferencesFromResource(R.xml.preferences_lbs)

        mBackupNameFormatPref = findPreference<Preference>("backup_file_name_format")!!
        updateBackupNameFormatSummary()
        mBackupNameFormatPref.setOnPreferenceClickListener { _ ->
            NameFormatBuilderDialogFragment.newInstance(mProvider.getBackupNameFormat()).show(getChildFragmentManager(), "backup_name_format_builder")
            true
        }

        mBackupDirPref = findPreference<Preference>(LocalBackupStoragePrefConstants.KEY_BACKUP_DIR_URI)!!
        updateBackupDirSummary()
        mBackupDirPref.setOnPreferenceClickListener { _ ->
            UriDirectoryPickerDialogFragment.newInstance(requireContext()).show(getChildFragmentManager(), "backup_dir")
            true
        }
    }

    private fun updateBackupNameFormatSummary() {
        mBackupNameFormatPref.setSummary(getString(R.string.settings_main_backup_file_name_format_summary, BackupNameFormat.format(mProvider.getBackupNameFormat(), mDemoMeta)))
    }

    private fun updateBackupDirSummary() {
        mBackupDirPref.setSummary(getString(R.string.settings_main_backup_backup_dir_summary, mProvider.getBackupDirUri()))
    }

    override fun onDirectoryPicked(tag: String?, dirUri: Uri) {
        if (tag == null)
            return

        when (tag) {
            "backup_dir" -> {
                mProvider.setBackupDirUri(dirUri)
                updateBackupDirSummary()
            }
        }
    }

    override fun onFormatBuilt(tag: String?, format: String) {
        if (tag == null)
            return

        when (tag) {
            "backup_name_format_builder" -> {
                mProvider.setBackupNameFormat(format)
                updateBackupNameFormatSummary()
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(): LocalBackupStorageSettingsFragment {
            return LocalBackupStorageSettingsFragment()
        }
    }
}
