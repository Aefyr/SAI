package com.aefyr.sai.utils

class Event<T>(t: T) {
    private var mConsumed: Boolean = false
    private var mData: T = t

    @Suppress("UNCHECKED_CAST")
    fun consume(): T {
        if (mConsumed)
            return null as T

        mConsumed = true
        return mData
    }

    fun isConsumed(): Boolean {
        return mConsumed
    }
}
