package com.aefyr.sai.utils

import android.annotation.SuppressLint

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

import androidx.core.app.NotificationManagerCompat

/**
 * Manages delaying notification to avoid going over notifications per second limit
 */
class NotificationHelper private constructor(c: Context) {

    private var mContext: Context = c.applicationContext
    private var mNotificationManager: NotificationManagerCompat = NotificationManagerCompat.from(mContext)
    private var mHandler: Handler = Handler(Looper.getMainLooper())

    private var mLastNotificationTime: Long = 0

    init {
        sInstance = this
    }

    /**
     * Post notification when possible or skip it, if it is skipable
     *
     * @param tag          tag on the notification
     * @param id           id of the notification
     * @param notification notification to post
     * @param skipable     if notification can be skipped (such as progress notifications)
     */
    @Synchronized
    fun notify(tag: String?, id: Int, notification: Notification, skipable: Boolean) {
        val timeSinceLastNotification = SystemClock.uptimeMillis() - mLastNotificationTime

        if (timeSinceLastNotification < NOTIFICATION_CD) {
            if (!skipable) {
                mHandler.postAtTime({
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            && mContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                        return@postAtTime
                    mNotificationManager.notify(tag, id, notification)
                }, mLastNotificationTime + NOTIFICATION_CD)
                mLastNotificationTime += NOTIFICATION_CD
            }
            return
        }

        mLastNotificationTime = SystemClock.uptimeMillis()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && mContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            return

        mNotificationManager.notify(tag, id, notification)
    }

    fun cancel(tag: String?, id: Int) {
        mNotificationManager.cancel(tag, id)
    }

    companion object {
        private const val NOTIFICATION_CD = 1000L / 4

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: NotificationHelper? = null

        @JvmStatic
        fun getInstance(context: Context): NotificationHelper {
            synchronized(NotificationHelper::class.java) {
                return sInstance ?: NotificationHelper(context)
            }
        }
    }
}
