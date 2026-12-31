package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings

import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager

import com.aefyr.sai.R
import com.aefyr.sai.utils.PreferencesKeys


class MiuiWarningDialogFragment : DialogFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCancelable(false)
    }

    @NonNull
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.installer_miui_warning_title)
            .setMessage(R.string.installer_miui_warning_message)
            .setPositiveButton(R.string.installer_miui_warning_open_dev_settings) { d, w ->
                PreferenceManager.getDefaultSharedPreferences(requireContext()).edit().putBoolean(PreferencesKeys.MIUI_WARNING_SHOWN, true).apply()

                try {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                } catch (e: Exception) {
                    SimpleAlertDialogFragment.newInstance(getString(R.string.error), getString(R.string.installer_miui_warning_oof)).show(getParentFragmentManager(), "alert_oof")
                }

                dismiss()
            }
            .create()
    }
}
