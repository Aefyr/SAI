package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle

import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R

class SimpleAlertDialogFragment : DialogFragment() {
    private var mTitle: CharSequence? = null
    private var mMessage: CharSequence? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mTitle = args.getCharSequence(ARG_TITLE, "title")
        mMessage = args.getCharSequence(ARG_MESSAGE, "message")
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext()).setTitle(mTitle).setMessage(mMessage).setPositiveButton(R.string.ok, null).create()
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        var parent: Any? = getParentFragment()
        if (parent == null)
            parent = requireActivity()

        val tag = getTag()
        if (parent is OnDismissListener && tag != null)
            parent.onDialogDismissed(tag)

    }

    interface OnDismissListener {

        fun onDialogDismissed(dialogTag: String)

    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"

        @JvmStatic
        fun newInstance(c: Context, @StringRes title: Int, @StringRes message: Int): SimpleAlertDialogFragment {
            return newInstance(c.getText(title), c.getText(message))
        }

        @JvmStatic
        fun newInstance(title: CharSequence?, message: CharSequence?): SimpleAlertDialogFragment {
            val fragment = SimpleAlertDialogFragment()
            val args = Bundle()
            args.putCharSequence(ARG_TITLE, title)
            args.putCharSequence(ARG_MESSAGE, message)
            fragment.setArguments(args)
            return fragment
        }
    }
}
