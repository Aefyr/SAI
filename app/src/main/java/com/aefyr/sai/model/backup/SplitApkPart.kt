package com.aefyr.sai.model.backup

import androidx.annotation.Nullable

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

    override fun equals(obj: Any?): Boolean {
        return obj is SplitApkPart && obj.getPath().equals(getPath()) && obj.getName().equals(getName())
    }

    override fun hashCode(): Int {
        return mPath.hashCode()
    }

    fun toKey(): String {
        return mPath.getAbsolutePath()
    }

}
