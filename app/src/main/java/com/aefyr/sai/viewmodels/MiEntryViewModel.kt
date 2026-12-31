package com.aefyr.sai.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.utils.MiuiUtils
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class MiEntryViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val CONTINUE_DELAY_SECONDS = 30
    }

    private var mTimerScheduledFuture: ScheduledFuture<*>? = null

    private var mCountdown: Int = CONTINUE_DELAY_SECONDS
    private val mCountdownLiveData: MutableLiveData<Int> = MutableLiveData(CONTINUE_DELAY_SECONDS)

    private val mPaused: AtomicBoolean = AtomicBoolean(false)

    init {
        if (!MiuiUtils.isFixedMiui()) {
            val scheduler = Executors.newScheduledThreadPool(1)
            mTimerScheduledFuture = scheduler.scheduleWithFixedDelay(Runnable {
                if (mPaused.get())
                    return@Runnable

                mCountdown--
                mCountdownLiveData.postValue(mCountdown)

                if (mCountdown == 0)
                    mTimerScheduledFuture?.cancel(false)
            }, 0, 1, TimeUnit.SECONDS)
        } else {
            mCountdown = 0
            mCountdownLiveData.value = mCountdown
        }
    }

    fun getCountdown(): LiveData<Int> {
        return mCountdownLiveData
    }

    fun setPaused(paused: Boolean) {
        mPaused.set(paused)
    }

    override fun onCleared() {
        if (mTimerScheduledFuture != null)
            mTimerScheduledFuture?.cancel(false)
    }
}
