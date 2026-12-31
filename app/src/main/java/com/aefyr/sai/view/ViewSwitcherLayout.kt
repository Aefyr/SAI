package com.aefyr.sai.view

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.annotation.IdRes

class ViewSwitcherLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : FrameLayout(context, attrs, defStyleAttr, defStyleRes) {

    /**
     * Show the view with [viewId] id and hide all others
     */
    fun setShownView(@IdRes viewId: Int) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            child.visibility = if (child.id == viewId) VISIBLE else GONE
        }
    }

}
