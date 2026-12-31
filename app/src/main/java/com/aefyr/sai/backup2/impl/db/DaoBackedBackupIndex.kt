package com.aefyr.sai.backup2.impl.db

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupIndex
import com.aefyr.sai.common.AppDatabase
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Stopwatch
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Collections
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DaoBackedBackupIndex private constructor(context: Context) : BackupIndex {
    private val mContext: Context = context.applicationContext
    private val mAppDb: AppDatabase = AppDatabase.getInstance(mContext)

    private val mDao: BackupDao = mAppDb.backupDao()

    private val mVacuumImmuneFiles: MutableSet<File> = Collections.newSetFromMap(ConcurrentHashMap())

    init {

        Thread({ vacuumIcons() }, "DaoBackedBackupIndex.IconsVacuum").start()

        sInstance = this
    }

    override fun getBackupMetaForUri(uri: Uri): Backup? {
        return mDao.getBackupMetaForUri(uri.toString())
    }

    override fun getLatestBackupForPackage(pkg: String): Backup? {
        return mDao.getLatestBackupForPackage(pkg)
    }

    override fun addEntry(backup: Backup, iconProvider: BackupIndex.BackupIconProvider) {

        val iconFile = createIconFile()
        mVacuumImmuneFiles.add(iconFile)
        try {
            writeBackupIcon(iconFile, iconProvider.getIconInputStream(backup))
        } catch (e: Exception) {
            Log.w(TAG, "Unable to write backup icon", e)
            writeDefaultIcon(iconFile)
        }

        mAppDb.runInTransaction {
            if (mDao.getBackupMetaForUri(backup.uri().toString()) != null)
                mDao.removeByUri(backup.uri().toString())

            val backupEntity = BackupEntity.fromBackup(backup, iconFile)

            mDao.insertBackup(backupEntity)

            for (component in backup.components()) {
                mDao.insertBackupComponent(
                    BackupComponentEntity.fromBackupComponent(
                        backup.uri(),
                        component
                    )
                )
            }
        }

        mVacuumImmuneFiles.remove(iconFile)
    }

    override fun deleteEntryByUri(uri: Uri): Backup? {
        val backupWithComponents = mDao.getBackupMetaForUri(uri.toString()) ?: return null

        mDao.removeByUri(uri.toString())
        return backupWithComponents
    }

    override fun getAllPackages(): List<String> {
        return mDao.getAllPackages()
    }

    override fun getAllBackupsForPackage(pkg: String): List<Backup> {
        return fixList(mDao.getAllBackupsForPackage(pkg))
    }

    @Suppress("UNCHECKED_CAST")
    override fun getAllBackupsForPackageLiveData(pkg: String): LiveData<List<Backup>> {
        return mDao.getAllBackupsForPackageLiveData(pkg) as LiveData<List<Backup>>
    }

    override fun rewrite(newIndex: List<Backup>, iconProvider: BackupIndex.BackupIconProvider) {

        val icons = HashMap<Backup, File>()

        for (backup in newIndex) {
            val iconFile = createIconFile()
            mVacuumImmuneFiles.add(iconFile)
            try {
                writeBackupIcon(iconFile, iconProvider.getIconInputStream(backup))
            } catch (e: Exception) {
                Log.w(TAG, "Unable to write backup icon", e)
                writeDefaultIcon(iconFile)
            }

            icons[backup] = iconFile
        }

        mAppDb.runInTransaction {
            mDao.dropAllEntries()
            for (backup in newIndex) {
                val iconFile = icons[backup]!!

                mDao.insertBackup(BackupEntity.fromBackup(backup, iconFile))

                for (component in backup.components()) {
                    mDao.insertBackupComponent(
                        BackupComponentEntity.fromBackupComponent(
                            backup.uri(),
                            component
                        )
                    )
                }
            }
        }

        for (iconFile in icons.values) {
            mVacuumImmuneFiles.remove(iconFile)
        }
    }

    private fun <T> fixList(list: List<T>): List<T> {
        return list
    }

    private fun getIconsDir(): File {
        val backupIconsDir = File(mContext.filesDir, "DaoBackedBackupIndex.Icons")
        if (!backupIconsDir.exists() && !backupIconsDir.mkdirs() && !backupIconsDir.exists()) {
            throw RuntimeException("wtf, can't create icons dir")
        }

        return backupIconsDir
    }

    private fun createIconFile(): File {
        return File(getIconsDir(), UUID.randomUUID().toString() + ".png")
    }

    private fun writeBackupIcon(iconFile: File, iconInputStream: InputStream) {
        try {
            iconInputStream.use { inputStream ->
                FileOutputStream(iconFile).use { out ->
                    IOUtils.copyStream(inputStream, out)
                }
            }
        } catch (e: Exception) {
            iconFile.delete()
            throw e
        }
    }

    private fun writeDefaultIcon(iconFile: File) {
        writeBackupIcon(iconFile, mContext.assets.open("placeholder_app_icon.png"))
    }

    private fun vacuumIcons() {
        val sw = Stopwatch()
        Log.i(TAG, "Icons vacuum started")

        var filesSkipped = 0
        var validFiles = 0
        var filesDeleted = 0
        try {
            val iconFiles: Array<File>? = getIconsDir().listFiles()
            if (iconFiles.isNullOrEmpty()) {
                Log.i(TAG, "Icons vacuum cancelled, no icon files found")
                return
            }

            for (iconFile in iconFiles) {
                if (mVacuumImmuneFiles.contains(iconFile)) {
                    filesSkipped++
                    continue
                }

                if (mDao.containsIcon(iconFile.absolutePath)) {
                    validFiles++
                } else {
                    iconFile.delete()
                    filesDeleted++
                }
            }

            Log.i(TAG, String.format("Icons vacuum finished in %d ms.\nValid files: %d\nSkipped files: %d\nDeleted files: %d", sw.millisSinceStart(), validFiles, filesSkipped, filesDeleted))
        } catch (e: Exception) {
            Log.w(TAG, String.format("Icons vacuum failed, time spent - %d ms.\nValid files: %d\nSkipped files: %d\nDeleted files: %d", sw.millisSinceStart(), validFiles, filesSkipped, filesDeleted), e)
        }
    }

    companion object {
        private const val TAG = "DaoBackedBackupIndex"

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: DaoBackedBackupIndex? = null

        @JvmStatic
        fun getInstance(context: Context): DaoBackedBackupIndex {
            synchronized(DaoBackedBackupIndex::class.java) {
                val existing = sInstance
                if (existing != null)
                    return existing

                return DaoBackedBackupIndex(context)
            }
        }
    }
}
