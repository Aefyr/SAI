package com.aefyr.sai.backup2

import androidx.annotation.DrawableRes
import com.aefyr.sai.R

enum class BackupStatus {
    NO_BACKUP, SAME_VERSION, HIGHER_VERSION, LOWER_VERSION, APP_NOT_INSTALLED;

    companion object {
        @JvmStatic
        fun fromInstalledAppAndBackupVersions(installedAppVersion: Long, backupVersion: Long): BackupStatus {
            if (backupVersion == installedAppVersion)
                return SAME_VERSION
            else if (backupVersion > installedAppVersion)
                return HIGHER_VERSION
            else
                return LOWER_VERSION
        }
    }

    @DrawableRes
    fun getIconRes(): Int {
        return when (this) {
            NO_BACKUP -> R.drawable.ic_backup_status_no_backup
            SAME_VERSION -> R.drawable.ic_backup_status_same_version
            HIGHER_VERSION -> R.drawable.ic_backup_status_higher_version
            LOWER_VERSION -> R.drawable.ic_backup_status_lower_version
            APP_NOT_INSTALLED -> R.drawable.ic_backup_status_not_installed
        }
    }

    fun canBeInstalledOverExistingApp(): Boolean {
        return when (this) {
            SAME_VERSION, HIGHER_VERSION, APP_NOT_INSTALLED -> true
            LOWER_VERSION, NO_BACKUP -> false
        }
    }
}
