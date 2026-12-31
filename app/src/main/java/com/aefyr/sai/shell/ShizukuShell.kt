package com.aefyr.sai.shell

import android.os.Build
import android.util.Log
import androidx.annotation.Nullable
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import java.io.InputStream
import java.io.OutputStream
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess

class ShizukuShell private constructor() : Shell {

    init {
        sInstance = this
    }

    override fun isAvailable(): Boolean {
        if (!Shizuku.pingBinder())
            return false

        try {
            return exec(Shell.Command("echo", "test")).isSuccessful()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to access shizuku: ")
            Log.w(TAG, e)
            return false
        }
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
            val shCommand = Shell.Command.Builder("sh", "-c", command.toString())

            val process: ShizukuRemoteProcess = Shizuku.newProcess(shCommand.build().toStringArray(), null, null)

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
            return Shell.Result(command, -1, stdOutSb.toString().trim(), stdErrSb.toString() + "\n\n<!> SAI ShizukuShell Java exception: " + Utils.throwableToString(e))
        }
    }

    companion object {
        private const val TAG = "ShizukuShell"

        private var sInstance: ShizukuShell? = null

        @JvmStatic
        fun getInstance(): ShizukuShell {
            synchronized(ShizukuShell::class.java) {
                return sInstance ?: ShizukuShell()
            }
        }
    }
}
