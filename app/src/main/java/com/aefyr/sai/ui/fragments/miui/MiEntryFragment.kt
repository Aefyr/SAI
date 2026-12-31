package com.aefyr.sai.ui.fragments.miui

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import com.aefyr.sai.R
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment
import com.aefyr.sai.ui.fragments.SaiBaseFragment
import com.aefyr.sai.utils.MiuiUtils
import com.aefyr.sai.viewmodels.MiEntryViewModel

class MiEntryFragment : SaiBaseFragment() {

    private var mViewModel: MiEntryViewModel? = null

    override fun layoutId(): Int {
        return R.layout.fragment_mi_entry
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mViewModel = ViewModelProvider(this).get(MiEntryViewModel::class.java)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMD3Animations()

        findViewById<TextView>(R.id.tv_mi_miui_ver).setText(getString(R.string.mi_miui_version, MiuiUtils.getMiuiVersionName(), MiuiUtils.getMiuiVersionCode(), MiuiUtils.getActualMiuiVersion()))

        findViewById<View>(R.id.button_mi_open_dev_settings).setOnClickListener { openDevSettings() }

        val continueButton = findViewById<Button>(R.id.button_mi_continue)
        continueButton.setOnClickListener { doContinue() }
        mViewModel?.getCountdown()?.observe(getViewLifecycleOwner()) { countdown ->
            if (countdown == 0) {
                continueButton.setEnabled(true)
                continueButton.setText(R.string.mi_continue)
            } else {
                continueButton.setEnabled(false)
                continueButton.setText(getString(R.string.mi_continue_countdown, countdown))
            }
        }
    }

    override fun onPause() {
        super.onPause()
        mViewModel?.setPaused(true)
    }

    override fun onResume() {
        super.onResume()
        mViewModel?.setPaused(false)
    }

    private fun setupMD3Animations() {
        val title = findViewById<TextView>(R.id.tv_mi_entry_title)

        val titleColorLiveData = MutableLiveData<Int>(title.getCurrentTextColor())
        val titleScaleLiveData = MutableLiveData<Float>(1f)
        titleColorLiveData.observe(getViewLifecycleOwner()) { color -> title.setTextColor(color) }
        titleScaleLiveData.observe(getViewLifecycleOwner()) { scale ->
            title.setScaleX(scale)
            title.setScaleY(scale)
        }

        val textColorAnimator = ValueAnimator.ofArgb(Color.parseColor("#FF0000"), Color.parseColor("#FF7F00"),
                Color.parseColor("#FFFF00"), Color.parseColor("#00FF00"), Color.parseColor("#0000FF"), Color.parseColor("#2E2B5F"), Color.parseColor("#8B00FF"), Color.parseColor("#FF0000"))
        textColorAnimator.setDuration(3000)
        textColorAnimator.setRepeatMode(ValueAnimator.RESTART)
        textColorAnimator.setRepeatCount(ValueAnimator.INFINITE)
        textColorAnimator.addUpdateListener { animation -> titleColorLiveData.setValue(animation.getAnimatedValue() as Int) }
        textColorAnimator.start()

        val titleScaleAnimator = ValueAnimator.ofFloat(1f, 0.75f)
        titleScaleAnimator.setDuration(400)
        titleScaleAnimator.setRepeatMode(ValueAnimator.REVERSE)
        titleScaleAnimator.setRepeatCount(ValueAnimator.INFINITE)
        titleScaleAnimator.addUpdateListener { animation -> titleScaleLiveData.setValue(animation.getAnimatedValue() as Float) }
        titleScaleAnimator.start()
    }

    private fun openDevSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (e: Exception) {
            SimpleAlertDialogFragment.newInstance(getString(R.string.error), getString(R.string.installer_miui_warning_oof)).show(getChildFragmentManager(), "alert_oof")
        }
    }

    private fun doContinue() {
        try {
            val listener: OnContinueListener? = if (getParentFragment() != null)
                getParentFragment() as OnContinueListener?
            else
                getActivity() as OnContinueListener?

            if (listener != null)
                listener.onContinue()
        } catch (e: Exception) {
            throw IllegalStateException("OnContinueListener not implemented in host")
        }
    }

    interface OnContinueListener {

        fun onContinue()
    }
}
