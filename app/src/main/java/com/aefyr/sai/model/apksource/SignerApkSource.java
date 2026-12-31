package com.aefyr.sai.model.apksource;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import com.aefyr.sai.utils.IOUtils;
import com.android.apksig.ApkSigner;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Collections;

public class SignerApkSource implements ApkSource {
    private static final String TAG = "SignerApkSource";
    private static final String ASSET_PRIVATE_KEY = "testkey.pk8";
    private static final String ASSET_CERTIFICATE = "testkey.x509.der";
    private static final String SIGNER_NAME = "CERT";

    private final ApkSource mWrappedApkSource;
    private final Context mContext;

    private ApkSigner.SignerConfig mSignerConfig;
    private File mTempDir;
    private File mCurrentSignedApkFile;

    public SignerApkSource(Context c, ApkSource apkSource) {
        mContext = c.getApplicationContext();
        mWrappedApkSource = apkSource;
    }

    @Override
    public boolean nextApk() throws Exception {
        if (!mWrappedApkSource.nextApk()) {
            return false;
        }

        prepareSigningConfig();

        if (mTempDir == null) {
            mTempDir = new File(mContext.getCacheDir(), "signing_" + System.nanoTime());
            if (!mTempDir.mkdirs())
                throw new IOException("Unable to create signing temp dir");
        }

        String apkName = getApkName();
        File unsignedApkFile = new File(mTempDir, "unsigned_" + apkName);
        try (InputStream inputStream = mWrappedApkSource.openApkInputStream(); OutputStream outputStream = new FileOutputStream(unsignedApkFile)) {
            IOUtils.copyStream(inputStream, outputStream);
        }

        mCurrentSignedApkFile = new File(mTempDir, apkName);
        //noinspection ResultOfMethodCallIgnored
        mCurrentSignedApkFile.delete();
        try {
            new ApkSigner.Builder(Collections.singletonList(mSignerConfig))
                    .setInputApk(unsignedApkFile)
                    .setOutputApk(mCurrentSignedApkFile)
                    .setV1SigningEnabled(true)
                    .setV2SigningEnabled(true)
                    .setV3SigningEnabled(true)
                    .build()
                    .sign();
        } finally {
            //noinspection ResultOfMethodCallIgnored
            unsignedApkFile.delete();
        }

        return true;
    }

    private void prepareSigningConfig() throws Exception {
        if (mSignerConfig != null)
            return;

        Log.d(TAG, "Preparing APK signing config...");

        PrivateKey privateKey;
        byte[] privateKeyBytes = IOUtils.readStream(mContext.getAssets().open(ASSET_PRIVATE_KEY));
        privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));

        X509Certificate certificate;
        try (InputStream certificateInputStream = mContext.getAssets().open(ASSET_CERTIFICATE)) {
            certificate = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(certificateInputStream);
        }

        mSignerConfig = new ApkSigner.SignerConfig.Builder(
                SIGNER_NAME,
                privateKey,
                Collections.singletonList(certificate))
                .build();
    }

    @Override
    public InputStream openApkInputStream() throws Exception {
        return new FileInputStream(mCurrentSignedApkFile);
    }

    @Override
    public long getApkLength() {
        return mCurrentSignedApkFile.length();
    }

    @Override
    public String getApkName() throws Exception {
        return mWrappedApkSource.getApkName();
    }

    @Override
    public String getApkLocalPath() throws Exception {
        return mWrappedApkSource.getApkLocalPath();
    }

    @Override
    public void close() throws Exception {
        if (mTempDir != null) {
            IOUtils.deleteRecursively(mTempDir);
            mTempDir = null;
        }

        mWrappedApkSource.close();
    }

    @Nullable
    @Override
    public String getAppName() {
        return mWrappedApkSource.getAppName();
    }
}
