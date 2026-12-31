package com.aefyr.sai.installerx.resolver.meta

import java.io.InputStream

interface ApkSourceFile : AutoCloseable {

    /**
     * List entries in this ApkSourceFile
     *
     * @return
     * @throws Exception
     */
    @Throws(Exception::class)
    fun listEntries(): List<Entry>

    /**
     * Open an input stream for the given entry
     *
     * @return
     * @throws Exception
     */
    @Throws(Exception::class)
    fun openEntryInputStream(entry: Entry): InputStream

    /**
     * Get name of this ApkSourceFile
     *
     * @return
     */
    fun getName(): String

    override fun close() {

    }

    open class Entry(name: String, localPath: String, size: Long) {
        private val mName: String = name
        private val mLocalPath: String = localPath
        private val mSize: Long = size

        fun getName(): String {
            return mName
        }

        /**
         * @return path of this entry in the ApkSourceFile
         */
        fun getLocalPath(): String {
            return mLocalPath
        }

        /**
         * @return size in bytes of this entry or -1 if unknown
         */
        fun getSize(): Long {
            return mSize
        }

    }
}
