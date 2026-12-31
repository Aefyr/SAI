package com.aefyr.sai.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.preference.PreferenceManager
import com.aefyr.sai.R
import com.aefyr.sai.ui.fragments.miui.MiEntryFragment
import com.aefyr.sai.utils.PreferencesKeys

class MiActivity : ThemedActivity(), MiEntryFragment.OnContinueListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mi)

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.mi_fragment_container, MiEntryFragment())
                .commitNow()
        }
    }

    override fun onContinue() {
        PreferenceManager.getDefaultSharedPreferences(this).edit().putBoolean(PreferencesKeys.MIUI_WARNING_SHOWN, true).apply()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
