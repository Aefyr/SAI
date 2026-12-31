package com.aefyr.sai.backup2

import android.net.Uri
import com.aefyr.sai.model.common.PackageMeta

interface Backup {

    fun storageId(): String

    /**
     * Get uri of this backup, uris must be namespaced to the storage
     *
     * @return uri of this backup
     */
    fun uri(): Uri

    fun pkg(): String

    fun appName(): String

    fun iconUri(): Uri

    fun versionCode(): Long

    fun versionName(): String

    fun isSplitApk(): Boolean

    fun creationTime(): Long

    fun contentHash(): String

    fun components(): List<BackupComponent>

    fun toPackageMeta(): PackageMeta {
        return PackageMeta.Builder(pkg())
            .setLabel(appName())
            .setVersionCode(versionCode())
            .setVersionName(versionName())
            .setIconUri(iconUri())
            .setHasSplits(isSplitApk())
            .build()
    }
}
