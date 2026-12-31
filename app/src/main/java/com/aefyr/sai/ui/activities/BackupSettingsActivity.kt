package com.aefyr.sai.ui.activities

import android.os.Bundle
import androidx.fragment.app.Fragment
import com.aefyr.sai.R
import com.aefyr.sai.backup2.BackupStorageProvider
import com.aefyr.sai.backup2.impl.DefaultBackupManager

class BackupSettingsActivity : ThemedActivity() {

    internal var mCurrentFragment: Fragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup_settings)

        mCurrentFragment = getSupportFragmentManager().findFragmentByTag(FRAGMENT_TAG)

        val storageProvider: BackupStorageProvider = DefaultBackupManager.getInstance(this).getDefaultBackupStorageProvider()

        //TODO probably cache current fragment type to avoid creating a new fragment on activity recreation
        storageProvider.getIsSetupLiveData().observe(this) { isSetup ->
            val currentFragment = mCurrentFragment
            if (currentFragment != null) {
                getSupportFragmentManager().beginTransaction()
                    .remove(currentFragment)
                    .commitNow()

                mCurrentFragment = null
            }

            val newFragment = if (isSetup) storageProvider.createSettingsFragment() else storageProvider.createSetupFragment()
            mCurrentFragment = newFragment
            getSupportFragmentManager().beginTransaction()
                .add(R.id.fragment_container_backup_settings, newFragment, FRAGMENT_TAG)
                .commitNow()
        }
    }

    companion object {
        private const val FRAGMENT_TAG = "whatever"
    }
}
