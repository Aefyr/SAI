package com.aefyr.sai.shell

import android.os.ParcelFileDescriptor
import android.util.Log
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import java.io.InputStream
import java.io.OutputStream
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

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

    private fun execInternal(command: Shell.Command, inputPipe: InputStream?): Shell.Result {
        val stdOutSb = StringBuilder()
        val stdErrSb = StringBuilder()

        try {
            val shCommand = Shell.Command.Builder("sh", "-c", command.toString())

            // Shizuku 13.1.4+ made Shizuku.newProcess private. Use the public IShizukuService
            // binder API that Shizuku itself delegates to, and wrap IRemoteProcess locally.
            // TODO: migrate to Shizuku.bindUserService before Shizuku removes newProcess in API 14.
            val binder = Shizuku.getBinder() ?: throw IllegalStateException("Shizuku service is not bound")
            val service = IShizukuService.Stub.asInterface(binder)
            val process: Process = ShizukuServiceProcess(service.newProcess(shCommand.build().toStringArray(), null, null))

            val stdOutD = IOUtils.writeStreamToStringBuilder(stdOutSb, process.inputStream)
            val stdErrD = IOUtils.writeStreamToStringBuilder(stdErrSb, process.errorStream)

            if (inputPipe != null) {
                try {
                    process.outputStream.use { outputStream: OutputStream ->
                        inputPipe.use { inputStream: InputStream ->
                            IOUtils.copyStream(inputStream, outputStream)
                        }
                    }
                } catch (e: Exception) {
                    stdOutD.interrupt()
                    stdErrD.interrupt()

                    process.destroyForcibly()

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

    private class ShizukuServiceProcess(private val mRemote: IRemoteProcess) : Process() {

        private var mOutput: OutputStream? = null
        private var mInput: InputStream? = null

        override fun getOutputStream(): OutputStream {
            var output = mOutput
            if (output == null) {
                output = ParcelFileDescriptor.AutoCloseOutputStream(mRemote.outputStream)
                mOutput = output
            }
            return output
        }

        override fun getInputStream(): InputStream {
            var input = mInput
            if (input == null) {
                input = ParcelFileDescriptor.AutoCloseInputStream(mRemote.inputStream)
                mInput = input
            }
            return input
        }

        override fun getErrorStream(): InputStream {
            return ParcelFileDescriptor.AutoCloseInputStream(mRemote.errorStream)
        }

        override fun waitFor(): Int {
            return mRemote.waitFor()
        }

        override fun exitValue(): Int {
            return mRemote.exitValue()
        }

        override fun destroy() {
            mRemote.destroy()
        }
    }
}
