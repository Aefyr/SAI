package com.aefyr.sai.model.filedescriptor

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.aefyr.sai.utils.saf.SafUtils
import java.io.InputStream

class ContentUriFileDescriptor(c: Context, contentUri: Uri) : FileDescriptor {

    private val mContentResolver: ContentResolver = c.getContentResolver()
    private val mContentUri: Uri = contentUri
    private val mDocumentFile: DocumentFile? = SafUtils.docFileFromSingleUriOrFileUri(c, contentUri)

    override fun name(): String {
        val name = mDocumentFile!!.getName()
        if (name == null)
            throw BadContentProviderException("DISPLAY_NAME column is null")

        return name
    }

    override fun length(): Long {
        val length = mDocumentFile!!.length()

        if (length == 0L)
            throw BadContentProviderException("SIZE column is 0")

        return length
    }

    override fun open(): InputStream {
        return mContentResolver.openInputStream(mContentUri)!!
    }

    private class BadContentProviderException(message: String) : Exception(message)
}
