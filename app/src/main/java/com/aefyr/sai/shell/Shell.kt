package com.aefyr.sai.shell

import android.annotation.SuppressLint
import androidx.annotation.NonNull
import java.io.InputStream
import java.util.ArrayList
import java.util.Arrays

interface Shell {

    fun isAvailable(): Boolean

    fun exec(command: Command): Result

    fun exec(command: Command, inputPipe: InputStream): Result

    fun makeLiteral(arg: String): String

    class Command(command: String, vararg args: String) {
        private val mArgs: ArrayList<String> = ArrayList()

        init {
            mArgs.add(command)
            mArgs.addAll(Arrays.asList(*args))
        }

        fun toStringArray(): Array<String> {
            val array = Array(mArgs.size) { i -> mArgs[i] }

            return array
        }

        @NonNull
        override fun toString(): String {
            val sb = StringBuilder()

            for (i in 0 until mArgs.size) {
                val arg = mArgs[i]
                sb.append(arg)
                if (i < mArgs.size - 1)
                    sb.append(" ")
            }

            return sb.toString()
        }

        class Builder(command: String, vararg args: String) {
            private val mCommand: Command = Command(command, *args)

            fun addArg(argument: String): Builder {
                mCommand.mArgs.add(argument)
                return this
            }

            fun build(): Command {
                return mCommand
            }
        }
    }

    class Result internal constructor(
        internal var cmd: Command,
        var exitCode: Int,
        var out: String,
        var err: String
    ) {
        fun isSuccessful(): Boolean {
            return exitCode == 0
        }

        @SuppressLint("DefaultLocale")
        @NonNull
        override fun toString(): String {
            return String.format("Command: %s\nExit code: %d\nOut:\n%s\n=============\nErr:\n%s", cmd, exitCode, out, err)
        }
    }

}
