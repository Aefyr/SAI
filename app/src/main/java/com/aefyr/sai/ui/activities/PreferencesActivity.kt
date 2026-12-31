package com.aefyr.sai.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.view.coolbar.Coolbar
import java.lang.reflect.Constructor
import java.util.Objects

class PreferencesActivity : ThemedActivity() {

    private lateinit var mCoolbar: Coolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_preferences)

        mCoolbar = findViewById<Coolbar>(R.id.coolbar)
        mCoolbar.setTitle(getIntent().getStringExtra(Intent.EXTRA_TITLE))

        val fm = getSupportFragmentManager()
        var mPreferencesFragment = fm.findFragmentByTag(TAG_PREFERENCES_FRAGMENT) as PreferenceFragmentCompat?
        if (mPreferencesFragment != null)
            return

        mPreferencesFragment = createNewPrefsFragment()
        fm.beginTransaction().add(R.id.container, mPreferencesFragment, TAG_PREFERENCES_FRAGMENT).commit()
    }

    private fun createNewPrefsFragment(): PreferenceFragmentCompat {
        try {
            @Suppress("UNCHECKED_CAST")
            val prefsFragmentClass = Class.forName(getIntent().getStringExtra(EXTRA_PREF_FRAGMENT_CLASS)) as Class<out PreferenceFragmentCompat>
            val zeroArgsConstructor: Constructor<*> = prefsFragmentClass.getConstructor()
            return zeroArgsConstructor.newInstance() as PreferenceFragmentCompat
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    companion object {
        private const val TAG_PREFERENCES_FRAGMENT = "preferences"
        private const val EXTRA_PREF_FRAGMENT_CLASS = BuildConfig.APPLICATION_ID + ".extra.PreferencesActivity.PREF_FRAGMENT_CLASS"
        private const val EXTRA_TITLE = BuildConfig.APPLICATION_ID + ".extra.PreferencesActivity.TITLE"

        /**
         * Open PreferencesActivity that will display [prefFragmentClass] fragment.
         * Passed fragment class must be as descendant of PreferenceFragmentCompat and have a zero arguments constructor
         *
         * @param c                  context
         * @param prefsFragmentClass class of the fragment that will be wrapped in this PreferencesActivity
         */
        @JvmStatic
        fun open(c: Context, prefsFragmentClass: Class<out PreferenceFragmentCompat>, title: CharSequence?) {
            val intent = Intent(c, PreferencesActivity::class.java)
            intent.putExtra(EXTRA_PREF_FRAGMENT_CLASS, Objects.requireNonNull(prefsFragmentClass.getCanonicalName()))
            intent.putExtra(Intent.EXTRA_TITLE, title)
            c.startActivity(intent)
        }
    }
}
