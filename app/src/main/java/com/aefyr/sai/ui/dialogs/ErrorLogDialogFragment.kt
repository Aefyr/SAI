package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast

import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R
import com.aefyr.sai.utils.Utils


class ErrorLogDialogFragment : DialogFragment() {
    private var mTitle: CharSequence? = null
    private var mLog: CharSequence? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mTitle = args.getCharSequence(ARG_TITLE, "title")
        mLog = args.getCharSequence(ARG_LOG, "log")
    }

    @NonNull
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
            .setTitle(mTitle)
            .setMessage(mLog)
            .setPositiveButton(R.string.ok, null)
            .setNeutralButton(R.string.copy2) { d, w ->
                Utils.copyTextToClipboard(requireContext(), mLog!!)
                Toast.makeText(getContext(), R.string.copied, Toast.LENGTH_SHORT).show()
                dismiss()
            }
            .create()
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_LOG = "log"

        @JvmStatic
        fun newInstance(title: CharSequence, errorLog: CharSequence): ErrorLogDialogFragment {
            val fragment = ErrorLogDialogFragment()
            val args = Bundle()
            args.putCharSequence(ARG_TITLE, title)
            args.putCharSequence(ARG_LOG, errorLog)
            fragment.setArguments(args)
            return fragment
        }
    }
}
