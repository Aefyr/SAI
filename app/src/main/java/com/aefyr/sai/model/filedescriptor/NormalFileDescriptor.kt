package com.aefyr.sai.model.filedescriptor

import java.io.File
import java.io.FileInputStream
import java.io.InputStream

class NormalFileDescriptor(private val mFile: File) : FileDescriptor {

    override fun name(): String {
        return mFile.getName()
    }

    override fun length(): Long {
        return mFile.length()
    }

    override fun open(): InputStream {
        return FileInputStream(mFile)
    }
}
