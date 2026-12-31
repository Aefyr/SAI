package com.aefyr.sai.installerx.postprocessing

import com.aefyr.sai.installerx.common.ParserContext

interface Postprocessor {

    fun process(parserContext: ParserContext)

}
