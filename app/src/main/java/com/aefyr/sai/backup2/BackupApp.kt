package com.aefyr.sai.backup2

import com.aefyr.sai.model.common.PackageMeta

interface BackupApp {

    fun packageMeta(): PackageMeta

    fun isInstalled(): Boolean

    fun backupStatus(): BackupStatus
}
