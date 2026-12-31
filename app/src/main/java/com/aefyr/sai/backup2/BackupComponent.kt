package com.aefyr.sai.backup2

interface BackupComponent {

    fun type(): String

    fun size(): Long
}
