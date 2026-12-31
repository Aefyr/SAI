package com.aefyr.sai.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.aefyr.sai.R
import com.aefyr.sai.ui.fragments.BackupManageAppFragment

class BackupManageAppActivity : ThemedActivity(), BackupManageAppFragment.DismissDelegate {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup_manage_app)

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                .add(R.id.fragment_container_backup_app_details, BackupManageAppFragment.newInstance(getIntent().getStringExtra(EXTRA_PKG)!!))
                .commitNow()
        }
    }

    override fun dismiss(fragment: BackupManageAppFragment) {
        finish()
    }

    companion object {
        private const val EXTRA_PKG = "pkg"

        @JvmStatic
        fun start(context: Context, pkg: String?) {
            val intent = Intent(context, BackupManageAppActivity::class.java)
            intent.putExtra(EXTRA_PKG, pkg)
            context.startActivity(intent)
        }
    }
}
