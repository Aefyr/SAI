package com.aefyr.sai.backup2.impl.db

import android.net.Uri

import androidx.annotation.NonNull
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

import com.aefyr.sai.backup2.Backup

import java.io.File

@Entity(
    indices = [Index(value = ["package", "uri", "content_hash"]), Index(value = ["icon_file"])],
    primaryKeys = ["uri"]
)
class BackupEntity {

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "uri")
    var uri: String = ""

    @JvmField
    @field:ColumnInfo(name = "package")
    var pkg: String? = null

    @JvmField
    @field:ColumnInfo(name = "label")
    var label: String? = null

    @JvmField
    @field:ColumnInfo(name = "version_name")
    var versionName: String? = null

    @JvmField
    @field:ColumnInfo(name = "version_code")
    var versionCode: Long = 0

    @JvmField
    @field:ColumnInfo(name = "export_timestamp")
    var exportTimestamp: Long = 0

    @JvmField
    @field:ColumnInfo(name = "icon_file")
    var iconFile: String? = null

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "content_hash")
    var contentHash: String = ""

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "storage_id")
    var storageId: String = ""

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "flags")
    var flags: Long = 0

    fun getUri(): Uri {
        return Uri.parse(uri)
    }

    fun isSplitApk(): Boolean {
        return hasFlag(FLAG_SPLIT_APK)
    }

    private fun hasFlag(flag: Long): Boolean {
        return (flags and flag) == flag
    }

    private fun addFlag(flag: Long) {
        flags = flags or flag
    }

    companion object {
        const val FLAG_SPLIT_APK: Long = 0x1L

        @JvmStatic
        fun fromBackup(backup: Backup, iconFile: File): BackupEntity {
            val backupEntity = BackupEntity()

            backupEntity.uri = backup.uri().toString()
            backupEntity.pkg = backup.pkg()
            backupEntity.label = backup.appName()
            backupEntity.versionName = backup.versionName()
            backupEntity.versionCode = backup.versionCode()
            backupEntity.exportTimestamp = backup.creationTime()
            backupEntity.iconFile = iconFile.getAbsolutePath()
            backupEntity.contentHash = backup.contentHash()
            backupEntity.storageId = backup.storageId()

            if (backup.isSplitApk())
                backupEntity.addFlag(FLAG_SPLIT_APK)

            return backupEntity
        }
    }
}
