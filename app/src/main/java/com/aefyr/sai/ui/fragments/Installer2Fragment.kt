package com.aefyr.sai.ui.fragments

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast

import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.sai.R
import com.aefyr.sai.adapters.SaiPiSessionsAdapter
import com.aefyr.sai.ui.dialogs.AppInstalledDialogFragment
import com.aefyr.sai.ui.dialogs.DarkLightThemeSelectionDialogFragment
import com.aefyr.sai.ui.dialogs.DonationSuggestionDialogFragment
import com.aefyr.sai.ui.dialogs.ErrorLogDialogFragment2
import com.aefyr.sai.ui.dialogs.FilePickerDialogFragment
import com.aefyr.sai.ui.dialogs.InstallationConfirmationDialogFragment
import com.aefyr.sai.ui.dialogs.InstallerXDialogFragment
import com.aefyr.sai.ui.dialogs.ThemeSelectionDialogFragment
import com.aefyr.sai.ui.recycler.RecyclerPaddingDecoration
import com.aefyr.sai.utils.AlertsUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.utils.saf.SafUtils
import com.aefyr.sai.viewmodels.InstallerViewModel
import com.github.angads25.filepicker.model.DialogConfigs
import com.github.angads25.filepicker.model.DialogProperties
import com.tomergoldst.tooltips.ToolTip
import com.tomergoldst.tooltips.ToolTipsManager

import java.io.File
import java.util.ArrayList
import java.util.Collections

class Installer2Fragment : InstallerFragment(), FilePickerDialogFragment.OnFilesSelectedListener, InstallationConfirmationDialogFragment.ConfirmationListener, SaiPiSessionsAdapter.ActionDelegate {

    private lateinit var mViewModel: InstallerViewModel

    private lateinit var mSessionsRecycler: RecyclerView
    private lateinit var mPlaceholderContainer: ViewGroup

    private lateinit var mHelper: PreferencesHelper

    private var mPendingActionViewUri: Uri? = null

    private var mToolTipsManager: ToolTipsManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mHelper = PreferencesHelper.getInstance(requireContext())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mPlaceholderContainer = findViewById<ViewGroup>(R.id.container_installer_placeholder)

        mSessionsRecycler = findViewById<RecyclerView>(R.id.rv_installer_sessions)
        mSessionsRecycler.setLayoutManager(LinearLayoutManager(requireContext()))

        val sessionsAdapter = SaiPiSessionsAdapter(requireContext())
        sessionsAdapter.setActionsDelegate(this)

        mSessionsRecycler.setAdapter(sessionsAdapter)
        mSessionsRecycler.addItemDecoration(RecyclerPaddingDecoration(0, requireContext().getResources().getDimensionPixelSize(R.dimen.installer_sessions_recycler_top_padding), 0, requireContext().getResources().getDimensionPixelSize(R.dimen.installer_sessions_recycler_bottom_padding)))

        mViewModel = ViewModelProvider(this).get(InstallerViewModel::class.java)
        mViewModel.getEvents().observe(getViewLifecycleOwner()) { event ->
            if (event.isConsumed())
                return@observe

            //For some reason this observer gets called after state save on some devices
            if (isStateSaved())
                return@observe

            if (event.type() == InstallerViewModel.EVENT_PACKAGE_INSTALLED)
                DonationSuggestionDialogFragment.showIfNeeded(requireContext(), getChildFragmentManager())

            if (!mHelper.showInstallerDialogs()) {
                event.consume<Any>()
                return@observe
            }

            when (event.type()) {
                InstallerViewModel.EVENT_PACKAGE_INSTALLED -> showPackageInstalledAlert(event.consume<String>()!!)
                InstallerViewModel.EVENT_INSTALLATION_FAILED -> {
                    val errors = event.consume<Array<String>>()!!
                    ErrorLogDialogFragment2.newInstance(getString(R.string.installer_installation_failed), errors[0], errors[1], false).show(getChildFragmentManager(), "installation_error_dialog")
                }
            }
        }
        mViewModel.getSessions().observe(getViewLifecycleOwner()) { sessions ->
            setPlaceholderShown(sessions.size == 0)
            sessionsAdapter.setData(sessions)
        }

