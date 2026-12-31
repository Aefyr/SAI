package com.aefyr.sai.installerx.resolver.meta

class Notice(type: String, context: String?, text: String) {

    private val mType: String = type
    private val mContext: String? = context
    private val mText: String = text

    fun type(): String {
        return mType
    }

    fun context(): String? {
        return mContext
    }

    fun text(): String {
        return mText
    }

}
