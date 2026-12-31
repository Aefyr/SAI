package com.aefyr.sai.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.aefyr.sai.R
import com.aefyr.sai.billing.BillingManager
import com.aefyr.sai.billing.DefaultBillingManager
import com.aefyr.sai.ui.fragments.DonateFragment

class DonateActivity : ThemedActivity() {

    private lateinit var mBillingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_donate)

        mBillingManager = DefaultBillingManager.getInstance(this)

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                .add(R.id.fragment_container_donate, DonateFragment())
                .commitNow()
        }
    }

    override fun onResume() {
        super.onResume()
        mBillingManager.refresh()
    }

    companion object {
        @JvmStatic
        fun start(context: Context) {
            context.startActivity(Intent(context, DonateActivity::class.java))
        }
    }
}
