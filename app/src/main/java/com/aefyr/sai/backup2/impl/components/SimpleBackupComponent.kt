package com.aefyr.sai.backup2.impl.components

import com.aefyr.sai.backup2.BackupComponent

class SimpleBackupComponent(type: String, size: Long) : BackupComponent {

    private val mType: String = type
    private val mSize: Long = size

    override fun type(): String {
        return mType
    }

    override fun size(): Long {
        return mSize
    }
}
