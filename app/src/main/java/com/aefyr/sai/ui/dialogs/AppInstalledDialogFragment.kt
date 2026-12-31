package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Log

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.R

class AppInstalledDialogFragment : DialogFragment() {
    private var mPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mPackage = args.getString(ARG_PACKAGE, "")
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        var appLabel: String? = null
        var appLaunchIntent: Intent? = null

        try {
            val pm = requireContext().getPackageManager()
            val appInfo: ApplicationInfo = pm.getApplicationInfo(mPackage!!, 0)
            appLabel = pm.getApplicationLabel(appInfo).toString()
            appLaunchIntent = pm.getLaunchIntentForPackage(mPackage!!)
            requireNotNull(appLaunchIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } catch (e: Exception) {
            Log.w("SAI", e)
        }

        val builder = AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_name)
                .setMessage(if (appLabel == null) getString(R.string.installer_app_installed) else String.format(getString(R.string.installer_app_installed_full), appLabel))
                .setNegativeButton(R.string.ok, null)

        val finalAppLaunchIntent = appLaunchIntent
        if (finalAppLaunchIntent != null)
            builder.setPositiveButton(R.string.installer_open) { _, _ ->
                try {
                    startActivity(finalAppLaunchIntent)
                } catch (e: ActivityNotFoundException) {
                    Log.w("AppInstalledDialog", "Unable to launch activity", e)
                    SimpleAlertDialogFragment.newInstance(getString(R.string.error), getString(R.string.installer_unable_to_launch_app)).show(getParentFragmentManager(), null)
                }
                dismiss()
            }

        return builder.create()
    }

    companion object {
        private const val ARG_PACKAGE = "package"

        @JvmStatic
        fun newInstance(pkg: String?): AppInstalledDialogFragment {
            val fragment = AppInstalledDialogFragment()
            val args = Bundle()
            args.putString(ARG_PACKAGE, pkg)
            fragment.setArguments(args)
            return fragment
        }
    }
}
