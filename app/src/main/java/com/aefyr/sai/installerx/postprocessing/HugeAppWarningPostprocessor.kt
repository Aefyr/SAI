package com.aefyr.sai.installerx.postprocessing

import android.content.Context

import com.aefyr.sai.R
import com.aefyr.sai.installerx.common.MutableSplitCategory
import com.aefyr.sai.installerx.common.MutableSplitPart
import com.aefyr.sai.installerx.common.ParserContext
import com.aefyr.sai.installerx.resolver.meta.Notice

class HugeAppWarningPostprocessor(context: Context) : Postprocessor {

    private val mContext: Context = context

    override fun process(parserContext: ParserContext) {
        var allApksSize = 0L

        for (category in parserContext.getCategoriesList()) {
            for (splitPart in category.getPartsList()) {
                allApksSize += splitPart.size()
            }
        }

        if (allApksSize > WARNING_THRESHOLD_SIZE_BYTES) {
            parserContext.addNotice(Notice(NOTICE_TYPE_HUGE_APP, null, mContext.getString(R.string.installerx_notice_huge_app)))
        }
    }

    companion object {
        private const val NOTICE_TYPE_HUGE_APP = "Notice.HugeAppWarningPostprocessor.HugeApp"
        private const val WARNING_THRESHOLD_SIZE_BYTES: Long = 150L * 1000 * 1000 //150MB
    }
}
