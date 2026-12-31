package com.aefyr.sai.ui.activities

import androidx.core.content.IntentCompat
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.aefyr.sai.R
import com.aefyr.sai.installer.rootless.RootlessSAIPIService
import com.aefyr.sai.utils.Logs

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
class ConfirmationIntentWrapperActivity : AppCompatActivity() {

    /**
     * Used to send abort event when this activity is force closed due to MainActivity being started from launcher/open with.
     * I'm not really sure why this works (Why isn't onActivityResult called on force close, also why this activity even gets destroyed when MainActivity is started), but if it doesn't, the only bad thing that will happen is the thing this prevents, so that's fine.
     */
    private var mFinishedProperly = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val intent = getIntent()

        val confirmationIntent = IntentCompat.getParcelableExtra(intent, EXTRA_CONFIRMATION_INTENT, Intent::class.java)
        try {
            startActivityForResult(confirmationIntent!!, REQUEST_CODE_CONFIRM_INSTALLATION)
        } catch (e: Exception) {
            Logs.logException(e)
            sendErrorBroadcast(intent.getIntExtra(RootlessSAIPIService.EXTRA_SESSION_ID, -1), getString(R.string.installer_error_lidl_rom))
            finish()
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

        if (!mFinishedProperly) {
            val intent = getIntent()
            sendErrorBroadcast(intent.getIntExtra(RootlessSAIPIService.EXTRA_SESSION_ID, -1), getString(R.string.installer_error_aborted))
        }
    }

    private fun sendErrorBroadcast(sessionID: Int, error: String) {
        val statusIntent = Intent(RootlessSAIPIService.ACTION_INSTALLATION_STATUS_NOTIFICATION)
        statusIntent.setPackage(packageName)
        statusIntent.putExtra(RootlessSAIPIService.EXTRA_INSTALLATION_STATUS, RootlessSAIPIService.STATUS_FAILURE)
        statusIntent.putExtra(RootlessSAIPIService.EXTRA_SESSION_ID, sessionID)
        statusIntent.putExtra(RootlessSAIPIService.EXTRA_ERROR_DESCRIPTION, error)

        sendBroadcast(statusIntent)
    }

    companion object {
        private const val EXTRA_CONFIRMATION_INTENT = "confirmation_intent"

        private const val REQUEST_CODE_CONFIRM_INSTALLATION = 322

        @JvmStatic
        fun start(c: Context, sessionId: Int, confirmationIntent: Intent?) {
            val intent = Intent(c, ConfirmationIntentWrapperActivity::class.java)
            intent.putExtra(EXTRA_CONFIRMATION_INTENT, confirmationIntent)
            intent.putExtra(RootlessSAIPIService.EXTRA_SESSION_ID, sessionId)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            c.startActivity(intent)
        }
    }
}
