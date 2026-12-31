package com.aefyr.sai.view

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.widget.AppCompatTextView
import androidx.appcompat.widget.LinearLayoutCompat
import com.aefyr.sai.R
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.utils.Utils
import com.google.android.material.card.MaterialCardView

class ThemeView : MaterialCardView {

    private lateinit var mThemeTitle: TextView
    private lateinit var mThemeMessage: TextView

    constructor(context: Context) : super(context) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        init()
    }

    private fun init() {
        val container = LinearLayoutCompat(getContext())
        container.setOrientation(LinearLayoutCompat.VERTICAL)
        val containerLayoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        containerLayoutParams.gravity = Gravity.CENTER
        addView(container, containerLayoutParams)

        mThemeTitle = AppCompatTextView(getContext())
        mThemeTitle.setGravity(Gravity.CENTER)
        mThemeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        val titleLayoutParams = LinearLayoutCompat.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        container.addView(mThemeTitle, titleLayoutParams)

        mThemeMessage = AppCompatTextView(getContext())
        mThemeMessage.setGravity(Gravity.CENTER)
        mThemeMessage.setVisibility(View.GONE)
        val messageLayoutParams = LinearLayoutCompat.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        container.addView(mThemeMessage, messageLayoutParams)
    }

    fun setTheme(theme: Theme.ThemeDescriptor) {
        mThemeTitle.setText(theme.getName(getContext()))

        val themedContext: Context = ContextThemeWrapper(getContext(), theme.getTheme())
        setCardBackgroundColor(Utils.getThemeColor(themedContext, androidx.appcompat.R.attr.colorPrimary))

        val accentColor = Utils.getThemeColor(themedContext, androidx.appcompat.R.attr.colorAccent)
        setStrokeColor(accentColor)
        mThemeTitle.setTextColor(accentColor)

        if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
            setRippleColor(themedContext.getColorStateList(R.color.selector_theme_card_ripple))
        }

        mThemeMessage.setTextColor(Utils.getThemeColor(themedContext, android.R.attr.textColorPrimary))
    }

    fun setMessage(message: CharSequence?) {
        if (message == null) {
            mThemeMessage.setVisibility(View.GONE)
        } else {
            mThemeMessage.setVisibility(View.VISIBLE)
            mThemeMessage.setText(message)
        }
    }

    fun setMessage(@StringRes message: Int) {
        mThemeMessage.setVisibility(View.VISIBLE)
        mThemeMessage.setText(message)
    }
}
