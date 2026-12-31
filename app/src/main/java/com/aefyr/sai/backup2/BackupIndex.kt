package com.aefyr.sai.backup2

import android.net.Uri
import androidx.annotation.Nullable
import androidx.lifecycle.LiveData
import java.io.InputStream

interface BackupIndex {

    @Nullable
    fun getBackupMetaForUri(uri: Uri): Backup?

    @Nullable
    fun getLatestBackupForPackage(pkg: String): Backup?

    fun addEntry(backup: Backup, iconProvider: BackupIconProvider)

    @Nullable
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
