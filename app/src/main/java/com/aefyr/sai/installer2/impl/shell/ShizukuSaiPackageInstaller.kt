package com.aefyr.sai.installer2.impl.shell

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.ShizukuShell

class ShizukuSaiPackageInstaller private constructor(c: Context) : ShellSaiPackageInstaller(c) {

    init {
        sInstance = this
    }

    protected override fun getShell(): Shell {
        return ShizukuShell.getInstance()
    }

    protected override fun getInstallerName(): String {
        return "Shizuku"
    }

    protected override fun getShellUnavailableMessage(): String {
        return getContext().getString(R.string.installer_error_shizuku_unavailable)
    }

    protected override fun tag(): String {
        return "ShizukuSaiPi"
    }

    companion object {
        private var sInstance: ShizukuSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): ShizukuSaiPackageInstaller {
            synchronized(ShizukuSaiPackageInstaller::class.java) {
                return sInstance ?: ShizukuSaiPackageInstaller(c)
            }
        }
    }
}
