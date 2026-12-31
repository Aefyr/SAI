package com.aefyr.sai.backup2.impl.storage

import android.content.Context
import android.util.Log

import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.executor.SingleBackupTaskExecutor
import com.aefyr.sai.backup2.impl.components.StandardComponentTypes
import com.aefyr.sai.model.backup.SaiExportedAppMeta
import com.aefyr.sai.model.backup.SaiExportedAppMeta2
import com.aefyr.sai.utils.DbgPreferencesHelper
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils

import java.io.File
import java.io.FileInputStream
import java.util.Collections
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ApksSingleBackupTaskExecutor(context: Context, config: SingleBackupTaskConfig, delegatedFile: SingleBackupTaskExecutor.DelegatedFile) : SingleBackupTaskExecutor(context, config, delegatedFile) {

    override fun executeInternal() {
        try {
            notifyStarted()

            ensureNotCancelled()

            val apkFiles: List<File>
            if (getConfig().apksToBackup().size == 0)
                apkFiles = getAllApkFilesForPackage(getConfig().packageMeta().packageName!!)
            else
                apkFiles = getConfig().apksToBackup()

            if (getConfig().exportMode()) {
                if (apkFiles.size == 1) {
                    executeWithoutPacking(apkFiles[0])
                    notifySucceeded(null)
                } else {
                    throw IllegalArgumentException("Config has exportMode set to true, but there are multiple apk files")
                }
            } else {
                executeBackupWithPacking(getConfig(), apkFiles)
                notifySucceeded(getFile().readMeta())
            }
        } catch (e: SingleBackupTaskExecutor.TaskCancelledException) {
            getFile().delete()
            notifyCancelled()
        } catch (e: Exception) {
            getFile().delete()
            notifyFailed(e)
        }
    }

    private fun executeBackupWithPacking(config: SingleBackupTaskConfig, apkFiles: List<File>) {
        ZipOutputStream(getFile().openOutputStream()).use { zipOutputStream ->

            val sortedApkFiles = ArrayList(apkFiles)
            Collections.sort(sortedApkFiles)

            val timestamp = if (DbgPreferencesHelper.getInstance(getContext()).addFakeTimestampToBackups()) 946684800000L else System.currentTimeMillis()

            var currentProgress = 0L
            var totalApkBytesCount = 0L
            for (apkFile in sortedApkFiles) {
                totalApkBytesCount += apkFile.length()
            }

            //Meta v2
            val metaV2 = SaiExportedAppMeta2.createForPackage(getContext(), config.packageMeta().packageName!!, timestamp)
                .addBackupComponent(StandardComponentTypes.TYPE_APK_FILES, totalApkBytesCount)
                .serialize()

            zipOutputStream.setMethod(ZipOutputStream.STORED)
            val metaV2ZipEntry = ZipEntry(SaiExportedAppMeta2.META_FILE)
            metaV2ZipEntry.setMethod(ZipEntry.STORED)
            metaV2ZipEntry.setCompressedSize(metaV2.size.toLong())
            metaV2ZipEntry.setSize(metaV2.size.toLong())
            metaV2ZipEntry.setCrc(IOUtils.calculateBytesCrc32(metaV2))
            metaV2ZipEntry.setTime(timestamp)

            zipOutputStream.putNextEntry(metaV2ZipEntry)
            zipOutputStream.write(metaV2)
            zipOutputStream.closeEntry()

            //Meta v1
            val metaV1 = SaiExportedAppMeta.fromPackageMeta(config.packageMeta(), timestamp).serialize()

            zipOutputStream.setMethod(ZipOutputStream.STORED)
            val metaV1ZipEntry = ZipEntry(SaiExportedAppMeta.META_FILE)
            metaV1ZipEntry.setMethod(ZipEntry.STORED)
            metaV1ZipEntry.setCompressedSize(metaV1.size.toLong())
            metaV1ZipEntry.setSize(metaV1.size.toLong())
            metaV1ZipEntry.setCrc(IOUtils.calculateBytesCrc32(metaV1))
            metaV1ZipEntry.setTime(timestamp)

            zipOutputStream.putNextEntry(metaV1ZipEntry)
            zipOutputStream.write(metaV1)
            zipOutputStream.closeEntry()


            //Icon
            val iconUri = config.packageMeta().iconUri
            if (iconUri != null) {
                val iconFile: File? = try {
                    Utils.saveImageFromUriAsPng(getContext(), iconUri)
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to save app icon", e)
                    null
                }

                if (iconFile != null) {
                    zipOutputStream.setMethod(ZipOutputStream.STORED)

                    val zipEntry = ZipEntry(SaiExportedAppMeta.ICON_FILE)
                    zipEntry.setMethod(ZipEntry.STORED)
                    zipEntry.setCompressedSize(iconFile.length())
                    zipEntry.setSize(iconFile.length())
                    zipEntry.setCrc(IOUtils.calculateFileCrc32(iconFile))
                    zipEntry.setTime(timestamp)

                    zipOutputStream.putNextEntry(zipEntry)

                    FileInputStream(iconFile).use { iconInputStream ->
                        IOUtils.copyStream(iconInputStream, zipOutputStream)
                    }

                    zipOutputStream.closeEntry()
                    iconFile.delete()
                }
            }


            //APKs
            for (apkFile in sortedApkFiles) {
                zipOutputStream.setMethod(ZipOutputStream.STORED)

                val zipEntry = ZipEntry(apkFile.getName())
                zipEntry.setMethod(ZipEntry.STORED)
                zipEntry.setCompressedSize(apkFile.length())
                zipEntry.setSize(apkFile.length())
                zipEntry.setCrc(IOUtils.calculateFileCrc32(apkFile))
                zipEntry.setTime(timestamp)

                zipOutputStream.putNextEntry(zipEntry)

                FileInputStream(apkFile).use { apkInputStream ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var read = apkInputStream.read(buffer)

                    while (read > 0) {
                        ensureNotCancelled()

                        zipOutputStream.write(buffer, 0, read)
                        currentProgress += read
                        notifyProgressChanged(currentProgress, totalApkBytesCount)

                        read = apkInputStream.read(buffer)
                    }
                }
                zipOutputStream.closeEntry()
            }
        }
    }

    private fun executeWithoutPacking(apkFile: File) {
        FileInputStream(apkFile).use { apkInputStream ->
            getFile().openOutputStream().use { outputStream ->
                var currentProgress = 0L
                val maxProgress = apkFile.length()

                val buf = ByteArray(BUFFER_SIZE)
                var read = apkInputStream.read(buf)
                while (read > 0) {
                    outputStream.write(buf, 0, read)
                    currentProgress += read
                    notifyProgressChanged(currentProgress, maxProgress)

                    read = apkInputStream.read(buf)
                }
            }
        }
    }

    companion object {
        private const val TAG = "ApksBackupTaskExecutor"
        private const val BUFFER_SIZE = 1024 * 512
    }
}
