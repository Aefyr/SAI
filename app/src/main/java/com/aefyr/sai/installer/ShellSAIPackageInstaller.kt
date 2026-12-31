package com.aefyr.sai.installer

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.util.Pair

import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.utils.DbgPreferencesHelper
import com.aefyr.sai.utils.Logs
import com.aefyr.sai.utils.MiuiUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils

import java.util.ArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern

/**
 * Base class for installers that install packages via pm shell command, child classes must provide a Shell{@link com.aefyr.sai.shell.Shell}
 * Please note, that it's unsafe to use multiple ShellPackageInstaller instances at the same time because installation completion is determined by the ACTION_PACKAGE_ADDED broadcast
 */
abstract class ShellSAIPackageInstaller protected constructor(c: Context) : SAIPackageInstaller(c) {
    private val mIsAwaitingBroadcast: AtomicBoolean = AtomicBoolean(false)

    private val mPackageInstalledBroadcastReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        @Suppress("DEPRECATION")
        override fun onReceive(context: Context, intent: Intent) {
            Log.d(TAG, intent.toString())
            if (!mIsAwaitingBroadcast.get())
                return

            val installedPackage: String
            try {
                installedPackage = intent.dataString!!.replace("package:", "")
                val installerPackage = getContext().packageManager.getInstallerPackageName(installedPackage)
                Log.d(TAG, "installerPackage=$installerPackage")
                if (BuildConfig.APPLICATION_ID != installerPackage)
                    return
            } catch (e: Exception) {
                Log.wtf(TAG, e)
                return
            }

            mIsAwaitingBroadcast.set(false)
            dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_SUCCEED, installedPackage)
            installationCompleted()
        }
    }

    init {
        val packageAddedFilter = IntentFilter(Intent.ACTION_PACKAGE_ADDED)
        packageAddedFilter.addDataScheme("package")
        getContext().registerReceiver(mPackageInstalledBroadcastReceiver, packageAddedFilter)
    }

    @SuppressLint("DefaultLocale")
    override fun installApkFiles(apkSource: ApkSource) {
        try {
            apkSource.use { source ->

                if (!getShell().isAvailable()) {
                    dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_FAILED, getContext().getString(R.string.installer_error_shell, getInstallerName(), getShellUnavailableMessage()))
                    installationCompleted()
                    return
                }

                val sessionId = createSession()

                var currentApkFile = 0
                while (source.nextApk()) {
                    if (source.getApkLength() == -1L) {
                        dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_FAILED, getContext().getString(R.string.installer_error_unknown_apk_size))
                        installationCompleted()
                        return
                    }
                    ensureCommandSucceeded(getShell().exec(Shell.Command("pm", "install-write", "-S", source.getApkLength().toString(), sessionId.toString(), String.format("%d.apk", currentApkFile++)), source.openApkInputStream()))
                }

                mIsAwaitingBroadcast.set(true)
                val installationResult = getShell().exec(Shell.Command("pm", "install-commit", sessionId.toString()))
                if (!installationResult.isSuccessful()) {
                    mIsAwaitingBroadcast.set(false)
                    dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_FAILED, getContext().getString(R.string.installer_error_shell, getInstallerName(), getSessionInfo(source) + "\n\n" + installationResult.toString()))
                    installationCompleted()
                }
            }
        } catch (e: Exception) {
            //TODO this catches resources close exception causing a crash, same in rootless installer
            Log.w(TAG, e)
            dispatchCurrentSessionUpdate(InstallationStatus.INSTALLATION_FAILED, getContext().getString(R.string.installer_error_shell, getInstallerName(), getSessionInfo(apkSource) + "\n\n" + Utils.throwableToString(e)))
            installationCompleted()
        }
    }

    private fun ensureCommandSucceeded(result: Shell.Result): String {
        if (!result.isSuccessful())
            throw RuntimeException(result.toString())
        return result.out
    }

    private fun getSessionInfo(apkSource: ApkSource): String {
        var saiVersion: String? = "???"
        try {
            saiVersion = getContext().packageManager.getPackageInfo(getContext().packageName, 0).versionName
        } catch (e: PackageManager.NameNotFoundException) {
            Log.wtf(TAG, "Unable to get SAI version", e)
        }
        return String.format("%s: %s %s | %s | Android %s | Using %s ApkSource implementation | SAI %s", getContext().getString(R.string.installer_device), Build.BRAND, Build.MODEL, if (MiuiUtils.isMiui()) "MIUI" else "Not MIUI", Build.VERSION.RELEASE, apkSource.javaClass.getSimpleName(), saiVersion)
    }

    private fun createSession(): Int {
        val installLocation = PreferencesHelper.getInstance(getContext()).getInstallLocation().toString()
        val commandsToAttempt = ArrayList<Shell.Command>()

        val customInstallCreateCommand = DbgPreferencesHelper.getInstance(getContext()).getCustomInstallCreateCommand()
        if (customInstallCreateCommand != null) {
            val args = ArrayList(customInstallCreateCommand.split(" "))
            val command = args.removeAt(0)
            commandsToAttempt.add(Shell.Command(command, *args.toTypedArray()))
            Logs.d(TAG, "Using custom install-create command: $customInstallCreateCommand")
        } else {
            commandsToAttempt.add(Shell.Command("pm", "install-create", "-r", "--install-location", installLocation, "-i", getShell().makeLiteral(BuildConfig.APPLICATION_ID)))
            commandsToAttempt.add(Shell.Command("pm", "install-create", "-r", "-i", getShell().makeLiteral(BuildConfig.APPLICATION_ID)))
        }


        val attemptedCommands = ArrayList<Pair<Shell.Command, String>>()

        for (commandToAttempt in commandsToAttempt) {
            val result = getShell().exec(commandToAttempt)
            attemptedCommands.add(Pair(commandToAttempt, result.toString()))

            if (!result.isSuccessful()) {
                Log.w(TAG, String.format("Command failed: %s > %s", commandToAttempt, result))
                continue
            }

            val sessionId = extractSessionId(result.out)
            if (sessionId != null)
                return sessionId
            else
                Log.w(TAG, String.format("Command failed: %s > %s", commandToAttempt, result))
        }

        val exceptionMessage = StringBuilder("Unable to create session, attempted commands: ")
        var i = 1
        for (attemptedCommand in attemptedCommands) {
            exceptionMessage.append("\n\n").append(i++).append(") ==========================\n")
                    .append(attemptedCommand.first)
                    .append("\nVVVVVVVVVVVVVVVV\n")
                    .append(attemptedCommand.second)
        }
        exceptionMessage.append("\n")

        throw IllegalStateException(exceptionMessage.toString())
    }

    private fun extractSessionId(commandResult: String): Int? {
        try {
            val sessionIdPattern = Pattern.compile("(\\d+)")
            val sessionIdMatcher = sessionIdPattern.matcher(commandResult)
            sessionIdMatcher.find()
            return sessionIdMatcher.group(1)!!.toInt()
        } catch (e: Exception) {
            Log.w(TAG, commandResult, e)
            return null
        }
    }

    protected abstract fun getShell(): Shell

    protected abstract fun getInstallerName(): String

    protected abstract fun getShellUnavailableMessage(): String

    companion object {
        private const val TAG = "ShellSAIPI"
    }
}
