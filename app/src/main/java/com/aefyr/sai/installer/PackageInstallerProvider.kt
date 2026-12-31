package com.aefyr.sai.installer

import android.content.Context

import com.aefyr.sai.installer.rooted.RootedSAIPackageInstaller
import com.aefyr.sai.installer.rootless.RootlessSAIPackageInstaller
import com.aefyr.sai.installer.shizuku.ShizukuSAIPackageInstaller
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.PreferencesValues

class PackageInstallerProvider {
    companion object {
        @JvmStatic
        fun getInstaller(c: Context): SAIPackageInstaller {

            when (PreferencesHelper.getInstance(c).getInstaller()) {
                PreferencesValues.INSTALLER_ROOTLESS ->
                    return RootlessSAIPackageInstaller.getInstance(c)
                PreferencesValues.INSTALLER_ROOTED ->
                    return RootedSAIPackageInstaller.getInstance(c)
                PreferencesValues.INSTALLER_SHIZUKU ->
                    return ShizukuSAIPackageInstaller.getInstance(c)
            }

            return RootlessSAIPackageInstaller.getInstance(c)
        }
    }
}
