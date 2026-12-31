package com.aefyr.sai.ui.dialogs

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment

import com.aefyr.sai.R
import com.aefyr.sai.utils.AlertsUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.Utils
import com.github.angads25.filepicker.model.DialogConfigs
import com.github.angads25.filepicker.model.DialogProperties

import java.io.File

class UriDirectoryPickerDialogFragment : SingleChoiceListDialogFragment(), FilePickerDialogFragment.OnFilesSelectedListener {

    private var mPendingFilePicker: FilePickerDialogFragment? = null

    override fun deliverSelectionResult(tag: String?, selectedItemIndex: Int) {
        when (selectedItemIndex) {
            0 -> {
                val properties = DialogProperties()
                properties.selection_mode = DialogConfigs.SINGLE_MODE
                properties.selection_type = DialogConfigs.DIR_SELECT
                properties.root = Environment.getExternalStorageDirectory()

                openFilePicker(FilePickerDialogFragment.newInstance("backup_dir", getString(R.string.settings_main_pick_dir), properties))
            }
            1 -> {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                startActivityForResult(Intent.createChooser(intent, getString(R.string.installer_pick_apks)), REQUEST_CODE_SELECT_BACKUP_DIR)
            }
        }
    }

    private fun openFilePicker(filePicker: FilePickerDialogFragment) {
        if (!PermissionsUtils.checkAndRequestStoragePermissions(this)) {
            mPendingFilePicker = filePicker
            return
        }
        filePicker.show(getChildFragmentManager(), null)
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
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_SELECT_BACKUP_DIR) {
            if (resultCode != Activity.RESULT_OK)
                return

            val resultData = requireNotNull(data)
            val backupDirUri = requireNotNull(resultData.getData())
            requireContext().getContentResolver().takePersistableUriPermission(backupDirUri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

            onDirectoryPicked(backupDirUri)
        }
    }

    private fun onDirectoryPicked(dirUri: Uri) {
        val listener = Utils.getParentAs(this, OnDirectoryPickedListener::class.java)
        if (listener != null)
            listener.onDirectoryPicked(getTag(), dirUri)

        dismiss()
    }

    override fun onFilesSelected(tag: String?, files: List<File>) {
        when (tag) {
            "backup_dir" -> onDirectoryPicked(Uri.Builder()
                .scheme("file")
                .path(files[0].getAbsolutePath())
                .build())
        }
    }

    interface OnDirectoryPickedListener {

        fun onDirectoryPicked(tag: String?, dirUri: Uri)

    }

    companion object {
        private const val REQUEST_CODE_SELECT_BACKUP_DIR = 1334

        @JvmStatic
        fun newInstance(context: Context): UriDirectoryPickerDialogFragment {
            val fragment = UriDirectoryPickerDialogFragment()

            val args = Bundle()
            args.putParcelable(SingleChoiceListDialogFragment.ARG_PARAMS, SingleChoiceListDialogFragment.DialogParams(context.getText(R.string.settings_main_backup_backup_dir_dialog), R.array.backup_dir_selection_methods))
            fragment.setArguments(args)

            return fragment
        }
    }
}
