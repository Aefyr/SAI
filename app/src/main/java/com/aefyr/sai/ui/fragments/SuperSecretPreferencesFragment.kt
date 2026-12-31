package com.aefyr.sai.ui.fragments

import android.os.Bundle

import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat

import com.aefyr.sai.R
import com.aefyr.sai.utils.DbgPreferencesKeys

class SuperSecretPreferencesFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.preferences_super_secret)

        findPreference<Preference>(DbgPreferencesKeys.TEST_CRASH)!!.setOnPreferenceClickListener { _ ->
            throw RuntimeException("Test Crash")
        }
    }
}
