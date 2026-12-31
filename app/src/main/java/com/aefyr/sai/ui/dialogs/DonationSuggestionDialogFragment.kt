package com.aefyr.sai.ui.dialogs

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.fragment.app.FragmentManager
import androidx.preference.PreferenceManager

import com.aefyr.sai.R
import com.aefyr.sai.billing.DefaultBillingManager
import com.aefyr.sai.billing.DonationStatus
import com.aefyr.sai.ui.activities.DonateActivity
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment

class DonationSuggestionDialogFragment : BaseBottomSheetDialogFragment() {

    protected override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_donation_suggestion, container, false)
    }

    protected override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onContentViewCreated(view, savedInstanceState)

        setCancelable(false)

        setTitle(R.string.donate_dialog_title)

        getNegativeButton().setText(R.string.donate_dialog_close)
        getNegativeButton().setOnClickListener { setShownAndDismiss() }

        getPositiveButton().setText(R.string.donate_dialog_go_to_donate_page)
        getPositiveButton().setOnClickListener {
            DonateActivity.start(requireContext())
            setShownAndDismiss()
        }
    }

    private fun setShownAndDismiss() {
        val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        prefs.edit().putBoolean(KEY_SHOWN, true).apply()
        dismiss()
    }

    companion object {
        private const val KEY_SHOWN = "donation_suggestion_dialog_shown"

        @JvmStatic
        fun showIfNeeded(context: Context, fragmentManager: FragmentManager) {
            if (DefaultBillingManager.getInstance(context).getDonationStatus().getValue() == DonationStatus.DONATED)
                return

            val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            if (!prefs.getBoolean(KEY_SHOWN, false))
                DonationSuggestionDialogFragment().show(fragmentManager, null)
        }
    }
}
