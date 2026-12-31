package com.aefyr.sai.installer.rooted

import android.annotation.SuppressLint

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.installer.ShellSAIPackageInstaller
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.SuShell

class RootedSAIPackageInstaller private constructor(c: Context) : ShellSAIPackageInstaller(c) {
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

    companion object {
        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: RootedSAIPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): RootedSAIPackageInstaller {
            synchronized(RootedSAIPackageInstaller::class.java) {
                return sInstance ?: RootedSAIPackageInstaller(c)
            }
        }
    }
}
