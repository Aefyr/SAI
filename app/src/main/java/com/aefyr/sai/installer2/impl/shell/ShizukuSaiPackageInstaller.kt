package com.aefyr.sai.installer2.impl.shell

import android.annotation.SuppressLint

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.ShizukuShell

class ShizukuSaiPackageInstaller private constructor(c: Context) : ShellSaiPackageInstaller(c) {

    init {
        sInstance = this
    }

    override fun getShell(): Shell {
        return ShizukuShell.getInstance()
    }

    override fun getInstallerName(): String {
        return "Shizuku"
    }

    override fun getShellUnavailableMessage(): String {
        return getContext().getString(R.string.installer_error_shizuku_unavailable)
    }

    override fun tag(): String {
        return "ShizukuSaiPi"
    }

    companion object {
        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: ShizukuSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): ShizukuSaiPackageInstaller {
            synchronized(ShizukuSaiPackageInstaller::class.java) {
                return sInstance ?: ShizukuSaiPackageInstaller(c)
            }
        }
    }
}
