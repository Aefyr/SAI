package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle

import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager

import com.aefyr.sai.R

class OneTimeWarningDialogFragment : DialogFragment() {
    private var mTitle: CharSequence? = null
    private var mMessage: CharSequence? = null
    private var mTag: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            throw IllegalStateException("Arguments mustn't be null")

        mTitle = args.getCharSequence(ARG_TITLE, "title")
        mMessage = args.getCharSequence(ARG_MESSAGE, "message")
        mTag = args.getString(ARG_TAG)

        setCancelable(false)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
                .setTitle(mTitle)
                .setMessage(mMessage)
                .setPositiveButton(R.string.dont_show_again) { _, _ -> requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(mTag!!, true).apply() }
                .create()
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"
        private const val ARG_TAG = "tag"
        private const val PREFS_NAME = "one_time_warnings"

        /**
         * @param tag unique tag for this warning
         */
        @JvmStatic
        fun showIfNeeded(context: Context, fragmentManager: FragmentManager, @StringRes title: Int, @StringRes message: Int, tag: String) {
            showIfNeeded(context, fragmentManager, context.getText(title), context.getText(message), tag)
        }

        /**
         * @param tag unique tag for this warning
         */
        @JvmStatic
        fun showIfNeeded(context: Context, fragmentManager: FragmentManager, title: CharSequence?, message: CharSequence?, tag: String) {
            val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getBoolean(tag, false))
                return

            newInstance(title, message, tag).show(fragmentManager, null)
        }

        /**
         * @param tag unique tag for this warning
         */
        private fun newInstance(title: CharSequence?, message: CharSequence?, tag: String): OneTimeWarningDialogFragment {
            val args = Bundle()
            args.putCharSequence(ARG_TITLE, title)
            args.putCharSequence(ARG_MESSAGE, message)
            args.putString(ARG_TAG, tag)

            val fragment = OneTimeWarningDialogFragment()
            fragment.setArguments(args)
            return fragment
        }
    }
}
