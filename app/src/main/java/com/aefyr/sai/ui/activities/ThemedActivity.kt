package com.aefyr.sai.ui.activities

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.aefyr.sai.utils.Theme

@SuppressLint("Registered") //This is only a base class for other activities
open class ThemedActivity : AppCompatActivity() {

    private var mAppliedTheme: Theme.ThemeDescriptor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        mAppliedTheme = Theme.apply(this)
        Theme.observe(this, this) { theme ->
            if (!theme.equals(mAppliedTheme))
                recreate()
        }
        super.onCreate(savedInstanceState)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }
}
