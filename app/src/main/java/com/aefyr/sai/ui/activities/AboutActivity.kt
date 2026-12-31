package com.aefyr.sai.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.legal.DefaultLegalStuffProvider
import com.aefyr.sai.legal.LegalStuffProvider
import com.aefyr.sai.ui.fragments.SuperSecretPreferencesFragment

class AboutActivity : ThemedActivity() {

    private lateinit var mLegalStuffProvider: LegalStuffProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        mLegalStuffProvider = DefaultLegalStuffProvider.getInstance(this)

        findViewById<TextView>(R.id.tv_about_app).text =
            String.format("%s %s", getString(R.string.app_name_full), BuildConfig.VERSION_NAME)
        findViewById<View>(R.id.button_about_source).setOnClickListener { openLink(getString(R.string.about_source_link)) }
        findViewById<View>(R.id.button_about_donate).setOnClickListener { openLink(getString(R.string.about_donate_link)) }
        findViewById<View>(R.id.button_about_licenses).setOnClickListener { startActivity(Intent(this, LicensesActivity::class.java)) }
        findViewById<View>(R.id.button_about_translate).setOnClickListener { openLink(getString(R.string.about_translate_link)) }
        findViewById<View>(R.id.button_about_privacy_policy).setOnClickListener { openLink(mLegalStuffProvider.getPrivacyPolicyUrl()) }
        findViewById<View>(R.id.button_about_eula).setOnClickListener { openLink(mLegalStuffProvider.getEulaUrl()) }

        findViewById<View>(R.id.iv_about_logo).setOnClickListener { sLogoClicksCount++ }
        findViewById<View>(R.id.iv_about_logo).setOnLongClickListener {
            if (sLogoClicksCount >= 3)
                PreferencesActivity.open(this, SuperSecretPreferencesFragment::class.java, getString(R.string.sss))

            sLogoClicksCount >= 3
        }

        if (!mLegalStuffProvider.hasPrivacyPolicy()) {
            findViewById<View>(R.id.button_about_privacy_policy).visibility = View.GONE
        }
        if (!mLegalStuffProvider.hasEula()) {
            findViewById<View>(R.id.button_about_eula).visibility = View.GONE
        }
    }

    private fun openLink(link: String?) {
        val openLinkIntent = Intent(Intent.ACTION_VIEW)
        openLinkIntent.setData(Uri.parse(link))
        startActivity(openLinkIntent)
    }

    companion object {
        private var sLogoClicksCount = 0
    }
}
