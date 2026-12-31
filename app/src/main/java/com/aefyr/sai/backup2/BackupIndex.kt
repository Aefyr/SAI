package com.aefyr.sai.backup2

import android.net.Uri
import androidx.lifecycle.LiveData
import java.io.InputStream

interface BackupIndex {

    fun getBackupMetaForUri(uri: Uri): Backup?

    fun getLatestBackupForPackage(pkg: String): Backup?

    fun addEntry(backup: Backup, iconProvider: BackupIconProvider)

    fun deleteEntryByUri(uri: Uri): Backup?

    fun getAllPackages(): List<String>

    fun getAllBackupsForPackage(pkg: String): List<Backup>

    fun getAllBackupsForPackageLiveData(pkg: String): LiveData<List<Backup>>

    /**
     * Delete all entries from this index and add entries from [newIndex]
     * This operation is atomic, either the index is completely rewritten or an exception occurs and index is not changed at all
     *
     * @param newIndex
     */
    fun rewrite(newIndex: List<Backup>, iconProvider: BackupIconProvider)

    interface BackupIconProvider {

        fun getIconInputStream(backup: Backup): InputStream
    }
}
