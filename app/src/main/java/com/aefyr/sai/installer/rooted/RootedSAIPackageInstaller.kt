package com.aefyr.sai.installer.rooted

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.installer.ShellSAIPackageInstaller
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.SuShell

class RootedSAIPackageInstaller private constructor(c: Context) : ShellSAIPackageInstaller(c) {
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

    companion object {
        private var sInstance: RootedSAIPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootedSAIPackageInstaller {
            synchronized(RootedSAIPackageInstaller::class.java) {
                return sInstance ?: RootedSAIPackageInstaller(c)
            }
        }
    }
}
