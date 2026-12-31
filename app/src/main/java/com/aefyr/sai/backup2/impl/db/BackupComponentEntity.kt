package com.aefyr.sai.backup2.impl.db

import android.net.Uri

import androidx.annotation.NonNull
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

import com.aefyr.sai.backup2.BackupComponent

@Entity(
    indices = [Index(value = ["backup_uri"])],
    primaryKeys = ["backup_uri", "type"],
    foreignKeys = [ForeignKey(
        entity = BackupEntity::class,
        parentColumns = ["uri"],
        childColumns = ["backup_uri"],
        onDelete = ForeignKey.CASCADE,
        onUpdate = ForeignKey.CASCADE
    )]
)
class BackupComponentEntity : BackupComponent {

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "backup_uri")
    var backupUri: String = ""

    @JvmField
    @field:NonNull
    @field:ColumnInfo(name = "type")
    var type: String = ""

    @JvmField
    @field:ColumnInfo(name = "size")
    var size: Long = 0

    companion object {
        @JvmStatic
        fun fromBackupComponent(backupUri: Uri, backupComponent: BackupComponent): BackupComponentEntity {
            val componentEntity = BackupComponentEntity()
            componentEntity.backupUri = backupUri.toString()
            componentEntity.type = backupComponent.type()
            componentEntity.size = backupComponent.size()

            return componentEntity
        }
    }

    override fun type(): String {
        return type
    }

    override fun size(): Long {
        return size
    }
}
