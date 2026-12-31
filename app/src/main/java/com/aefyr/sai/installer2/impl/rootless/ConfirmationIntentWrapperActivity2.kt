package com.aefyr.sai.installer2.impl.rootless

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.aefyr.sai.utils.Logs

class ConfirmationIntentWrapperActivity2 : AppCompatActivity() {

    private var mFinishedProperly = false

    private var mSessionId = 0
    private var mConfirmationIntent: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val intent = getIntent()

        mSessionId = intent.getIntExtra(EXTRA_SESSION_ID, -1)
        mConfirmationIntent = intent.getParcelableExtra<Intent>(EXTRA_CONFIRMATION_INTENT)

        if (savedInstanceState == null) {
            try {
                startActivityForResult(mConfirmationIntent!!, REQUEST_CODE_CONFIRM_INSTALLATION)
            } catch (e: Exception) {
                Logs.logException(e)
                sendErrorBroadcast(mSessionId, RootlessSaiPiBroadcastReceiver.STATUS_BAD_ROM)
                finish()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_CONFIRM_INSTALLATION) {
            mFinishedProperly = true
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        if (isFinishing() && !mFinishedProperly)
            start(this, mSessionId, mConfirmationIntent) //Because if user doesn't confirm/cancel the installation, PackageInstaller session will hang
    }

    private fun sendErrorBroadcast(sessionID: Int, status: Int) {
        val statusIntent = Intent(RootlessSaiPiBroadcastReceiver.ACTION_DELIVER_PI_EVENT)
        statusIntent.setPackage(getPackageName())
        statusIntent.putExtra(PackageInstaller.EXTRA_STATUS, status)
        statusIntent.putExtra(PackageInstaller.EXTRA_SESSION_ID, sessionID)

        sendBroadcast(statusIntent)
    }

    companion object {
        private const val EXTRA_CONFIRMATION_INTENT = "confirmation_intent"
        const val EXTRA_SESSION_ID = "session_id"

        private const val REQUEST_CODE_CONFIRM_INSTALLATION = 322

        @JvmStatic
        fun start(c: Context, sessionId: Int, confirmationIntent: Intent?) {
            val intent = Intent(c, ConfirmationIntentWrapperActivity2::class.java)
            intent.putExtra(EXTRA_CONFIRMATION_INTENT, confirmationIntent)
            intent.putExtra(EXTRA_SESSION_ID, sessionId)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            c.startActivity(intent)
        }
    }
}
