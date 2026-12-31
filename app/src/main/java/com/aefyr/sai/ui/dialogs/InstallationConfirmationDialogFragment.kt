package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R
import com.aefyr.sai.utils.Logs

class InstallationConfirmationDialogFragment : DialogFragment() {

    interface ConfirmationListener {
        fun onConfirmed(uri: Uri)
    }

    private var mApksFileUri: Uri? = null

    private var mListener: ConfirmationListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return
        mApksFileUri = args.getParcelable<Uri>(ARG_APKS_FILE)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
                .setMessage(getString(R.string.installer_installation_confirmation, getFileNameFromUri(mApksFileUri!!)))
                .setPositiveButton(R.string.yes) { _, _ ->
                    mListener!!.onConfirmed(mApksFileUri!!)
                    dismiss()
                }
                .setNegativeButton(R.string.cancel) { _, _ -> dismiss() }
                .create()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        try {
            if (getParentFragment() != null)
                mListener = getParentFragment() as ConfirmationListener
            else
                mListener = getActivity() as ConfirmationListener
        } catch (e: Exception) {
            throw IllegalStateException("Activity/Fragment that uses InstallationConfirmationDialogFragment must implement InstallationConfirmationDialogFragment.ConfirmationListener")
        }
    }

    private fun getFileNameFromUri(uri: Uri): String {
        if (uri.getPath() == null)
            return "???"

        val pathParts = uri.getPath()!!.split("/")
        val fallbackName = pathParts[pathParts.size - 1]

        var cursor: Cursor? = null
        try {
            cursor = requireContext().getContentResolver().query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
            if (cursor == null)
                return fallbackName

            cursor.moveToFirst()
            val name = cursor.getString(0)

            if (name == null)
                return fallbackName

            return name
        } catch (e: Exception) {
            Log.w("InstallConfirmDialog", "Unable to get apk file name from uri", e)
            Logs.logException(e)
            return fallbackName
        } finally {
            cursor?.close()
        }
    }

    companion object {
        private const val ARG_APKS_FILE = "file"

        @JvmStatic
        fun newInstance(apksFileUri: Uri?): InstallationConfirmationDialogFragment {
            val fragment = InstallationConfirmationDialogFragment()

            val args = Bundle()
            args.putParcelable(ARG_APKS_FILE, apksFileUri)

            fragment.setArguments(args)
            return fragment
        }
    }
}
