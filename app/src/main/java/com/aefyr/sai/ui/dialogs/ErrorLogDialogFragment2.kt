package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R
import com.aefyr.sai.utils.Utils

class ErrorLogDialogFragment2 : DialogFragment() {
    private var mTitle: CharSequence? = null
    private var mErrorMessage: CharSequence? = null
    private var mFullError: CharSequence? = null
    private var mDisplayFullError: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mTitle = args.getCharSequence(ARG_TITLE, "title")
        mErrorMessage = args.getCharSequence(ARG_ERROR_MESSAGE, "error")
        mFullError = args.getCharSequence(ARG_ERROR_FULL, "full")
        mDisplayFullError = args.getBoolean(ARG_DISPLAY_FULL_ERROR, false)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
                .setTitle(mTitle)
                .setMessage(if (mDisplayFullError) mFullError else mErrorMessage)
                .setPositiveButton(R.string.ok, null)

        if (mDisplayFullError) {
            builder.setNeutralButton(R.string.copy2) { _, _ ->
                Utils.copyTextToClipboard(requireContext(), mFullError!!)
                Toast.makeText(requireContext(), R.string.copied, Toast.LENGTH_SHORT).show()
                dismiss()
            }
        } else {
            builder.setNeutralButton(R.string.installer_show_full_error) { _, _ ->
                newInstance(mTitle, mErrorMessage, mFullError, true).show(getParentFragmentManager(), getTag())
                dismiss()
            }
        }

        return builder.create()

    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_ERROR_MESSAGE = "error_message"
        private const val ARG_ERROR_FULL = "error_full"
        private const val ARG_DISPLAY_FULL_ERROR = "display_full_error"

        @JvmStatic
        fun newInstance(title: CharSequence?, errorMessage: CharSequence?, fullError: CharSequence?, displayFullError: Boolean): ErrorLogDialogFragment2 {
            val fragment = ErrorLogDialogFragment2()

            val args = Bundle()
            args.putCharSequence(ARG_TITLE, title)
            args.putCharSequence(ARG_ERROR_MESSAGE, errorMessage)
            args.putCharSequence(ARG_ERROR_FULL, fullError)
            args.putBoolean(ARG_DISPLAY_FULL_ERROR, displayFullError)
            fragment.setArguments(args)

            return fragment
        }
    }
}
