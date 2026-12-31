package com.aefyr.sai.installerx.postprocessing

import com.aefyr.sai.installerx.common.MutableSplitCategory
import com.aefyr.sai.installerx.common.MutableSplitPart
import com.aefyr.sai.installerx.common.ParserContext

import java.util.Collections

class SortPostprocessor : Postprocessor {

    override fun process(parserContext: ParserContext) {

        val categories = parserContext.getCategoriesList() as MutableList<MutableSplitCategory>
        Collections.sort(categories) { o1, o2 -> Integer.compare(o1.category().ordinal, o2.category().ordinal) }

        for (category in categories) {
            val parts = category.getPartsList() as MutableList<MutableSplitPart>
            Collections.sort(parts) { o1, o2 -> o1.name().compareTo(o2.name()) }
        }
    }

}
