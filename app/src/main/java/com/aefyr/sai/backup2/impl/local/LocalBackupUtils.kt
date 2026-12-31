package com.aefyr.sai.backup2.impl.local

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.Nullable
import androidx.documentfile.provider.DocumentFile
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.BackupNameFormat
import com.aefyr.sai.utils.DbgPreferencesHelper
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.utils.saf.FileUtils
import com.aefyr.sai.utils.saf.SafUtils
import java.io.File
import java.io.IOException
import java.util.Objects

class LocalBackupUtils {
    companion object {
        private const val TAG = "BackupUtils"

        /**
         * @param c
         * @param backupDirUri
         * @param packageMeta
         * @param apksFile     if true, created file will have .apks extension, otherwise - .apk
         * @return
         */
        @SuppressLint("DefaultLocale")
        @Nullable
        @JvmStatic
        fun createBackupFile(c: Context, backupDirUri: Uri, packageMeta: PackageMeta, apksFile: Boolean): Uri? {

            val extension = if (apksFile) "apks" else "apk"

            if (ContentResolver.SCHEME_FILE == backupDirUri.getScheme()) {
                return createBackupUriViaFileIO(c, File(Objects.requireNonNull(backupDirUri.getPath())), packageMeta, extension)
            } else if (ContentResolver.SCHEME_CONTENT == backupDirUri.getScheme()) {
                return createBackupUriViaSaf(c, backupDirUri, packageMeta, extension)
            }

            return null
        }

        @SuppressLint("DefaultLocale")
        @Nullable
        private fun createBackupUriViaFileIO(c: Context, backupsDir: File, packageMeta: PackageMeta, extension: String): Uri? {
            if (!backupsDir.exists() && !backupsDir.mkdir()) {
                Log.e(TAG, "Unable to mkdir:" + backupsDir.toString())
                return null
            }

            val backupFileName = getFileNameForPackageMeta(c, packageMeta)

            var backupFile = File(backupsDir, Utils.escapeFileName(String.format("%s.%s", backupFileName, extension)))
            var suffix = 0
            while (backupFile.exists()) {
                suffix++
                backupFile = File(backupsDir, Utils.escapeFileName(String.format("%s(%d).%s", backupFileName, suffix, extension)))
            }

            try {
                if (!backupFile.createNewFile())
                    return null
            } catch (e: IOException) {
                Log.e(TAG, "Unable to create backup file", e)
                return null
            }

            return Uri.fromFile(backupFile)
        }

        @SuppressLint("DefaultLocale")
        @Nullable
        private fun createBackupUriViaSaf(c: Context, backupDirUri: Uri, packageMeta: PackageMeta, extension: String): Uri? {
            val backupDirFile = DocumentFile.fromTreeUri(c, backupDirUri)
                ?: return null

            val backupFileName = getFileNameForPackageMeta(c, packageMeta)

            var actualBackupFileName = String.format("%s.%s", backupFileName, extension)
            var suffix = 0
            while (true) {
                val backupFileCandidate = DocumentFile.fromSingleUri(c, SafUtils.buildChildDocumentUri(backupDirUri, actualBackupFileName))
                if (backupFileCandidate == null || !backupFileCandidate.exists())
                    break

                actualBackupFileName = String.format("%s(%d).%s", backupFileName, ++suffix, extension)
            }

            val backupFile = backupDirFile.createFile("saf/sucks", FileUtils.buildValidFatFilename(actualBackupFileName))
                ?: return null

            return backupFile.getUri()
        }

        private fun getFileNameForPackageMeta(c: Context, packageMeta: PackageMeta): String {
            var backupFileName = BackupNameFormat.format(LocalBackupStorageProvider.getInstance(c).getBackupNameFormat(), packageMeta)
            if (DbgPreferencesHelper.getInstance(c).shouldReplaceDots())
                backupFileName = backupFileName.replace('.', ',')

            if (backupFileName.length > 160)
                backupFileName = backupFileName.substring(0, 160)

            return Utils.escapeFileName(backupFileName)
        }
    }
}
