package com.aefyr.sai.installer.shizuku

import android.annotation.SuppressLint

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.installer.ShellSAIPackageInstaller
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.shell.ShizukuShell

class ShizukuSAIPackageInstaller private constructor(c: Context) : ShellSAIPackageInstaller(c) {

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

    companion object {
        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: ShizukuSAIPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): ShizukuSAIPackageInstaller {
            synchronized(ShizukuSAIPackageInstaller::class.java) {
                return sInstance ?: ShizukuSAIPackageInstaller(c)
            }
        }
    }
}
