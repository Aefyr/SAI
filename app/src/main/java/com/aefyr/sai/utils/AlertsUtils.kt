package com.aefyr.sai.utils

import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment

class AlertsUtils {

    companion object {

        @JvmStatic
        fun showAlert(f: Fragment, @StringRes title: Int, @StringRes message: Int) {
            showAlert(f, f.getText(title), f.getText(message))
        }

        @JvmStatic
        fun showAlert(f: Fragment, title: CharSequence, message: CharSequence) {
            SimpleAlertDialogFragment.newInstance(title, message).show(f.getChildFragmentManager(), "dialog_alert")
        }
    }
}
