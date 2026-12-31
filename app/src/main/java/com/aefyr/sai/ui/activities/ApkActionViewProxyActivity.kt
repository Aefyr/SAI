package com.aefyr.sai.ui.activities

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

class ApkActionViewProxyActivity : ThemedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Intent.ACTION_VIEW.equals(getIntent().getAction()) || getIntent().getData() == null) {
            finish()
            return
        }

        val mainActivityIntent = Intent(this, MainActivity::class.java)
        mainActivityIntent.setAction(getIntent().getAction())
        mainActivityIntent.setData(getIntent().getData())
        startActivity(mainActivityIntent)

        finish()
    }

    companion object {
        @JvmStatic
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, ApkActionViewProxyActivity::class.java)
        }
    }
}
