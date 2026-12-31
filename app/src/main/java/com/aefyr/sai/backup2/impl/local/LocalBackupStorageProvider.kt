package com.aefyr.sai.backup2.impl.local

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import androidx.annotation.Nullable
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.backup2.BackupStorage
import com.aefyr.sai.backup2.BackupStorageProvider
import com.aefyr.sai.backup2.impl.local.prefs.LocalBackupStoragePrefConstants
import com.aefyr.sai.backup2.impl.local.ui.fragments.LocalBackupStorageSettingsFragment
import com.aefyr.sai.backup2.impl.local.ui.fragments.LocalBackupStorageSetupFragment
import com.aefyr.sai.utils.saf.SafUtils
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class LocalBackupStorageProvider private constructor(context: Context) : BackupStorageProvider, SharedPreferences.OnSharedPreferenceChangeListener {
    private val mContext: Context
    private val mPrefs: SharedPreferences
    private val mStorage: LocalBackupStorage

    private val mIsSetup = AtomicBoolean(false)
    private val mIsSetupLiveData = MutableLiveData<Boolean>(false)

    private val mConfigChangeListeners: MutableMap<OnConfigChangeListener, OnConfigChangeListenerHandlerWrapper> = ConcurrentHashMap()

    init {
        mContext = context.getApplicationContext()
        mPrefs = context.getSharedPreferences(LocalBackupStoragePrefConstants.PREFS_NAME, Context.MODE_PRIVATE)
        mStorage = LocalBackupStorage(this, mContext)

        mPrefs.registerOnSharedPreferenceChangeListener(this)

        val backupDirUri = getBackupDirUri()
        if (backupDirUri != null && !isUriValid(backupDirUri)) {
            mPrefs.edit().remove(LocalBackupStoragePrefConstants.KEY_BACKUP_DIR_URI).apply()
        }

        invalidateIsSetup()

        sInstance = this
    }

    override fun getId(): String {
        return STORAGE_ID
    }

    override fun getName(): String {
        return mContext.getString(R.string.backup_lbs_provider_name)
    }

    override fun createSettingsFragment(): Fragment {
        return LocalBackupStorageSettingsFragment.newInstance()
    }

    override fun getIsSetupLiveData(): LiveData<Boolean> {
        return mIsSetupLiveData
    }

    override fun createSetupFragment(): Fragment {
        return LocalBackupStorageSetupFragment.newInstance()
    }

    override fun isSetup(): Boolean {
        return mIsSetup.get()
    }

    override fun getStorage(): BackupStorage {
        return mStorage
    }

    @Nullable
    fun getBackupDirUri(): Uri? {
        val rawUri = mPrefs.getString(LocalBackupStoragePrefConstants.KEY_BACKUP_DIR_URI, null)
            ?: return null

        return Uri.parse(rawUri)
    }

    fun setBackupDirUri(uri: Uri) {
        mPrefs.edit().putString(LocalBackupStoragePrefConstants.KEY_BACKUP_DIR_URI, uri.toString()).apply()
    }

    fun getBackupNameFormat(): String {
        return mPrefs.getString(
            LocalBackupStoragePrefConstants.KEY_BACKUP_FILE_NAME_FORMAT,
            LocalBackupStoragePrefConstants.DEFAULT_VALUE_BACKUP_FILE_NAME_FORMAT
        ) ?: LocalBackupStoragePrefConstants.DEFAULT_VALUE_BACKUP_FILE_NAME_FORMAT
    }

    fun setBackupNameFormat(format: String) {
        mPrefs.edit().putString(LocalBackupStoragePrefConstants.KEY_BACKUP_FILE_NAME_FORMAT, format).apply()
    }

    fun addOnConfigChangeListener(listener: OnConfigChangeListener, handler: Handler) {
        mConfigChangeListeners[listener] = OnConfigChangeListenerHandlerWrapper(listener, handler)
    }

    fun removeOnConfigChangeListener(listener: OnConfigChangeListener) {
        mConfigChangeListeners.remove(listener)
    }

    private fun isUriValid(uri: Uri): Boolean {
        val docFile = SafUtils.docFileFromTreeUriOrFileUri(mContext, uri)
        return docFile != null && docFile.canRead() && docFile.canWrite()
    }

    private fun notifyBackupDirChanged() {
        for (listener in mConfigChangeListeners.values)
            listener.onBackupDirChanged()
    }

    private fun invalidateIsSetup() {
        mIsSetup.set(getBackupDirUri() != null)
        mIsSetupLiveData.postValue(mIsSetup.get())
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (LocalBackupStoragePrefConstants.KEY_BACKUP_DIR_URI == key) {
            invalidateIsSetup()
            notifyBackupDirChanged()
        }
    }

    interface OnConfigChangeListener {

        fun onBackupDirChanged()

    }

    private class OnConfigChangeListenerHandlerWrapper(
        private val mListener: OnConfigChangeListener,
        private val mHandler: Handler
    ) : OnConfigChangeListener {

        override fun onBackupDirChanged() {
            mHandler.post { mListener.onBackupDirChanged() }
        }
    }

    companion object {
        @JvmField
        val STORAGE_ID: String = BuildConfig.APPLICATION_ID + ".local_storage"

        private var sInstance: LocalBackupStorageProvider? = null

        @JvmStatic
        fun getInstance(context: Context): LocalBackupStorageProvider {
            synchronized(LocalBackupStorageProvider::class.java) {
                var instance = sInstance
                if (instance == null) {
                    instance = LocalBackupStorageProvider(context)
                }
                return instance
            }
        }
    }
}
