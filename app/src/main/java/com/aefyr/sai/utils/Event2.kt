package com.aefyr.sai.utils

//TODO better events, casting to T is no good
class Event2 {

    private var mConsumed: Boolean = false
    private var mType: String? = null
    private var mData: Any? = null

    constructor(type: String?, data: Any?) {
        mType = type
        mData = data
    }

    constructor()

    fun type(): String? {
        return mType
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> consume(): T {
        if (mConsumed)
            return null as T

        mConsumed = true
        return mData as T
    }

    fun isConsumed(): Boolean {
        return mConsumed
    }
}
