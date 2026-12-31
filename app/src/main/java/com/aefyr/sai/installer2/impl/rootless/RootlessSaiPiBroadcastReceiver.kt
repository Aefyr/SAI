package com.aefyr.sai.installer2.impl.rootless

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.installer2.base.model.AndroidPackageInstallerError
import com.aefyr.sai.utils.Utils
import java.util.HashSet

class RootlessSaiPiBroadcastReceiver(c: Context) : BroadcastReceiver() {
    private val mContext: Context = c.getApplicationContext()

    private val mObservers: HashSet<EventObserver> = HashSet()

    fun addEventObserver(observer: EventObserver) {
        mObservers.add(observer)
    }

    fun removeEventObserver(observer: EventObserver) {
        mObservers.remove(observer)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                Log.d(TAG, "Requesting user confirmation for installation")
                dispatchOnConfirmationPending(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME))
                val confirmationIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)

                ConfirmationIntentWrapperActivity2.start(context, intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), confirmationIntent)
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Log.d(TAG, "Installation succeed")
                dispatchOnInstallationSucceeded(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME))
            }
            else -> {
                Log.d(TAG, "Installation failed")
                dispatchOnInstallationFailed(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1), parseError(intent), getRawError(intent), null)
            }
        }
    }

    private fun dispatchOnConfirmationPending(sessionId: Int, packageName: String?) {
        for (observer in mObservers)
            observer.onConfirmationPending(sessionId, packageName)
    }

    private fun dispatchOnInstallationSucceeded(sessionId: Int, packageName: String?) {
        for (observer in mObservers)
            observer.onInstallationSucceeded(sessionId, packageName)
    }

    private fun dispatchOnInstallationFailed(sessionId: Int, shortError: String, fullError: String?, exception: Exception?) {
        for (observer in mObservers)
            observer.onInstallationFailed(sessionId, shortError, fullError, exception)
    }

    private fun getRawError(intent: Intent): String? {
        return intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
    }

    private fun parseError(intent: Intent): String {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)
        val otherPackage = intent.getStringExtra(PackageInstaller.EXTRA_OTHER_PACKAGE_NAME)
        val error = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val errorCode = intent.getIntExtra(ANDROID_PM_EXTRA_LEGACY_STATUS, AndroidPackageInstallerError.UNKNOWN.getLegacyErrorCode())

        if (status == STATUS_BAD_ROM) {
            return mContext.getString(R.string.installer_error_lidl_rom)
        }

        val androidPackageInstallerError = getAndroidPmError(errorCode, error)
        if (androidPackageInstallerError != AndroidPackageInstallerError.UNKNOWN) {
            return androidPackageInstallerError.getDescription(mContext)
        }

        return getSimplifiedErrorDescription(status, otherPackage)
    }

    fun getSimplifiedErrorDescription(status: Int, blockingPackage: String?): String {
        when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> return mContext.getString(R.string.installer_error_aborted)

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                var blocker = mContext.getString(R.string.installer_error_blocked_device)
                if (blockingPackage != null) {
                    val appLabel = Utils.getAppLabel(mContext, blockingPackage)
                    if (appLabel != null)
                        blocker = appLabel
                }
                return mContext.getString(R.string.installer_error_blocked, blocker)
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> return mContext.getString(R.string.installer_error_conflict)

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> return mContext.getString(R.string.installer_error_incompatible)

            PackageInstaller.STATUS_FAILURE_INVALID -> return mContext.getString(R.string.installer_error_bad_apks)

            PackageInstaller.STATUS_FAILURE_STORAGE -> return mContext.getString(R.string.installer_error_storage)

            STATUS_BAD_ROM -> return mContext.getString(R.string.installer_error_lidl_rom)
        }
        return mContext.getString(R.string.installer_error_generic)
    }

    fun getAndroidPmError(legacyErrorCode: Int, error: String?): AndroidPackageInstallerError {
        for (androidPackageInstallerError in AndroidPackageInstallerError.values()) {
            if (androidPackageInstallerError.getLegacyErrorCode() == legacyErrorCode || (error != null && error.startsWith(androidPackageInstallerError.getError())))
                return androidPackageInstallerError
        }
        return AndroidPackageInstallerError.UNKNOWN
    }

    interface EventObserver {
        fun onConfirmationPending(sessionId: Int, packageName: String?) {
        }

        fun onInstallationSucceeded(sessionId: Int, packageName: String?) {
        }

        fun onInstallationFailed(sessionId: Int, shortError: String, fullError: String?, exception: Exception?) {
        }
    }

    companion object {
        private const val TAG = "RootlessSaiPiBR"

        const val ANDROID_PM_EXTRA_LEGACY_STATUS = "android.content.pm.extra.LEGACY_STATUS"

        const val ACTION_DELIVER_PI_EVENT = BuildConfig.APPLICATION_ID + ".action.RootlessSaiPiBroadcastReceiver.ACTION_DELIVER_PI_EVENT"

        const val STATUS_BAD_ROM = -322
    }
}
