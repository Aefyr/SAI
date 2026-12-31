package com.aefyr.sai.common

import android.content.Context

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import com.aefyr.sai.backup2.impl.db.BackupComponentEntity
import com.aefyr.sai.backup2.impl.db.BackupDao
import com.aefyr.sai.backup2.impl.db.BackupEntity

@Database(entities = [BackupEntity::class, BackupComponentEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        private var sInstance: AppDatabase? = null

        @JvmStatic
        fun getInstance(context: Context): AppDatabase {
            synchronized(AppDatabase::class.java) {
                val existing = sInstance
                if (existing != null)
                    return existing

                val created = Room.databaseBuilder(context.getApplicationContext(), AppDatabase::class.java, "room").build()
                sInstance = created
                return created
            }
        }
    }

    abstract fun backupDao(): BackupDao
}
