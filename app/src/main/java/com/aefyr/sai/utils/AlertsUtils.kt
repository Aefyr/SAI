package com.aefyr.sai.utils

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment

class AlertsUtils {

    companion object {

        @JvmStatic
        fun showAlert(a: AppCompatActivity, @StringRes title: Int, @StringRes message: Int) {
            showAlert(a, a.getText(title), a.getText(message))
        }

        @JvmStatic
        fun showAlert(a: AppCompatActivity, title: CharSequence, message: CharSequence) {
            SimpleAlertDialogFragment.newInstance(title, message).show(a.getSupportFragmentManager(), "dialog_alert")
        }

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
