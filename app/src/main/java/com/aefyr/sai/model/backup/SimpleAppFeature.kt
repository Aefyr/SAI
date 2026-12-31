package com.aefyr.sai.model.backup

import com.aefyr.sai.model.common.AppFeature

class SimpleAppFeature(text: String) : AppFeature {

    private val mText: String = text

    override fun toText(): CharSequence {
        return mText
    }
}
