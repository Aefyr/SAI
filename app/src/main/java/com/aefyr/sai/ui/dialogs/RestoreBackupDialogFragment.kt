package com.aefyr.sai.ui.dialogs

import androidx.core.os.BundleCompat
import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R
import com.aefyr.sai.backup2.impl.DefaultBackupManager

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RestoreBackupDialogFragment : DialogFragment() {

    private var mBackupUri: Uri? = null
    private var mTimestamp: Long = 0

    private val mBackupTimeSdf: SimpleDateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = requireArguments()
        mBackupUri = BundleCompat.getParcelable(args, ARG_BACKUP_URI, Uri::class.java)
        mTimestamp = args.getLong(ARG_TIMESTAMP)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
                .setMessage(getString(R.string.backup_restore_backup_prompt, mBackupTimeSdf.format(Date(mTimestamp))))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok) { _, _ ->
                    DefaultBackupManager.getInstance(requireContext()).restoreBackup(mBackupUri!!)
                    Toast.makeText(requireContext(), R.string.backup_restore_backup_hint, Toast.LENGTH_SHORT).show()
                }.create()
    }

    companion object {
        private const val ARG_BACKUP_URI = "backup_uri"
        private const val ARG_TIMESTAMP = "timestamp"

        @JvmStatic
        fun newInstance(backupUri: Uri?, timestamp: Long): RestoreBackupDialogFragment {

            val args = Bundle()
            args.putParcelable(ARG_BACKUP_URI, backupUri)
            args.putLong(ARG_TIMESTAMP, timestamp)

            val dialog = RestoreBackupDialogFragment()
            dialog.setArguments(args)

            return dialog
        }
    }
}
