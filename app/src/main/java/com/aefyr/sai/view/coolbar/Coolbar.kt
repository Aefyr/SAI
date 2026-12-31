package com.aefyr.sai.view.coolbar

import android.content.Context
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
import kotlin.math.min

class Coolbar : ViewGroup {

    internal lateinit var mTitle: TextView
    private var mTitleText: String? = ""
    private var mHeight: Int = 0
    private var mTitleColor: Int = DEFAULT_TITLE_COLOR

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        parseAttrs(attrs)
        init()
    }

    private fun parseAttrs(attrs: AttributeSet?) {
        val a = resources.obtainAttributes(attrs, R.styleable.Coolbar)
        mTitleText = a.getString(R.styleable.Coolbar_title)
        mTitleColor = a.getColor(R.styleable.Coolbar_titleColor, getThemeColor(androidx.appcompat.R.attr.titleTextColor, DEFAULT_TITLE_COLOR))
        a.recycle()
    }

    private fun init() {
        mTitle = TextView(context)
        mTitle.setText(mTitleText)
        mTitle.setBackgroundColor(Color.TRANSPARENT)
        mTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, DEFAULT_TITLE_TEXT_SIZE_SP.toFloat())
        mTitle.setTextColor(mTitleColor)
        mTitle.setGravity(Gravity.CENTER)
        mTitle.setSingleLine()
        mTitle.ellipsize = TextUtils.TruncateAt.MARQUEE
        mTitle.marqueeRepeatLimit = -1
        mTitle.setSelected(true)
        addView(mTitle)

        if (background == null)
            setBackgroundColor(getThemeColor(androidx.appcompat.R.attr.colorPrimary, Color.WHITE))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        outlineProvider = CoolbarOutlineProvider(w, h)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parent = getParent()
        val desiredWidth: Int = if (parent is ViewGroup)
            parent.width
        else
            resources.displayMetrics.widthPixels

        val desiredHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 56f, resources.displayMetrics).toInt()

        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)

        val width: Int = when (widthMode) {
            MeasureSpec.EXACTLY -> {
                widthSize
            }

            MeasureSpec.AT_MOST -> {
                min(desiredWidth, widthSize)
            }

            else -> {
                desiredWidth
            }
        }

        val height: Int = when (heightMode) {
            MeasureSpec.EXACTLY -> {
                heightSize
            }

            MeasureSpec.AT_MOST -> {
                min(desiredHeight, heightSize)
            }

            else -> {
                desiredHeight
            }
        }

        //Children
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE || child === mTitle)
                continue

            val params = child.layoutParams as LayoutParams

            val heightMS: Int = when (params.height) {
                ViewGroup.LayoutParams.MATCH_PARENT -> MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.EXACTLY)
                ViewGroup.LayoutParams.WRAP_CONTENT -> {
                    MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.AT_MOST)
                }

                else -> {
                    MeasureSpec.makeMeasureSpec(params.height.coerceIn(0, mHeight), MeasureSpec.EXACTLY)
                }
            }

            val widthMS: Int = when (params.width) {
                ViewGroup.LayoutParams.MATCH_PARENT -> MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.EXACTLY)
                ViewGroup.LayoutParams.WRAP_CONTENT -> {
                    MeasureSpec.makeMeasureSpec(mHeight * 2, MeasureSpec.AT_MOST)
                }

                else -> {
                    MeasureSpec.makeMeasureSpec(params.width.coerceIn(0, mHeight * 2), MeasureSpec.EXACTLY)
                }
            }

            child.measure(widthMS, heightMS)
        }

        mHeight = height
        setMeasuredDimension(width, height)
    }

    fun setTitle(title: String?) {
        mTitleText = title
        mTitle.setText(title)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {

        var startOffset = 0
        var endOffset = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE || child === mTitle)
                continue

            val params = child.layoutParams as LayoutParams

            val childHeight = child.measuredHeight
            val childWidth = child.measuredWidth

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
                val a = measuredWidth - endOffset
                child.layout(a - childWidth, top, a, bottom)
                endOffset += childWidth
            }

        }


        if (startOffset > endOffset) {
            mTitle.measure(MeasureSpec.makeMeasureSpec((measuredWidth - startOffset * 2), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.EXACTLY))
            mTitle.layout(startOffset, 0, measuredWidth - endOffset - (startOffset - endOffset),
                measuredHeight
            )
        } else {
            mTitle.measure(MeasureSpec.makeMeasureSpec((measuredWidth - endOffset * 2), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.EXACTLY))
            mTitle.layout(startOffset + (endOffset - startOffset), 0, measuredWidth - endOffset,
                measuredHeight
            )
        }

    }

    override fun generateDefaultLayoutParams(): ViewGroup.LayoutParams {
        return LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun generateLayoutParams(p: ViewGroup.LayoutParams): ViewGroup.LayoutParams {
        return LayoutParams(p)
    }

    override fun generateLayoutParams(attrs: AttributeSet?): ViewGroup.LayoutParams {
        return LayoutParams(context, attrs)
    }

    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean {
        return p is LayoutParams
    }

    private fun getThemeColor(@AttrRes attr: Int, defaultColor: Int): Int {
        val theme = context.theme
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

    }

    private class CoolbarOutlineProvider(private val mWidth: Int, private val mHeight: Int) : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRect(0, 0, mWidth, mHeight)
        }
    }

    companion object {
        private const val DEFAULT_TITLE_TEXT_SIZE_SP = 24
        private const val DEFAULT_TITLE_COLOR = -0xDEDEDF
    }
}
