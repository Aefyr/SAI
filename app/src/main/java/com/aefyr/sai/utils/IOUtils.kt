package com.aefyr.sai.utils

import android.content.Context
import android.util.Log

import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.CRC32

class IOUtils {
    companion object {
        private const val TAG = "IOUtils"

        @JvmStatic
        @Throws(IOException::class)
        fun copyStream(from: InputStream, to: OutputStream) {
            val buf = ByteArray(1024 * 1024)
            var len = 0
            while (from.read(buf).also { len = it } > 0) {
                to.write(buf, 0, len)
            }
        }

        @JvmStatic
        @Throws(IOException::class)
        fun copyFile(original: File, destination: File) {
            FileInputStream(original).use { inputStream ->
                FileOutputStream(destination).use { outputStream ->
                    copyStream(inputStream, outputStream)
                }
            }
        }

        @JvmStatic
        @Throws(IOException::class)
        fun copyFileFromAssets(context: Context, assetFileName: String, destination: File) {
            context.getAssets().open(assetFileName).use { inputStream ->
                FileOutputStream(destination).use { outputStream ->
                    copyStream(inputStream, outputStream)
                }
            }
        }

        @JvmStatic
        fun deleteRecursively(f: File) {
            if (f.isDirectory()) {
                val files = f.listFiles()
                if (files != null) {
                    for (child in files)
                        deleteRecursively(child)
                }
            }
            f.delete()
        }

        @JvmStatic
        @Throws(IOException::class)
        fun calculateFileCrc32(file: File): Long {
            return calculateCrc32(FileInputStream(file))
        }

        @JvmStatic
        @Throws(IOException::class)
        fun calculateBytesCrc32(bytes: ByteArray): Long {
            return calculateCrc32(ByteArrayInputStream(bytes))
        }

        @JvmStatic
        @Throws(IOException::class)
        fun calculateCrc32(inputStream: InputStream): Long {
            inputStream.use { inStream ->
                val crc32 = CRC32()
                val buffer = ByteArray(1024 * 1024)
                var read = 0

                while (inStream.read(buffer).also { read = it } > 0)
                    crc32.update(buffer, 0, read)

                return crc32.getValue()
            }
        }

        @JvmStatic
        fun writeStreamToStringBuilder(builder: StringBuilder, inputStream: InputStream): Thread {
            val t = Thread {
                try {
                    val buf = CharArray(1024)
                    var len = 0
                    val reader = BufferedReader(InputStreamReader(inputStream))
                    while (reader.read(buf).also { len = it } > 0)
                        builder.append(buf, 0, len)

                    reader.close()
                } catch (e: Exception) {
                    Log.wtf(TAG, e)
                }
            }
            t.start()
            return t
        }

        /**
         * Read contents of input stream to a byte array and close it
         *
         * @param inputStream
         * @return contents of input stream
         * @throws IOException
         */
        @JvmStatic
        @Throws(IOException::class)
        fun readStream(inputStream: InputStream): ByteArray {
            inputStream.use { inStream ->
                return readStreamNoClose(inStream)
            }
        }

        @JvmStatic
        @Throws(IOException::class)
        fun readStream(inputStream: InputStream, charset: Charset): String {
            return String(readStream(inputStream), charset)
        }

        /**
         * Read contents of input stream to a byte array, but don't close the stream
         *
         * @param inputStream
         * @return contents of input stream
         * @throws IOException
         */
        @JvmStatic
        @Throws(IOException::class)
        fun readStreamNoClose(inputStream: InputStream): ByteArray {
            val buffer = ByteArrayOutputStream()
            copyStream(inputStream, buffer)
            return buffer.toByteArray()
        }

        @JvmStatic
        fun closeSilently(closeable: Closeable?) {
            if (closeable == null)
                return

            try {
                closeable.close()
            } catch (e: Exception) {
                Log.w(TAG, String.format("Unable to close %s", closeable.javaClass.getCanonicalName()), e)
            }
        }

        /**
         * Hashes stream content using passed [MessageDigest], closes the stream and returns digest bytes
         *
         * @param inputStream
         * @param messageDigest
         * @return
         * @throws IOException
         */
        @JvmStatic
        @Throws(IOException::class)
        fun hashStream(inputStream: InputStream, messageDigest: MessageDigest): ByteArray {
            DigestInputStream(inputStream, messageDigest).use { digestInputStream ->
                val buffer = ByteArray(1024 * 64)
                while (digestInputStream.read(buffer) > 0) {
                    //Do nothing
                }

                return messageDigest.digest()
            }
        }

        @JvmStatic
        @Throws(IOException::class)
        fun hashString(s: String, messageDigest: MessageDigest): ByteArray {
            return hashStream(ByteArrayInputStream(s.toByteArray(StandardCharsets.UTF_8)), messageDigest)
        }

        @JvmStatic
        @Throws(IOException::class)
        fun readFile(file: File): ByteArray {
            FileInputStream(file).use { inStream ->
                return readStream(inStream)
            }
        }
    }
}
