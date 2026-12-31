package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.Button

import androidx.annotation.NonNull
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider

import com.aefyr.sai.R
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.viewmodels.BatchBackupDialogViewModel
import com.aefyr.sai.viewmodels.factory.BatchBackupDialogViewModelFactory

import java.util.ArrayList

class BatchBackupDialogFragment : DialogFragment() {

    private lateinit var mViewModel: BatchBackupDialogViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCancelable(false)

        val args = getArguments()
        var packages: ArrayList<String>? = null
        if (args != null) {
            packages = args.getStringArrayList(ARG_PACKAGES)
        }

        mViewModel = ViewModelProvider(this, BatchBackupDialogViewModelFactory(requireContext().getApplicationContext(), packages)).get(BatchBackupDialogViewModel::class.java)
        mViewModel.getIsBackupEnqueued().observe(this) { isBackupEnqueued ->
            if (isBackupEnqueued == true) {

                val listener = Utils.getParentAs(this, OnBatchBackupEnqueuedListener::class.java)
                if (listener != null)
                    listener.onBatchBackupEnqueued(getTag())

                dismiss()
            }

        }
    }

    @NonNull
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val alertDialog = AlertDialog.Builder(requireContext())
            .setMessage(getExportPromptText())
            .setPositiveButton(R.string.yes, null)
            .setNegativeButton(R.string.cancel, null)
            .create()

        alertDialog.setOnShowListener { bindDialog(alertDialog) }

        return alertDialog
    }

    private fun bindDialog(dialog: AlertDialog) {
        val positiveButton: Button = dialog.getButton(Dialog.BUTTON_POSITIVE)
        val negativeButton: Button = dialog.getButton(Dialog.BUTTON_NEGATIVE)

        positiveButton.setOnClickListener { v ->
            enqueueBackup()
        }

        mViewModel.getIsPreparing().observe(this) { isPreparing ->
            positiveButton.setVisibility(if (isPreparing == true) View.GONE else View.VISIBLE)
            negativeButton.setVisibility(if (isPreparing == true) View.GONE else View.VISIBLE)

            dialog.setMessage(if (isPreparing == true) getString(R.string.backup_preparing) else getExportPromptText())
        }
    }

    private fun enqueueBackup() {
        mViewModel.enqueueBackup()
    }

    private fun getExportPromptText(): String {
        return if (mViewModel.getApkCount() <= 0) getString(R.string.backup_export_all_splits_prompt) else getString(R.string.backup_export_selected_apps_prompt, mViewModel.getApkCount())
    }

    interface OnBatchBackupEnqueuedListener {

        fun onBatchBackupEnqueued(dialogTag: String?)

    }

    companion object {
        private const val ARG_PACKAGES = "packages"

        /**
         * Create a [BatchBackupDialogFragment] that will prompt user to backup all split APKs on device
         *
         * @return
         */
        @JvmStatic
        fun newInstance(): BatchBackupDialogFragment {
            return BatchBackupDialogFragment()
        }

        /**
         * Create a [BatchBackupDialogFragment] that will prompt user to backup all apps passed in `packages`
         *
         * @param packages app packages to backup
         * @return
         */
        @JvmStatic
        fun newInstance(packages: ArrayList<String>): BatchBackupDialogFragment {
            val args = Bundle()
            args.putStringArrayList(ARG_PACKAGES, packages)

            val dialog = BatchBackupDialogFragment()
            dialog.setArguments(args)

            return dialog
        }
    }
}
