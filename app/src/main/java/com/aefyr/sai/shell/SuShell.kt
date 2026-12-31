package com.aefyr.sai.shell

import android.os.Build
import android.util.Log
import androidx.annotation.Nullable
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import java.io.InputStream
import java.io.OutputStream

class SuShell private constructor() : Shell {

    init {
        sInstance = this
    }

    fun requestRoot(): Boolean {
        try {
            return exec(Shell.Command("exit")).isSuccessful()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire root access: ")
            Log.w(TAG, e)
            return false
        }
    }

    override fun isAvailable(): Boolean {
        return requestRoot()
    }

    override fun exec(command: Shell.Command): Shell.Result {
        return execInternal(command, null)
    }

    override fun exec(command: Shell.Command, inputPipe: InputStream): Shell.Result {
        return execInternal(command, inputPipe)
    }

    override fun makeLiteral(arg: String): String {
        return "'" + arg.replace("'", "'\\''") + "'"
    }

    private fun execInternal(command: Shell.Command, @Nullable inputPipe: InputStream?): Shell.Result {
        val stdOutSb = StringBuilder()
        val stdErrSb = StringBuilder()

        try {
            val suCommand = Shell.Command.Builder("su", "-c", command.toString())

            val process: Process = Runtime.getRuntime().exec(suCommand.build().toStringArray())


            val stdOutD = IOUtils.writeStreamToStringBuilder(stdOutSb, process.getInputStream())
            val stdErrD = IOUtils.writeStreamToStringBuilder(stdErrSb, process.getErrorStream())

            if (inputPipe != null) {
                try {
                    process.getOutputStream().use { outputStream: OutputStream ->
                        inputPipe.use { inputStream: InputStream ->
                            IOUtils.copyStream(inputStream, outputStream)
                        }
                    }
                } catch (e: Exception) {
                    stdOutD.interrupt()
                    stdErrD.interrupt()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        process.destroyForcibly()
                    else
                        process.destroy()

                    throw RuntimeException(e)
                }
            }

            process.waitFor()
            stdOutD.join()
            stdErrD.join()

            return Shell.Result(command, process.exitValue(), stdOutSb.toString().trim(), stdErrSb.toString().trim())
        } catch (e: Exception) {
            Log.w(TAG, "Unable execute command: ")
            Log.w(TAG, e)
            return Shell.Result(command, -1, stdOutSb.toString().trim(), stdErrSb.toString() + "\n\n<!> SAI SuShell Java exception: " + Utils.throwableToString(e))
        }
    }

    companion object {
        private const val TAG = "SuShell"

        private var sInstance: SuShell? = null

        @JvmStatic
        fun getInstance(): SuShell {
            synchronized(SuShell::class.java) {
                return sInstance ?: SuShell()
            }
        }
    }
}