        findViewById<View>(R.id.ib_toggle_theme).setOnClickListener { v ->
            if (Theme.getInstance(requireContext()).getThemeMode() == Theme.Mode.AUTO_LIGHT_DARK) {
                DarkLightThemeSelectionDialogFragment.newInstance(DarkLightThemeSelectionDialogFragment.MODE_APPLY).show(getChildFragmentManager(), null)
            } else {
                ThemeSelectionDialogFragment.newInstance(requireContext()).show(getChildFragmentManager(), "theme_selection_dialog")
            }
        }
        findViewById<View>(R.id.ib_help).setOnClickListener { v -> AlertsUtils.showAlert(this, R.string.help, R.string.installer_help) }

        val installButtton = findViewById<Button>(R.id.button_install)
        installButtton.setOnClickListener { v ->
            if (mHelper.isInstallerXEnabled())
                openInstallerXDialog(null)
            else
                checkPermissionsAndPickFiles()
        }
        installButtton.setOnLongClickListener { v ->
            if (mHelper.isInstallerXEnabled())
                openInstallerXDialog(null)
            else
                pickFilesWithSaf()

            true
        }

        if (mHelper.shouldShowSafTip()) {
            val toolTipsManager = ToolTipsManager { _, _, byUser ->
                if (byUser)
                    mHelper.setSafTipShown()
            }
            mToolTipsManager = toolTipsManager

            val tooltip = ToolTip.Builder(requireContext(), installButtton, view as ViewGroup, getText(R.string.installer_saf_tip), ToolTip.POSITION_ABOVE)
                .setBackgroundColor(Utils.getThemeColor(requireContext(), androidx.appcompat.R.attr.colorAccent))
                .setTextAppearance(R.style.SAITooltipTextAppearance)
                .setGravity(ToolTip.GRAVITY_CENTER)
                .build()

            installButtton.post { toolTipsManager.show(tooltip) }
        }

        val pendingActionViewUri = mPendingActionViewUri
        if (pendingActionViewUri != null) {
            handleActionView(pendingActionViewUri)
            mPendingActionViewUri = null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        val toolTipsManager = mToolTipsManager
        if (toolTipsManager != null)
            toolTipsManager.dismissAll()

    }

    override fun handleActionView(uri: Uri) {
        if (!isAdded()) {
            mPendingActionViewUri = uri
            return
        }

        if (mHelper.isInstallerXEnabled()) {
            openInstallerXDialog(uri)
        } else {
            val existingDialog = getChildFragmentManager().findFragmentByTag("installation_confirmation_dialog") as DialogFragment?
            if (existingDialog != null)
                existingDialog.dismiss()

            InstallationConfirmationDialogFragment.newInstance(uri).show(getChildFragmentManager(), "installation_confirmation_dialog")
        }

    }

    private fun setPlaceholderShown(shown: Boolean) {
        if (shown) {
            mPlaceholderContainer.setVisibility(View.VISIBLE)
            mSessionsRecycler.setVisibility(View.GONE)
        } else {
            mPlaceholderContainer.setVisibility(View.GONE)
            mSessionsRecycler.setVisibility(View.VISIBLE)
        }
    }

    private fun openInstallerXDialog(apkSourceUri: Uri?) {
        val existingDialog = getChildFragmentManager().findFragmentByTag("installerx_dialog") as DialogFragment?
        if (existingDialog != null)
            existingDialog.dismiss()

        InstallerXDialogFragment.newInstance(apkSourceUri, null).show(getChildFragmentManager(), "installerx_dialog")
    }

