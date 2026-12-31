package com.aefyr.sai.installerx.common

import java.util.Collections

class SealedSplitCategory(category: Category, name: String, description: String?, parts: List<SealedSplitPart>) : SplitCategory {

    private var mCategory: Category = category
    private var mName: String = name
    private var mDescription: String? = description
    private var mParts: List<SplitPart> = Collections.unmodifiableList(parts)

    override fun category(): Category {
        return mCategory
    }

    override fun id(): String {
        return mCategory.id()
    }

    override fun name(): String {
        return mName
    }

    override fun description(): String? {
        return mDescription
    }

    override fun parts(): List<SplitPart> {
        return mParts
    }

}
