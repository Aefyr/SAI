package com.aefyr.sai.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.Toast

import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.sai.R
import com.aefyr.sai.adapters.BackupAppDetailsAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.adapters.selection.SimpleKeyStorage
import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.backup2.BackupAppDetails
import com.aefyr.sai.ui.dialogs.BackupDialogFragment
import com.aefyr.sai.ui.dialogs.DeleteBackupConfirmationDialog
import com.aefyr.sai.ui.dialogs.RestoreBackupDialogFragment
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.view.coolbar.Coolbar
import com.aefyr.sai.viewmodels.BackupManageAppViewModel
import com.aefyr.sai.viewmodels.factory.BackupManageAppViewModelFactory

class BackupManageAppFragment : SaiBaseFragment(), BackupAppDetailsAdapter.ActionDelegate {

    private lateinit var mViewModel: BackupManageAppViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = requireArguments().getString(EXTRA_PKG)!!
        mViewModel = ViewModelProvider(this, BackupManageAppViewModelFactory(requireContext(), pkg)).get(BackupManageAppViewModel::class.java)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val coolbar = findViewById<Coolbar>(R.id.coolbar_backup_manage_app)
        findViewById<View>(R.id.ib_close).setOnClickListener { dismiss() }

        val moreOptionsButton = findViewById<ImageButton>(R.id.ib_app_details_menu)
        moreOptionsButton.setOnClickListener { v -> showMenu(v) }

        val recycler = findViewById<RecyclerView>(R.id.rv_backup_app_details)
        recycler.setLayoutManager(LinearLayoutManager(requireContext()))

        val detailsAdapter = BackupAppDetailsAdapter(requireContext(), Selection<String>(SimpleKeyStorage<String>()), this, this)
        recycler.setAdapter(detailsAdapter)

        mViewModel.getDetails().observe(getViewLifecycleOwner()) { details ->
            when (details.state()) {
                BackupAppDetails.State.LOADING -> {
                    coolbar.setTitle(getString(R.string.backup_app_details_loading))
                    detailsAdapter.setDetails(null)
                    moreOptionsButton.setVisibility(View.GONE)
                }
                BackupAppDetails.State.READY -> {
                    coolbar.setTitle(details.app().packageMeta().label)
                    detailsAdapter.setDetails(details)
                    moreOptionsButton.setVisibility(View.VISIBLE)
                }
                BackupAppDetails.State.ERROR -> {
                    detailsAdapter.setDetails(null)
                    moreOptionsButton.setVisibility(View.GONE)
                    Toast.makeText(requireContext(), R.string.backup_app_details_error, Toast.LENGTH_LONG).show()
                    dismiss()
                }
                else -> {}
            }
        }
    }

    private fun showMenu(anchor: View) {
        val popupMenu = PopupMenu(requireContext(), anchor)
        popupMenu.getMenuInflater().inflate(R.menu.app_details, popupMenu.getMenu())

        popupMenu.setOnMenuItemClickListener { menuItem ->
            if (menuItem.getItemId() == R.id.menu_backup_open_app_in_system_settings) {
                openAppInSystemSettings()
            }
            true
        }

        popupMenu.show()
    }

    private fun openAppInSystemSettings() {
        try {
            val settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.Builder().scheme("package").opaquePart(mViewModel.getPackage()).build())
            startActivity(settingsIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open app in system settings", e)
            Toast.makeText(requireContext(), R.string.backup_open_app_in_system_settings_error, Toast.LENGTH_SHORT).show()
        }
    }

    override fun layoutId(): Int {
        return R.layout.fragment_backup_manage_app
    }

    override fun backupApp(backupApp: BackupApp) {
        BackupDialogFragment.newInstance(backupApp.packageMeta()).show(getChildFragmentManager(), null)
    }

    override fun deleteApp(backupApp: BackupApp) {
        val intent = Intent(Intent.ACTION_UNINSTALL_PACKAGE)
        intent.setData(Uri.Builder().scheme("package").opaquePart(backupApp.packageMeta().packageName!!).build())
        startActivity(intent)
    }

    override fun installApp(backupApp: BackupApp) {
        val latestBackup = mViewModel.getLatestBackup()
        if (latestBackup == null)
            return

        RestoreBackupDialogFragment.newInstance(latestBackup.uri(), latestBackup.creationTime()).show(getChildFragmentManager(), null)
    }

    override fun restoreBackup(backup: Backup) {
        RestoreBackupDialogFragment.newInstance(backup.uri(), backup.creationTime()).show(getChildFragmentManager(), null)
    }

    override fun deleteBackup(backup: Backup) {
        DeleteBackupConfirmationDialog.newInstance(backup.storageId(), backup.uri(), backup.creationTime()).show(getChildFragmentManager(), null)
    }

    private fun dismiss() {
        val dismissDelegate = Utils.getParentAs(this, DismissDelegate::class.java)
        if (dismissDelegate == null)
            throw RuntimeException("Host of BackupManageAppFragment must implement BackupManageAppFragment.DismissDelegate")

        dismissDelegate.dismiss(this)
    }

    interface DismissDelegate {

        fun dismiss(fragment: BackupManageAppFragment)

    }

    companion object {
        private const val TAG = "BackupManageAppFragment"

        private const val EXTRA_PKG = "pkg"

        @JvmStatic
        fun newInstance(pkg: String): BackupManageAppFragment {
            val args = Bundle()
            args.putString(EXTRA_PKG, pkg)

            val fragment = BackupManageAppFragment()
            fragment.setArguments(args)

            return fragment
        }
    }
}
