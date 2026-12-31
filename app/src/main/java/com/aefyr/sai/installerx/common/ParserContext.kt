package com.aefyr.sai.installerx.common

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.meta.Notice

import java.util.ArrayList
import java.util.EnumMap

class ParserContext {

    private val mIndex: MutableMap<Category, MutableSplitCategory> = EnumMap(Category::class.java)
    private val mCategories: MutableList<MutableSplitCategory> = ArrayList()
    private val mNotices: MutableList<Notice> = ArrayList()
    private var mAppMeta: AppMeta? = null

    fun getCategory(category: Category): MutableSplitCategory? {
        return mIndex[category]
    }

    fun getOrCreateCategory(category: Category, name: String, description: String?): MutableSplitCategory {
        var splitCategory = mIndex[category]
        if (splitCategory == null) {
            splitCategory = MutableSplitCategory(category, name, description)
            mIndex[category] = splitCategory
            mCategories.add(splitCategory)
        }

        return splitCategory
    }

    /**
     * @return a reference to the list of categories in this ParserContext
     */
    fun getCategoriesList(): List<MutableSplitCategory> {
        return mCategories
    }

    fun sealCategories(): List<SplitCategory> {
        val sealedCategories = ArrayList<SplitCategory>()

        for (mutableSplitCategory in mCategories) {
            sealedCategories.add(mutableSplitCategory.seal())
        }

        return sealedCategories
    }

    fun addNotice(notice: Notice) {
        mNotices.add(notice)
    }

    fun getNotices(): List<Notice> {
        return mNotices
    }

    fun setAppMeta(appMeta: AppMeta?) {
        mAppMeta = appMeta
    }

    fun getAppMeta(): AppMeta {
        return mAppMeta!!
    }

}
