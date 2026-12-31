package com.aefyr.sai.view

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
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
        val container = LinearLayoutCompat(context)
        container.orientation = LinearLayoutCompat.VERTICAL
        val containerLayoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        containerLayoutParams.gravity = Gravity.CENTER
        addView(container, containerLayoutParams)

        mThemeTitle = AppCompatTextView(context)
        mThemeTitle.setGravity(Gravity.CENTER)
        mThemeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        val titleLayoutParams = LinearLayoutCompat.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        container.addView(mThemeTitle, titleLayoutParams)

        mThemeMessage = AppCompatTextView(context)
        mThemeMessage.setGravity(Gravity.CENTER)
        mThemeMessage.visibility = GONE
        val messageLayoutParams = LinearLayoutCompat.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        container.addView(mThemeMessage, messageLayoutParams)
    }

    fun setTheme(theme: Theme.ThemeDescriptor) {
        mThemeTitle.text = theme.getName(context)

        val themedContext: Context = ContextThemeWrapper(context, theme.getTheme())
        setCardBackgroundColor(Utils.getThemeColor(themedContext, androidx.appcompat.R.attr.colorPrimary))

        val accentColor = Utils.getThemeColor(themedContext, androidx.appcompat.R.attr.colorAccent)
        strokeColor = accentColor
        mThemeTitle.setTextColor(accentColor)

        if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
            rippleColor = themedContext.getColorStateList(R.color.selector_theme_card_ripple)
        }

        mThemeMessage.setTextColor(Utils.getThemeColor(themedContext, android.R.attr.textColorPrimary))
    }

    fun setMessage(message: CharSequence?) {
        if (message == null) {
            mThemeMessage.visibility = GONE
        } else {
            mThemeMessage.visibility = VISIBLE
            mThemeMessage.text = message
        }
    }

    fun setMessage(@StringRes message: Int) {
        mThemeMessage.visibility = VISIBLE
        mThemeMessage.setText(message)
    }
}
