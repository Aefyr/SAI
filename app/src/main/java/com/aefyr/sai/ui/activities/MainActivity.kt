package com.aefyr.sai.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.aefyr.sai.R
import com.aefyr.sai.backup2.impl.DefaultBackupManager
import com.aefyr.sai.billing.BillingManager
import com.aefyr.sai.billing.DefaultBillingManager
import com.aefyr.sai.ui.fragments.BackupFragment
import com.aefyr.sai.ui.fragments.Installer2Fragment
import com.aefyr.sai.ui.fragments.InstallerFragment
import com.aefyr.sai.ui.fragments.LegacyInstallerFragment
import com.aefyr.sai.ui.fragments.PreferencesFragment
import com.aefyr.sai.utils.FragmentNavigator
import com.aefyr.sai.utils.MiuiUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.PreferencesKeys
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView

class MainActivity : ThemedActivity(), NavigationBarView.OnItemSelectedListener, FragmentNavigator.FragmentFactory {

    private lateinit var mBottomNavigationView: BottomNavigationView

    private lateinit var mFragmentNavigator: FragmentNavigator

    private var mInstallerFragment: InstallerFragment? = null

    private var mIsNavigationEnabled = true

    private lateinit var mBillingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        PermissionsUtils.checkAndRequestNotificationPermission(this)

        mBillingManager = DefaultBillingManager.getInstance(this)

        //TODO is this ok?
        DefaultBackupManager.getInstance(this)

        showMiuiWarning()

        mBottomNavigationView = findViewById(R.id.bottomnav_main)
        mBottomNavigationView.setOnItemSelectedListener(this)

        mFragmentNavigator = FragmentNavigator(savedInstanceState,
            supportFragmentManager, R.id.container_main, this)
        mInstallerFragment = mFragmentNavigator.findFragmentByTag("installer")
        if (savedInstanceState == null)
            mFragmentNavigator.switchTo("installer")

        val intent = getIntent()
        val data = intent.data
        if (Intent.ACTION_VIEW == intent.action && data != null) {
            deliverActionViewUri(data)
            getIntent().setData(null)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val data = intent.data
        if (Intent.ACTION_VIEW == intent.action && data != null) {
            deliverActionViewUri(data)
        }
    }

    private fun deliverActionViewUri(uri: Uri) {
        if (!mIsNavigationEnabled) {
            Toast.makeText(this, R.string.main_navigation_disabled, Toast.LENGTH_SHORT).show()
            return
        }
        mBottomNavigationView.menu.getItem(0).isChecked = true
        mFragmentNavigator.switchTo("installer")
        getInstallerFragment().handleActionView(uri)
    }

    private fun showMiuiWarning() {
        if (MiuiUtils.isMiui() && !PreferenceManager.getDefaultSharedPreferences(this).getBoolean(PreferencesKeys.MIUI_WARNING_SHOWN, false)) {
            startActivity(Intent(this, MiActivity::class.java))
            finish()
        }
    }

    fun setNavigationEnabled(enabled: Boolean) {
        mIsNavigationEnabled = enabled

        for (i in 0 until mBottomNavigationView.menu.size()) {
            mBottomNavigationView.menu.getItem(i).isEnabled = enabled
        }
        mBottomNavigationView.animate()
            .alpha(if (enabled) 1f else 0.4f)
            .setDuration(300L)
            .start()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val itemId = item.itemId
        when (itemId) {
            R.id.menu_installer -> {
                mFragmentNavigator.switchTo("installer")
            }
            R.id.menu_backup -> {
                mFragmentNavigator.switchTo("backup")
            }
            R.id.menu_settings -> {
                mFragmentNavigator.switchTo("settings")
            }
        }

        return true
    }

    override fun createFragment(tag: String): Fragment {
        when (tag) {
            "installer" -> return getInstallerFragment()
            "backup" -> return BackupFragment()
            "settings" -> return PreferencesFragment()
        }

        throw IllegalArgumentException("Unknown fragment tag: $tag")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mFragmentNavigator.writeStateToBundle(outState)
    }

    private fun getInstallerFragment(): InstallerFragment {
        var fragment = mInstallerFragment
        if (fragment == null) {
            fragment = if (PreferencesHelper.getInstance(this).useOldInstaller()) LegacyInstallerFragment() else Installer2Fragment()
            mInstallerFragment = fragment
        }
        return fragment
    }

    override fun onResume() {
        super.onResume()
        mBillingManager.refresh()
    }
}
