package com.aefyr.sai.model.apksource

import android.content.Context
import android.util.Log
import com.aefyr.sai.utils.IOUtils
import com.android.apksig.ApkSigner
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Collections

class SignerApkSource(c: Context, apkSource: ApkSource) : ApkSource {

    private val mWrappedApkSource: ApkSource = apkSource
    private val mContext: Context = c.applicationContext

    private var mSignerConfig: ApkSigner.SignerConfig? = null
    private var mTempDir: File? = null
    private var mCurrentSignedApkFile: File? = null

    override fun nextApk(): Boolean {
        if (!mWrappedApkSource.nextApk()) {
            return false
        }

        prepareSigningConfig()

        if (mTempDir == null) {
            val tempDir = File(mContext.cacheDir, "signing_" + System.nanoTime())
            if (!tempDir.mkdirs())
                throw IOException("Unable to create signing temp dir")
            mTempDir = tempDir
        }

        val tempDir = mTempDir!!
        val apkName = getApkName()
        val unsignedApkFile = File(tempDir, "unsigned_$apkName")
        mWrappedApkSource.openApkInputStream().use { inputStream ->
            FileOutputStream(unsignedApkFile).use { outputStream ->
                IOUtils.copyStream(inputStream, outputStream)
            }
        }

        val signedApkFile = File(tempDir, apkName)
        mCurrentSignedApkFile = signedApkFile
        //noinspection ResultOfMethodCallIgnored
        signedApkFile.delete()
        try {
            ApkSigner.Builder(Collections.singletonList(mSignerConfig!!))
                .setInputApk(unsignedApkFile)
                .setOutputApk(signedApkFile)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .build()
                .sign()
        } finally {
            //noinspection ResultOfMethodCallIgnored
            unsignedApkFile.delete()
        }

        return true
    }

    @Suppress("DEPRECATION")
    private fun prepareSigningConfig() {
        if (mSignerConfig != null)
            return

        Log.d(TAG, "Preparing APK signing config...")

        var privateKey: PrivateKey
        val privateKeyBytes = IOUtils.readStream(mContext.assets.open(ASSET_PRIVATE_KEY))
        privateKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(privateKeyBytes))

        val certificate: X509Certificate = mContext.assets.open(ASSET_CERTIFICATE).use { certificateInputStream ->
            CertificateFactory.getInstance("X.509").generateCertificate(certificateInputStream) as X509Certificate
        }

        mSignerConfig = ApkSigner.SignerConfig.Builder(
            SIGNER_NAME,
            privateKey,
            Collections.singletonList(certificate)
        ).build()
    }

    override fun openApkInputStream(): InputStream {
        return FileInputStream(mCurrentSignedApkFile!!)
    }

    override fun getApkLength(): Long {
        return mCurrentSignedApkFile!!.length()
    }

    override fun getApkName(): String {
        return mWrappedApkSource.getApkName()
    }

    override fun getApkLocalPath(): String {
        return mWrappedApkSource.getApkLocalPath()
    }

    override fun close() {
        if (mTempDir != null) {
            IOUtils.deleteRecursively(mTempDir!!)
            mTempDir = null
        }

        mWrappedApkSource.close()
    }

    override fun getAppName(): String? {
        return mWrappedApkSource.getAppName()
    }

    companion object {
        private const val TAG = "SignerApkSource"
        private const val ASSET_PRIVATE_KEY = "testkey.pk8"
        private const val ASSET_CERTIFICATE = "testkey.x509.der"
        private const val SIGNER_NAME = "CERT"
    }
}
