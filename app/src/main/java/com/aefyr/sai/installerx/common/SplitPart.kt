package com.aefyr.sai.installerx.common

import com.aefyr.sai.installerx.splitmeta.SplitMeta

interface SplitPart {

    fun meta(): SplitMeta

    fun id(): String

    /**
     * @return the local path of this part in the apk source
     */
    fun localPath(): String

    fun name(): String

    fun size(): Long

    fun description(): String?

    fun isRequired(): Boolean

    fun isRecommended(): Boolean

}
