package com.aefyr.sai.installer.rootless

import android.app.Service
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.IBinder
import android.util.Log

import androidx.annotation.Nullable

import com.aefyr.sai.R
import com.aefyr.sai.ui.activities.ConfirmationIntentWrapperActivity
import com.aefyr.sai.utils.Utils

/**
 * Handles installation events from the package manager
 */
class RootlessSAIPIService : Service() {

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                Log.d(TAG, "Requesting user confirmation for installation")
                sendStatusChangeBroadcast(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), STATUS_CONFIRMATION_PENDING, intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME))
                val confirmationIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)

                ConfirmationIntentWrapperActivity.start(this, intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), confirmationIntent)
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Log.d(TAG, "Installation succeed")
                sendStatusChangeBroadcast(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), STATUS_SUCCESS, intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME))
            }
            else -> {
                Log.d(TAG, "Installation failed")
                sendErrorBroadcast(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), getErrorString(status, intent.getStringExtra(PackageInstaller.EXTRA_OTHER_PACKAGE_NAME)))
            }
        }
        stopSelf()
        return START_NOT_STICKY
    }

    private fun sendStatusChangeBroadcast(sessionID: Int, status: Int, packageName: String?) {
        val statusIntent = Intent(ACTION_INSTALLATION_STATUS_NOTIFICATION)
        statusIntent.setPackage(getPackageName())
        statusIntent.putExtra(EXTRA_INSTALLATION_STATUS, status)
        statusIntent.putExtra(EXTRA_SESSION_ID, sessionID)

        if (packageName != null)
            statusIntent.putExtra(EXTRA_PACKAGE_NAME, packageName)

        sendBroadcast(statusIntent)
    }

    private fun sendErrorBroadcast(sessionID: Int, error: String) {
        val statusIntent = Intent(ACTION_INSTALLATION_STATUS_NOTIFICATION)
        statusIntent.setPackage(getPackageName())
        statusIntent.putExtra(EXTRA_INSTALLATION_STATUS, STATUS_FAILURE)
        statusIntent.putExtra(EXTRA_SESSION_ID, sessionID)
        statusIntent.putExtra(EXTRA_ERROR_DESCRIPTION, error)

        sendBroadcast(statusIntent)
    }

    fun getErrorString(status: Int, blockingPackage: String?): String {
        when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> return getString(R.string.installer_error_aborted)

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                var blocker = getString(R.string.installer_error_blocked_device)
                if (blockingPackage != null) {
                    val appLabel = Utils.getAppLabel(getApplicationContext(), blockingPackage)
                    if (appLabel != null)
                        blocker = appLabel
                }
                return getString(R.string.installer_error_blocked, blocker)
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> return getString(R.string.installer_error_conflict)

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> return getString(R.string.installer_error_incompatible)

            PackageInstaller.STATUS_FAILURE_INVALID -> return getString(R.string.installer_error_bad_apks)

            PackageInstaller.STATUS_FAILURE_STORAGE -> return getString(R.string.installer_error_storage)
        }
        return getString(R.string.installer_error_generic)
    }

    @Nullable
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    companion object {
        private const val TAG = "RootlessSAIPIService"

        const val ACTION_INSTALLATION_STATUS_NOTIFICATION = "com.aefyr.sai.action.INSTALLATION_STATUS_NOTIFICATION"
        const val EXTRA_INSTALLATION_STATUS = "com.aefyr.sai.extra.INSTALLATION_STATUS"
        const val EXTRA_SESSION_ID = "com.aefyr.sai.extra.SESSION_ID"
        const val EXTRA_PACKAGE_NAME = "com.aefyr.sai.extra.PACKAGE_NAME"
        const val EXTRA_ERROR_DESCRIPTION = "com.aefyr.sai.extra.ERROR_DESCRIPTION"

        const val STATUS_SUCCESS = 0
        const val STATUS_CONFIRMATION_PENDING = 1
        const val STATUS_FAILURE = 2
    }
}
