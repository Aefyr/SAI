package com.aefyr.sai.installer2.impl.shell

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.SuShell

class RootedSaiPackageInstaller private constructor(c: Context) : ShellSaiPackageInstaller(c) {

    init {
        sInstance = this
    }

    protected override fun getShell(): Shell {
        return SuShell.getInstance()
    }

    protected override fun getInstallerName(): String {
        return "Rooted"
    }

    protected override fun getShellUnavailableMessage(): String {
        return getContext().getString(R.string.installer_error_root_no_root)
    }

    protected override fun tag(): String {
        return "RootedSaiPi"
    }

    companion object {
        private var sInstance: RootedSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootedSaiPackageInstaller {
            synchronized(RootedSaiPackageInstaller::class.java) {
                return sInstance ?: RootedSaiPackageInstaller(c)
            }
        }
    }
}
