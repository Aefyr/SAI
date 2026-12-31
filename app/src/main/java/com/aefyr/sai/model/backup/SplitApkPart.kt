package com.aefyr.sai.model.backup


import java.io.File

class SplitApkPart(name: String, path: File) {

    private val mName: String = name
    private val mPath: File = path
    private val mSize: Long = path.length()

    fun getName(): String {
        return mName
    }

    fun getPath(): File {
        return mPath
    }

    fun getSize(): Long {
        return mSize
    }

    override fun equals(other: Any?): Boolean {
        return other is SplitApkPart && other.getPath() == getPath() && other.getName() == getName()
    }

    override fun hashCode(): Int {
        return mPath.hashCode()
    }

    fun toKey(): String {
        return mPath.absolutePath
    }

}
