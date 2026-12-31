package com.aefyr.sai.backup2.backuptask.config

/**
 * @param backupStorageId backup storage id for this batch task. Backup storage ids in [singleTaskConfigs] are ignored for batch tasks.
 * @param singleTaskConfigs configs of the individual backup tasks in this batch
 */
class BatchBackupTaskConfig(backupStorageId: String, singleTaskConfigs: List<SingleBackupTaskConfig>) : BackupTaskConfig {

    private var mBackupStorageId: String = backupStorageId
    private var mConfigs: List<SingleBackupTaskConfig> = singleTaskConfigs

    fun configs(): List<SingleBackupTaskConfig> = mConfigs

    override fun getBackupStorageId(): String = mBackupStorageId
}
