package com.aefyr.sai.installerx.postprocessing

import com.aefyr.sai.installerx.common.MutableSplitCategory
import com.aefyr.sai.installerx.common.MutableSplitPart
import com.aefyr.sai.installerx.common.ParserContext


class SortPostprocessor : Postprocessor {

    override fun process(parserContext: ParserContext) {

        val categories = parserContext.getCategoriesList() as MutableList<MutableSplitCategory>
        categories.sortWith { o1, o2 -> o1.category().ordinal.compareTo(o2.category().ordinal) }

        for (category in categories) {
            val parts = category.getPartsList() as MutableList<MutableSplitPart>
            parts.sortWith { o1, o2 -> o1.name().compareTo(o2.name()) }
        }
    }

}
