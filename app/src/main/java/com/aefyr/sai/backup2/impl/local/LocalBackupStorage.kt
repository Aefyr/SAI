package com.aefyr.sai.backup2.impl.local

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import androidx.documentfile.provider.DocumentFile
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.impl.storage.ApksBackupStorage
import com.aefyr.sai.installer.ApkSourceBuilder
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.utils.saf.SafUtils
import java.io.InputStream
import java.io.OutputStream

class LocalBackupStorage internal constructor(
    private val mProvider: LocalBackupStorageProvider,
    context: Context
) : ApksBackupStorage(), LocalBackupStorageProvider.OnConfigChangeListener {
    private val mContext: Context = context.getApplicationContext()

    private val mWorkerHandlerThread: HandlerThread = HandlerThread("LocalBackupStorage.Worker")
    private val mWorkerHandler: Handler

    init {
        mWorkerHandlerThread.start()
        mWorkerHandler = Handler(mWorkerHandlerThread.getLooper())

        mProvider.addOnConfigChangeListener(this, mWorkerHandler)
    }

    override fun getStorageId(): String {
        return mProvider.getId()
    }

    protected override fun getContext(): Context {
        return mContext
    }

    protected override fun createFileForTask(config: SingleBackupTaskConfig): Uri {
        val backupFileUri = LocalBackupUtils.createBackupFile(mContext, getBackupDirUriOrThrow(), config.packageMeta(), !config.exportMode())
            ?: throw Exception("Unable to create backup file")

        return namespaceUri(backupFileUri)
    }

    protected override fun openFileOutputStream(uri: Uri): OutputStream {
        return mContext.getContentResolver().openOutputStream(deNamespaceUri(uri))!!
    }

    protected override fun openFileInputStream(uri: Uri): InputStream {
        return mContext.getContentResolver().openInputStream(deNamespaceUri(uri))!!
    }

    protected override fun deleteFile(uri: Uri) {
        val realUri = deNamespaceUri(uri)
        val docFile = SafUtils.docFileFromSingleUriOrFileUri(mContext, realUri)
        if (docFile != null)
            docFile.delete()
    }

    protected override fun getFileSize(uri: Uri): Long {
        val realUri = deNamespaceUri(uri)
        val docFile = SafUtils.docFileFromSingleUriOrFileUri(mContext, realUri)
        if (docFile != null)
            return docFile.length()

        return -1
    }

    override fun listBackupFiles(): List<Uri> {
        val uris = ArrayList<Uri>()

        val backupsDir = SafUtils.docFileFromTreeUriOrFileUri(mContext, getBackupDirUriOrThrow())
            ?: return uris

        for (docFile in backupsDir.listFiles()) {
            if (docFile.isDirectory())
                continue

            val docName = docFile.getName() ?: continue

            val docExt = Utils.getExtension(docName)
            if (docExt == null || docExt.lowercase() != "apks")
                continue

            uris.add(namespaceUri(docFile.getUri()))
        }

        return uris
    }

    override fun getBackupFileHash(uri: Uri): String {
        val realUri = deNamespaceUri(uri)
        val docFile = SafUtils.docFileFromSingleUriOrFileUri(mContext, realUri)
            ?: throw RuntimeException("wtf, doc file is null for uri " + realUri)

        //Low budget hash
        return docFile.lastModified().toString() + "/" + docFile.length()
    }

    override fun supportsApkExport(): Boolean {
        return true
    }

    override fun deleteBackup(backupUri: Uri) {
        val realUri = deNamespaceUri(backupUri)
        val docFile = SafUtils.docFileFromSingleUriOrFileUri(mContext, realUri)
            ?: return

        if (!docFile.exists()) {
            notifyBackupRemoved(namespaceUri(realUri))
        } else if (docFile.delete()) {
            notifyBackupRemoved(namespaceUri(realUri))
        }
    }

    override fun createApkSource(backupUri: Uri): ApkSource {
        return ApkSourceBuilder(mContext)
            .fromZipContentUri(deNamespaceUri(backupUri))
            .build()
    }

    private fun deNamespaceUri(namespacedUri: Uri): Uri {
        if (getStorageId() != namespacedUri.getAuthority())
            throw IllegalArgumentException("Passed uri doesn't belong to this storage")

        return Uri.parse(namespacedUri.getQueryParameter("uri"))
    }

    private fun namespaceUri(uri: Uri): Uri {
        return Uri.Builder()
            .scheme("sbs")
            .authority(getStorageId())
            .appendQueryParameter("uri", uri.toString())
            .build()
    }

    private fun getBackupDirUriOrThrow(): Uri {
        val backupDirUri = mProvider.getBackupDirUri()
            ?: throw IllegalStateException("Backup dir uri is null, have you set up LocalBackupStorageProvider?")

        return backupDirUri
    }

    override fun onBackupDirChanged() {
        notifyStorageChanged()
    }
}
