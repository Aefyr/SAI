package com.aefyr.sai.ui.activities

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

class ApkActionViewProxyActivity : ThemedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Intent.ACTION_VIEW != intent.action || intent.data == null) {
            finish()
            return
        }

        val mainActivityIntent = Intent(this, MainActivity::class.java)
        mainActivityIntent.setAction(intent.action)
        mainActivityIntent.setData(intent.data)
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
