package com.aefyr.sai.backup2

interface BackupAppDetails {

    fun state(): State

    fun app(): BackupApp

    fun backups(): List<Backup>

    enum class State {
        LOADING, READY, ERROR
    }
}
