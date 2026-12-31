package com.aefyr.sai.backup2.backuptask.config

class BatchBackupTaskConfig(backupStorageId: String, singleTaskConfigs: List<SingleBackupTaskConfig>) : BackupTaskConfig {

    private var mBackupStorageId: String = backupStorageId
    private var mConfigs: List<SingleBackupTaskConfig> = singleTaskConfigs

    /**
     * @param backupStorageId   backup storage id for this backup task. Please note that backup storage ids in {@code singleTaskConfigs} will be ignored for batch tasks
     * @param singleTaskConfigs
     */
    fun configs(): List<SingleBackupTaskConfig> = mConfigs

    override fun getBackupStorageId(): String = mBackupStorageId
}
