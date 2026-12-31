package com.aefyr.sai.installer2.base.model

import android.content.Context
import com.aefyr.sai.R

enum class SaiPiSessionStatus {
    CREATED, QUEUED, INSTALLING, INSTALLATION_SUCCEED, INSTALLATION_FAILED;

    fun getReadableName(c: Context): String {
        return when (this) {
            CREATED -> c.getString(R.string.installer_state_created)
            QUEUED -> c.getString(R.string.installer_state_queued)
            INSTALLING -> c.getString(R.string.installer_state_installing)
            INSTALLATION_SUCCEED -> c.getString(R.string.installer_state_installed)
            INSTALLATION_FAILED -> c.getString(R.string.installer_state_failed)
        }
    }
}
