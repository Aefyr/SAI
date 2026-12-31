package com.aefyr.sai.installerx.common

interface SplitCategory {

    fun category(): Category

    fun id(): String

    fun name(): String

    fun description(): String?

    fun parts(): List<SplitPart>

}
