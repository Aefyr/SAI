package com.aefyr.sai.backup2.impl.db

import android.net.Uri

import androidx.room.Embedded
import androidx.room.Relation

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupComponent

import java.io.File

class BackupWithComponents : Backup {

    @JvmField
    @field:Embedded
    var backup: BackupEntity = BackupEntity()

    @JvmField
    @field:Relation(
        parentColumn = "uri",
        entityColumn = "backup_uri"
    )
    var components: List<BackupComponentEntity> = ArrayList()

    override fun storageId(): String {
        return backup.storageId
    }

    override fun uri(): Uri {
        return backup.getUri()
    }

    override fun pkg(): String {
        return backup.pkg!!
    }

    override fun appName(): String {
        return backup.label!!
    }

    override fun iconUri(): Uri {
        return Uri.fromFile(File(backup.iconFile!!))
    }

    override fun versionCode(): Long {
        return backup.versionCode
    }

    override fun versionName(): String {
        return backup.versionName!!
    }

    override fun isSplitApk(): Boolean {
        return backup.isSplitApk()
    }

    override fun creationTime(): Long {
        return backup.exportTimestamp
    }

    override fun contentHash(): String {
        return backup.contentHash
    }

    override fun components(): List<BackupComponent> {
        return components
    }
}
