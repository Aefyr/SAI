package com.aefyr.sai.model.filedescriptor

import java.io.InputStream

interface FileDescriptor {

    fun name(): String

    fun length(): Long

    fun open(): InputStream

}
