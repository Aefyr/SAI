package com.aefyr.sai.backup2.backuptask.executor

interface CancellableBackupTaskExecutor {

    fun requestCancellation()

}
