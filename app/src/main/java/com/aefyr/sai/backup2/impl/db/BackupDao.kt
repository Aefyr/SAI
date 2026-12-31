package com.aefyr.sai.backup2.impl.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface BackupDao {

    @Transaction
    @Query("SELECT * FROM BackupEntity WHERE uri = :uri")
    fun getBackupMetaForUri(uri: String): BackupWithComponents?

    @Query("DELETE FROM BackupEntity WHERE uri = :uri")
    fun removeByUri(uri: String)

    @Insert
    fun insertBackup(backupEntity: BackupEntity)

    @Insert
    fun insertBackupComponent(componentEntity: BackupComponentEntity)

    @Transaction
    @Query("SELECT * FROM BackupEntity WHERE package = :pkg ORDER BY export_timestamp DESC LIMIT 1")
    fun getLatestBackupForPackage(pkg: String): BackupWithComponents?

    @Query("SELECT DISTINCT package FROM BackupEntity")
    fun getAllPackages(): List<String>

    @Transaction
    @Query("SELECT * FROM BackupEntity WHERE package = :pkg ORDER BY export_timestamp DESC")
    fun getAllBackupsForPackage(pkg: String): List<BackupWithComponents>

    @Transaction
    @Query("SELECT * FROM BackupEntity WHERE package = :pkg ORDER BY export_timestamp DESC")
    fun getAllBackupsForPackageLiveData(pkg: String): LiveData<List<BackupWithComponents>>

    @Query("SELECT EXISTS (SELECT 1 FROM BackupEntity WHERE icon_file = :iconFile LIMIT 1)")
    fun containsIcon(iconFile: String): Boolean

    @Query("DELETE FROM BackupEntity")
    fun dropAllEntries()
}
