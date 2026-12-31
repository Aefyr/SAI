package com.aefyr.sai.view.coolbar

import android.content.Context
import android.content.res.Resources
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.Outline
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.TextView

import androidx.annotation.AttrRes

import com.aefyr.sai.R

class Coolbar : ViewGroup {

    internal lateinit var mTitle: TextView
    private var mTitleText: String? = ""
    private var mHeight: Int = 0
    private var mWidth: Int = 0
    private var mTitleColor: Int = DEFAULT_TITLE_COLOR

    constructor(context: Context) : super(context) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        parseAttrs(attrs)
        init()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        parseAttrs(attrs)
        init()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int) : super(context, attrs, defStyleAttr, defStyleRes) {
        parseAttrs(attrs)
        init()
    }

    private fun parseAttrs(attrs: AttributeSet?) {
        val a = getResources().obtainAttributes(attrs, R.styleable.Coolbar)
        mTitleText = a.getString(R.styleable.Coolbar_title)
        mTitleColor = a.getColor(R.styleable.Coolbar_titleColor, getThemeColor(androidx.appcompat.R.attr.titleTextColor, DEFAULT_TITLE_COLOR))
        a.recycle()
    }

    private fun init() {
        mTitle = TextView(getContext())
        mTitle.setText(mTitleText)
        mTitle.setBackgroundColor(Color.TRANSPARENT)
        mTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, DEFAULT_TITLE_TEXT_SIZE_SP.toFloat())
        mTitle.setTextColor(mTitleColor)
        mTitle.setGravity(Gravity.CENTER)
        mTitle.setSingleLine()
        mTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE)
        mTitle.setMarqueeRepeatLimit(-1)
        mTitle.setSelected(true)
        addView(mTitle)

        if (getBackground() == null)
            setBackgroundColor(getThemeColor(androidx.appcompat.R.attr.colorPrimary, Color.WHITE))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setOutlineProvider(CoolbarOutlineProvider(w, h))
    }

    override fun getOutlineProvider(): ViewOutlineProvider {
        return super.getOutlineProvider()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parent = getParent()
        val desiredWidth: Int = if (parent is ViewGroup)
            parent.getWidth()
        else
            getResources().getDisplayMetrics().widthPixels

        val desiredHeight = dpToPx(56)

        val widthMode = View.MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = View.MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = View.MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = View.MeasureSpec.getSize(heightMeasureSpec)

        val width: Int
        val height: Int

        if (widthMode == View.MeasureSpec.EXACTLY) {
            width = widthSize
        } else if (widthMode == View.MeasureSpec.AT_MOST) {
            width = Math.min(desiredWidth, widthSize)
        } else {
            width = desiredWidth
        }

        if (heightMode == View.MeasureSpec.EXACTLY) {
            height = heightSize
        } else if (heightMode == View.MeasureSpec.AT_MOST) {
            height = Math.min(desiredHeight, heightSize)
        } else {
            height = desiredHeight
        }

        //Children
        for (i in 0 until getChildCount()) {
            val child = getChildAt(i)
            if (child.getVisibility() == View.GONE || child === mTitle)
                continue

            val params = child.getLayoutParams() as LayoutParams

            val heightMS: Int
            val widthMS: Int

            if (params.height == ViewGroup.LayoutParams.MATCH_PARENT)
                heightMS = View.MeasureSpec.makeMeasureSpec(mHeight, View.MeasureSpec.EXACTLY)
            else if (params.height == ViewGroup.LayoutParams.WRAP_CONTENT) {
                heightMS = View.MeasureSpec.makeMeasureSpec(mHeight, View.MeasureSpec.AT_MOST)
            } else {
                heightMS = View.MeasureSpec.makeMeasureSpec(clamp(params.height, 0, mHeight), View.MeasureSpec.EXACTLY)
            }

            if (params.width == ViewGroup.LayoutParams.MATCH_PARENT)
                widthMS = View.MeasureSpec.makeMeasureSpec(mHeight, View.MeasureSpec.EXACTLY)
            else if (params.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
                widthMS = View.MeasureSpec.makeMeasureSpec(mHeight * 2, View.MeasureSpec.AT_MOST)
            } else {
                widthMS = View.MeasureSpec.makeMeasureSpec(clamp(params.width, 0, mHeight * 2), View.MeasureSpec.EXACTLY)
            }

            child.measure(widthMS, heightMS)
        }

        mHeight = height
        mWidth = width
        setMeasuredDimension(width, height)
    }

    fun setTitle(title: String?) {
        mTitleText = title
        mTitle.setText(title)
    }

    fun setTitleColor(color: Int) {
        mTitle.setTextColor(color)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {

        var startOffset = 0
        var endOffset = 0
        for (i in 0 until getChildCount()) {
            val child = getChildAt(i)
            if (child.getVisibility() == View.GONE || child === mTitle)
                continue

            val params = child.getLayoutParams() as LayoutParams

            val childHeight = child.getMeasuredHeight()
            val childWidth = child.getMeasuredWidth()

            var top = 0
            var bottom = mHeight
            if (childHeight < mHeight) {
                top = (mHeight - childHeight) / 2
                bottom = top + childHeight
            }

            if (params.getGravity() == Gravity.START) {
                child.layout(startOffset, top, startOffset + childWidth, bottom)
                startOffset += childWidth
            } else {
                val a = getMeasuredWidth() - endOffset
                child.layout(a - childWidth, top, a, bottom)
                endOffset += childWidth
            }

        }


        if (startOffset > endOffset) {
            mTitle.measure(View.MeasureSpec.makeMeasureSpec((getMeasuredWidth() - startOffset * 2), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(mHeight, View.MeasureSpec.EXACTLY))
            mTitle.layout(startOffset, 0, getMeasuredWidth() - endOffset - (startOffset - endOffset), getMeasuredHeight())
        } else {
            mTitle.measure(View.MeasureSpec.makeMeasureSpec((getMeasuredWidth() - endOffset * 2), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(mHeight, View.MeasureSpec.EXACTLY))
            mTitle.layout(startOffset + (endOffset - startOffset), 0, getMeasuredWidth() - endOffset, getMeasuredHeight())
        }

    }

    override fun generateDefaultLayoutParams(): ViewGroup.LayoutParams {
        return LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun generateLayoutParams(p: ViewGroup.LayoutParams): ViewGroup.LayoutParams {
        return LayoutParams(p)
    }

    override fun generateLayoutParams(attrs: AttributeSet?): ViewGroup.LayoutParams {
        return LayoutParams(getContext(), attrs)
    }

    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean {
        return p is LayoutParams
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), getResources().getDisplayMetrics()).toInt()
    }

    private fun clamp(a: Int, min: Int, max: Int): Int {
        if (a < min)
            return min
        if (a > max)
            return max
        return a
    }

    private fun getThemeColor(@AttrRes attr: Int, defaultColor: Int): Int {
        val theme = getContext().getTheme()
        val color = TypedValue()
        return if (theme.resolveAttribute(attr, color, true))
            color.data
        else
            defaultColor
    }

    class LayoutParams : ViewGroup.LayoutParams {
        private var mGravity: Int = Gravity.END

        constructor(c: Context, attrs: AttributeSet?) : super(c, attrs) {
            val a = c.obtainStyledAttributes(attrs, R.styleable.Coolbar_Layout)
            mGravity = if (a.getInt(R.styleable.Coolbar_Layout_coolbar_gravity, 0) == 0) Gravity.END else Gravity.START
            a.recycle()
        }

        constructor(width: Int, height: Int) : super(width, height)

        constructor(source: ViewGroup.LayoutParams) : super(source)

        fun getGravity(): Int {
            return mGravity
        }

        fun setGravity(gravity: Int) {
            mGravity = gravity

        }
    }

    private inner class CoolbarOutlineProvider(private val mWidth: Int, private val mHeight: Int) : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRect(0, 0, mWidth, mHeight)
        }
    }

    companion object {
        private const val DEFAULT_TITLE_TEXT_SIZE_SP = 24
        private const val DEFAULT_TITLE_COLOR = -0xDEDEDF
    }
}
