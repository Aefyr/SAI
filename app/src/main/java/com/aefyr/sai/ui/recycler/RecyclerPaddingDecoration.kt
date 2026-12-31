package com.aefyr.sai.ui.recycler

import android.graphics.Rect
import android.view.View
import androidx.annotation.NonNull
import androidx.recyclerview.widget.RecyclerView

class RecyclerPaddingDecoration : RecyclerView.ItemDecoration {

    private val mPadding: Rect = Rect()

    constructor(padding: Rect) {
        mPadding.set(padding)
    }

    constructor(left: Int, top: Int, right: Int, bottom: Int) {
        mPadding.set(left, top, right, bottom)
    }

    override fun getItemOffsets(@NonNull outRect: Rect, @NonNull view: View, @NonNull parent: RecyclerView, @NonNull state: RecyclerView.State) {
        val left = mPadding.left
        val right = mPadding.right
        var top = 0
        var bottom = 0

        val adapterPosition = parent.getChildAdapterPosition(view)
        if (adapterPosition == 0)
            top = mPadding.top

        if (adapterPosition == state.getItemCount() - 1)
            bottom = mPadding.bottom

        outRect.set(left, top, right, bottom)
    }
}
