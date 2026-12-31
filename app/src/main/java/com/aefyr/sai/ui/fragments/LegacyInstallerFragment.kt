package com.aefyr.sai.ui.fragments

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Button
import android.widget.ImageButton

import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider

import com.aefyr.sai.R
import com.aefyr.sai.ui.activities.MainActivity
import com.aefyr.sai.ui.activities.PreferencesActivity
import com.aefyr.sai.ui.dialogs.AppInstalledDialogFragment
import com.aefyr.sai.ui.dialogs.ErrorLogDialogFragment
import com.aefyr.sai.ui.dialogs.FilePickerDialogFragment
import com.aefyr.sai.ui.dialogs.InstallationConfirmationDialogFragment
import com.aefyr.sai.ui.dialogs.ThemeSelectionDialogFragment
import com.aefyr.sai.utils.AlertsUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.viewmodels.LegacyInstallerViewModel
import com.github.angads25.filepicker.model.DialogConfigs
import com.github.angads25.filepicker.model.DialogProperties

import java.io.File
import java.util.ArrayList

class LegacyInstallerFragment : InstallerFragment(), FilePickerDialogFragment.OnFilesSelectedListener, InstallationConfirmationDialogFragment.ConfirmationListener {

    private lateinit var mViewModel: LegacyInstallerViewModel
    private lateinit var mButton: Button
    private lateinit var mButtonSettings: ImageButton

    private lateinit var mHelper: PreferencesHelper

    private var mPendingActionViewUri: Uri? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mHelper = PreferencesHelper.getInstance(requireContext())

        mButton = findViewById(R.id.button_install)
        mButtonSettings = findViewById(R.id.ib_settings)

        mViewModel = ViewModelProvider(this).get(LegacyInstallerViewModel::class.java)
        mViewModel.getState().observe(getViewLifecycleOwner()) { state ->
            when (state) {
                LegacyInstallerViewModel.InstallerState.IDLE -> {
                    mButton.setText(R.string.installer_install_apks)
                    mButton.setEnabled(true)
                    setNavigationEnabled(true)
                }
                LegacyInstallerViewModel.InstallerState.INSTALLING -> {
                    mButton.setText(R.string.installer_installation_in_progress)
                    mButton.setEnabled(false)
                    setNavigationEnabled(false)
                }
            }
        }
        mViewModel.getEvents().observe(getViewLifecycleOwner()) { event ->
            if (event.isConsumed())
                return@observe

            val eventData = event.consume() ?: return@observe
            when (eventData[0]) {
                LegacyInstallerViewModel.EVENT_PACKAGE_INSTALLED -> showPackageInstalledAlert(eventData[1])
                LegacyInstallerViewModel.EVENT_INSTALLATION_FAILED -> ErrorLogDialogFragment.newInstance(getString(R.string.installer_installation_failed), eventData[1]).show(getChildFragmentManager(), "installation_error_dialog")
            }
        }

        findViewById<View>(R.id.ib_toggle_theme).setOnClickListener { _ -> ThemeSelectionDialogFragment.newInstance(requireContext()).show(getChildFragmentManager(), "theme_selection_dialog") }
        mButtonSettings.setOnClickListener { _ -> PreferencesActivity.open(requireContext(), PreferencesFragment::class.java, getString(R.string.settings_title)) }

        mButton.setOnClickListener { _ -> checkPermissionsAndPickFiles() }
        mButton.setOnLongClickListener { _ -> pickFilesWithSaf() }
        findViewById<View>(R.id.button_help).setOnClickListener { _ -> AlertsUtils.showAlert(this, R.string.help, R.string.installer_help) }

        val pendingActionViewUri = mPendingActionViewUri
        if (pendingActionViewUri != null) {
            handleActionView(pendingActionViewUri)
            mPendingActionViewUri = null
        }
    }

    override fun handleActionView(uri: Uri) {
        if (!isAdded()) {
            mPendingActionViewUri = uri
            return
        }

        val existingDialog = getChildFragmentManager().findFragmentByTag("installation_confirmation_dialog") as DialogFragment?
        if (existingDialog != null)
            existingDialog.dismiss()
        InstallationConfirmationDialogFragment.newInstance(uri).show(getChildFragmentManager(), "installation_confirmation_dialog")
    }

    private fun checkPermissionsAndPickFiles() {
        if (!PermissionsUtils.checkAndRequestStoragePermissions(this))
            return

        val properties = DialogProperties()
        properties.selection_mode = DialogConfigs.MULTI_MODE
        properties.selection_type = DialogConfigs.FILE_SELECT
        properties.root = Environment.getExternalStorageDirectory()
        properties.offset = File(mHelper.getHomeDirectory())
        properties.extensions = arrayOf("apk", "zip", "apks")
        properties.sortBy = mHelper.getFilePickerSortBy()
        properties.sortOrder = mHelper.getFilePickerSortOrder()

        FilePickerDialogFragment.newInstance(null, getString(R.string.installer_pick_apks), properties).show(getChildFragmentManager(), "dialog_files_picker")
    }

    private fun pickFilesWithSaf(): Boolean {
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT)
        getContentIntent.setType("*/*")
        getContentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        startActivityForResult(Intent.createChooser(getContentIntent, getString(R.string.installer_pick_apks)), REQUEST_CODE_GET_FILES)

        return true
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PermissionsUtils.REQUEST_CODE_STORAGE_PERMISSIONS) {
            if (grantResults.size == 0 || grantResults[0] == PackageManager.PERMISSION_DENIED)
                AlertsUtils.showAlert(this, R.string.error, R.string.permissions_required_storage)
            else
                checkPermissionsAndPickFiles()
        }

    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_GET_FILES) {
            if (resultCode != Activity.RESULT_OK || data == null)
                return

            val dataUri = data.getData()
            if (dataUri != null) {
                mViewModel.installPackagesFromContentProviderZip(dataUri)
                return
            }

            val clipData: ClipData? = data.getClipData()
            if (clipData != null) {
                val apkUris = ArrayList<Uri>(clipData.getItemCount())

                for (i in 0 until clipData.getItemCount())
                    apkUris.add(clipData.getItemAt(i).getUri())

                mViewModel.installPackagesFromContentProviderUris(apkUris)
            }
        }
    }

    private fun showPackageInstalledAlert(packageName: String) {
        AppInstalledDialogFragment.newInstance(packageName).show(getChildFragmentManager(), "dialog_app_installed")
    }

    private fun setNavigationEnabled(enabled: Boolean) {
        (requireActivity() as MainActivity).setNavigationEnabled(enabled)

        mButtonSettings.setEnabled(enabled)
        mButtonSettings.animate()
                .alpha(if (enabled) 1f else 0.4f)
                .setDuration(300)
                .start()
    }

    override fun onFilesSelected(tag: String?, files: List<File>) {
        if (files.size == 1 && (files[0].getName().endsWith(".zip") || files[0].getName().endsWith(".apks"))) {
            mViewModel.installPackagesFromZip(files[0])
            return
        }

        for (f in files) {
            if (!f.getName().endsWith(".apk")) {
                AlertsUtils.showAlert(this, R.string.error, R.string.installer_error_mixed_extensions)
                return
            }
        }

        mViewModel.installPackages(files)
    }

    override fun onConfirmed(apksFileUri: Uri) {
        mViewModel.installPackagesFromContentProviderZip(apksFileUri)
    }

    override fun layoutId(): Int {
        return R.layout.fragment_installer
    }

    companion object {
        private const val REQUEST_CODE_GET_FILES = 337
    }
}
