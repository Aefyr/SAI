package com.aefyr.sai.installer2.impl.shell

import android.annotation.SuppressLint

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.SuShell

class RootedSaiPackageInstaller private constructor(c: Context) : ShellSaiPackageInstaller(c) {

    init {
        sInstance = this
    }

    override fun getShell(): Shell {
        return SuShell.getInstance()
    }

    override fun getInstallerName(): String {
        return "Rooted"
    }

    override fun getShellUnavailableMessage(): String {
        return getContext().getString(R.string.installer_error_root_no_root)
    }

    override fun tag(): String {
        return "RootedSaiPi"
    }

    companion object {
        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: RootedSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootedSaiPackageInstaller {
            synchronized(RootedSaiPackageInstaller::class.java) {
                return sInstance ?: RootedSaiPackageInstaller(c)
            }
        }
    }
}
