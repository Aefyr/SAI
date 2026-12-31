package com.aefyr.sai.backup2.impl

import android.net.Uri

import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupComponent

class MutableBackup : Backup {

    lateinit var uri: Uri
    var pkg: String? = null
    var label: String? = null
    var versionCode: Long = 0
    var versionName: String? = null
    @JvmField
    var isSplitApk: Boolean = false
    var exportTimestamp: Long = 0
    var iconUri: Uri? = null
    var contentHash: String? = null
    var storageId: String? = null
    var components: List<BackupComponent>? = null


    override fun storageId(): String {
        return storageId!!
    }

    override fun uri(): Uri {
        return uri
    }

    override fun pkg(): String {
        return pkg!!
    }

    override fun appName(): String {
        return label!!
    }

    override fun iconUri(): Uri {
        return iconUri!!
    }

    override fun versionCode(): Long {
        return versionCode
    }

    override fun versionName(): String {
        return versionName!!
    }

    override fun isSplitApk(): Boolean {
        return isSplitApk
    }

    override fun creationTime(): Long {
        return exportTimestamp
    }

    override fun contentHash(): String {
        return contentHash!!
    }

    override fun components(): List<BackupComponent> {
        return components!!
    }
}
