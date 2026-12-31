package com.aefyr.sai.installerx.common

import java.util.ArrayList

class MutableSplitCategory(category: Category, name: String, description: String?) : SplitCategory {

    private var mCategory: Category = category
    private var mName: String = name
    private var mDescription: String? = description
    private val mParts: MutableList<MutableSplitPart> = ArrayList()

    override fun category(): Category {
        return mCategory
    }

    override fun id(): String {
        return mCategory.id()
    }

    override fun name(): String {
        return mName
    }

    fun setDescription(description: String?) {
        mDescription = description
    }

    override fun description(): String? {
        return mDescription
    }

    fun addPart(part: MutableSplitPart): MutableSplitCategory {
        mParts.add(part)
        return this
    }

    override fun parts(): List<SplitPart> {
        return mParts
    }

    fun getPartsList(): List<MutableSplitPart> {
        return mParts
    }

    fun seal(): SealedSplitCategory {
        val sealedSplitParts = ArrayList<SealedSplitPart>()

        for (mutableSplitPart in getPartsList())
            sealedSplitParts.add(mutableSplitPart.seal())

        return SealedSplitCategory(category(), name(), description(), sealedSplitParts)
    }

}
