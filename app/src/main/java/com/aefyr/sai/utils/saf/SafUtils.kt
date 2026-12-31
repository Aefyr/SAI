package com.aefyr.sai.utils.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract

import androidx.annotation.Nullable
import androidx.documentfile.provider.DocumentFile

import java.io.File

class SafUtils {

    companion object {

        private const val PATH_TREE = "tree"

        @JvmStatic
        fun getRootForPath(docUri: Uri): String {
            val path = DocumentsContract.getTreeDocumentId(docUri)

            val indexOfLastColon = path.lastIndexOf(':')
            if (indexOfLastColon == -1)
                throw IllegalArgumentException("Given uri does not contain a colon: " + docUri)

            return path.substring(0, indexOfLastColon)
        }

        @JvmStatic
        fun getPathWithoutRoot(docUri: Uri): String {
            val path = DocumentsContract.getTreeDocumentId(docUri)

            val indexOfLastColon = path.lastIndexOf(':')
            if (indexOfLastColon == -1)
                throw IllegalArgumentException("Given uri does not contain a colon: " + docUri)

            return path.substring(indexOfLastColon + 1)
        }

        @JvmStatic
        fun buildChildDocumentUri(directoryUri: Uri, childDisplayName: String): Uri {
            if (!isTreeUri(directoryUri))
                throw IllegalArgumentException("directoryUri must be a tree uri")

            val rootPath = getRootForPath(directoryUri)
            val directoryPath = getPathWithoutRoot(directoryUri)

            val childPath = rootPath + ":" + directoryPath + "/" + FileUtils.buildValidFatFilename(childDisplayName)

            return DocumentsContract.buildDocumentUriUsingTree(directoryUri, childPath)
        }

        /**
         * Test if the given URI represents a [DocumentsContract.Document] tree.
         */
        @JvmStatic
        fun isTreeUri(uri: Uri): Boolean {
            val paths = uri.getPathSegments()
            return paths.size >= 2 && PATH_TREE == paths[0]
        }

        @JvmStatic
        @Nullable
        fun docFileFromSingleUriOrFileUri(context: Context, contentUri: Uri): DocumentFile? {
            return if (ContentResolver.SCHEME_FILE == contentUri.getScheme()) {
                val path = contentUri.getPath() ?: return null

                val file = File(path)
                if (file.isDirectory())
                    return null

                DocumentFile.fromFile(file)
            } else {
                DocumentFile.fromSingleUri(context, contentUri)
            }
        }

        @JvmStatic
        @Nullable
        fun docFileFromTreeUriOrFileUri(context: Context, contentUri: Uri): DocumentFile? {
            return if (ContentResolver.SCHEME_FILE == contentUri.getScheme()) {
                val path = contentUri.getPath() ?: return null

                val file = File(path)
                if (!file.isDirectory())
                    return null

                DocumentFile.fromFile(file)
            } else {
                DocumentFile.fromTreeUri(context, contentUri)
            }
        }

        @JvmStatic
        @Nullable
        fun getFileNameFromContentUri(context: Context, contentUri: Uri): String? {
            val documentFile = docFileFromSingleUriOrFileUri(context, contentUri) ?: return null

            return documentFile.getName()
        }

        /**
         * @param context
         * @param contentUri
         * @return file length or 0 if it's unknown
         */
        @JvmStatic
        fun getFileLengthFromContentUri(context: Context, contentUri: Uri): Long {
            val documentFile = docFileFromSingleUriOrFileUri(context, contentUri) ?: return 0

            return documentFile.length()
        }

        @JvmStatic
        fun parcelFdToFile(fd: ParcelFileDescriptor): File {
            return File("/proc/self/fd/" + fd.getFd())
        }

    }

}
