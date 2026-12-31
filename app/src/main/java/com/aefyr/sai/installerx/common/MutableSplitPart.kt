package com.aefyr.sai.installerx.common

import com.aefyr.sai.installerx.splitmeta.SplitMeta

/**
 * @param id id is equal to the entry name in an archive
 */
class MutableSplitPart(
    meta: SplitMeta,
    id: String,
    localPath: String,
    name: String,
    size: Long,
    description: String?,
    required: Boolean,
    recommended: Boolean
) : SplitPart {

    private var mMeta: SplitMeta = meta
    private var mId: String = id
    private var mLocalPath: String = localPath
    private var mName: String? = name
    private var mSize: Long = size
    private var mDescription: String? = description
    private var mRequired: Boolean = required
    private var mRecommended: Boolean = recommended

    fun setMeta(meta: SplitMeta) {
        mMeta = meta
    }

    override fun meta(): SplitMeta {
        return mMeta
    }

    fun setId(id: String) {
        mId = id
    }

    override fun id(): String {
        return mId
    }

    fun setLocalPath(localPath: String) {
        mLocalPath = localPath
    }

    /**
     * @return the local path of this part in the apk source
     */
    override fun localPath(): String {
        return mLocalPath
    }

    fun setName(name: String?) {
        mName = name
    }

    override fun name(): String {
        return mName!!
    }

    override fun size(): Long {
        return mSize
    }

    fun setDescription(description: String?) {
        mDescription = description
    }

    override fun description(): String? {
        return mDescription
    }

    fun setRequired(required: Boolean) {
        mRequired = required
    }

    override fun isRequired(): Boolean {
        return mRequired
    }

    fun setRecommended(recommended: Boolean) {
        mRecommended = recommended
    }

    override fun isRecommended(): Boolean {
        return mRecommended || mRequired
    }

    fun seal(): SealedSplitPart {
        return SealedSplitPart(meta(), id(), localPath(), name(), size(), description(), isRequired(), isRecommended())
    }
}