    private fun checkPermissionsAndPickFiles() {
        if (!PermissionsUtils.checkAndRequestStoragePermissions(this))
            return

        val properties = DialogProperties()
        properties.selection_mode = DialogConfigs.MULTI_MODE
        properties.selection_type = DialogConfigs.FILE_SELECT
        properties.root = Environment.getExternalStorageDirectory()
        properties.offset = File(mHelper.getHomeDirectory())
        properties.extensions = arrayOf("apk", "zip", "apks", "xapk", "apkm")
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

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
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

            //TODO support multiple .apks files here
            val dataUri = data.getData()
            if (dataUri != null) {
                mViewModel.installPackagesFromContentProviderZip(dataUri)
                return
            }

            val clipData = data.getClipData()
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

    override fun onFilesSelected(tag: String?, files: List<File>) {
        if (files.size == 0 || !ensureExtensionsConsistency(files)) {
            AlertsUtils.showAlert(this, R.string.error, R.string.installer_error_installer2_mixed_extensions_internal)
            return
        }

        val extension = Utils.getExtension(files[0].getName())

        if ("apks" == extension || "zip" == extension || "xapk" == extension || "apkm" == extension) {
            mViewModel.installPackagesFromZip(files)
        } else if ("apk" == extension) {
            mViewModel.installPackages(files)
        } else {
            AlertsUtils.showAlert(this, R.string.error, R.string.installer_error_installer2_mixed_extensions_internal)
        }
    }

    private fun ensureExtensionsConsistency(files: List<File>): Boolean {
        val firstFileExtension = Utils.getExtension(files[0].getName())
        if (firstFileExtension == null)
            return false

        for (i in 1 until files.size) {
            if (!files[i].getName().endsWith(firstFileExtension))
                return false
        }

        return true
    }

    override fun onConfirmed(apksFileUri: Uri) {
        val fileName = SafUtils.getFileNameFromContentUri(requireContext(), apksFileUri)
        if (fileName == null) {
            Log.w(TAG, String.format("Unable to get file name from uri %s, assuming it's a .apks file", apksFileUri.toString()))
            mViewModel.installPackagesFromContentProviderZip(apksFileUri)
            return
        }

        val fileExtension = Utils.getExtension(fileName)
        if (fileExtension == null) {
            Log.w(TAG, String.format("Unable to get extension from uri %s, assuming it's a .apks file", apksFileUri.toString()))
            mViewModel.installPackagesFromContentProviderZip(apksFileUri)
            return
        }

        when (fileExtension.lowercase()) {
            "apks" -> mViewModel.installPackagesFromContentProviderZip(apksFileUri)
            "apk" -> mViewModel.installPackagesFromContentProviderUris(Collections.singletonList(apksFileUri))
            else -> {
                Log.w(TAG, String.format("Uri %s has unexpected extension - %s, assuming it's a .apks file", apksFileUri.toString(), fileExtension))
                mViewModel.installPackagesFromContentProviderZip(apksFileUri)
            }
        }
    }

    protected override fun layoutId(): Int {
        return R.layout.fragment_installer2
    }

    override fun launchApp(packageName: String) {
        try {
            val pm = requireContext().getPackageManager()
            val appLaunchIntent = requireNotNull(pm.getLaunchIntentForPackage(packageName))
            appLaunchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(appLaunchIntent)
        } catch (e: Exception) {
            Log.w("SAI", e)
            Toast.makeText(requireContext(), R.string.installer_unable_to_launch_app, Toast.LENGTH_SHORT).show()
        }
    }

    override fun showError(shortError: String, fullError: String) {
        ErrorLogDialogFragment2.newInstance(getString(R.string.installer_installation_failed), shortError, fullError, false).show(getChildFragmentManager(), "installation_error_dialog")
    }

    companion object {
        private const val TAG = "Installer2Fragment"

        private const val REQUEST_CODE_GET_FILES = 337
    }
}
