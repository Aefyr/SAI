package com.aefyr.sai.installer2.impl.shell

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Pair
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R
import com.aefyr.sai.installer2.base.model.AndroidPackageInstallerError
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.base.model.SaiPiSessionStatus
import com.aefyr.sai.installer2.impl.BaseSaiPackageInstaller
import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.shell.Shell
import com.aefyr.sai.utils.DbgPreferencesHelper
import com.aefyr.sai.utils.Logs
import com.aefyr.sai.utils.MiuiUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils
import java.util.ArrayList
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern

abstract class ShellSaiPackageInstaller protected constructor(c: Context) : BaseSaiPackageInstaller(c) {

    private val mAwaitingBroadcast = AtomicBoolean(false)

    private val mExecutor: ExecutorService = Executors.newFixedThreadPool(4)
    private val mWorkerThread = HandlerThread("RootlessSaiPi Worker")
    private val mWorkerHandler: Handler

    private var mCurrentSessionId: String? = null

    //TODO read package from apk stream, this is too potentially inconsistent
    private val mPackageInstalledBroadcastReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        @Suppress("DEPRECATION")
        override fun onReceive(context: Context, intent: Intent) {
            Log.d(tag(), intent.toString())

            if (!mAwaitingBroadcast.get())
                return

            mAwaitingBroadcast.set(false)

            val installedPackage: String
            try {
                installedPackage = intent.dataString!!.replace("package:", "")
                val installerPackage = getContext().packageManager.getInstallerPackageName(installedPackage)
                Log.d(tag(), "installerPackage=$installerPackage")
                if (BuildConfig.APPLICATION_ID != installerPackage)
                    return
            } catch (e: Exception) {
                Log.wtf(tag(), e)
                return
            }

            val sessionId = mCurrentSessionId!!
            setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_SUCCEED).packageName(installedPackage).resolvePackageMeta(getContext()).build())
            unlockInstallation()
        }
    }

    init {
        mWorkerThread.start()
        mWorkerHandler = Handler(mWorkerThread.getLooper())

        val packageAddedFilter = IntentFilter(Intent.ACTION_PACKAGE_ADDED)
        packageAddedFilter.addDataScheme("package")
        getContext().registerReceiver(mPackageInstalledBroadcastReceiver, packageAddedFilter, null, mWorkerHandler)
    }

    override fun enqueueSession(sessionId: String) {
        val params = takeCreatedSession(sessionId)!!
        setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.QUEUED).appTempName(params.apkSource().getAppName()).build())
        mExecutor.submit { install(sessionId, params) }
    }

    private fun install(sessionId: String, params: SaiPiSessionParams) {
        lockInstallation(sessionId)
        val appTempName = params.apkSource().getAppName()
        setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLING).appTempName(appTempName).build())
        var androidSessionId: Int? = null
        try {
            params.apkSource().use { apkSource ->

                if (!getShell().isAvailable()) {
                    setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_FAILED).error(getContext().getString(R.string.installer_error_shell, getInstallerName(), getShellUnavailableMessage()), null).build())
                    unlockInstallation()
                    return
                }

                androidSessionId = createSession()

                var currentApkFile = 0
                while (apkSource.nextApk()) {
                    if (apkSource.getApkLength() == -1L) {
                        setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_FAILED).appTempName(appTempName).error(getContext().getString(R.string.installer_error_unknown_apk_size), null).build())
                        unlockInstallation()
                        return
                    }
                    ensureCommandSucceeded(getShell().exec(Shell.Command("pm", "install-write", "-S", apkSource.getApkLength().toString(), androidSessionId.toString(), String.format(Locale.ROOT, "%d.apk", currentApkFile)), apkSource.openApkInputStream()))
                    currentApkFile++
                }

                mAwaitingBroadcast.set(true)
                val installationResult = getShell().exec(Shell.Command("pm", "install-commit", androidSessionId.toString()))
                if (!installationResult.isSuccessful()) {
                    mAwaitingBroadcast.set(false)

                    val shortError = getContext().getString(R.string.installer_error_shell, getInstallerName(), getSessionInfo(apkSource) + "\n\n" + parseError(installationResult))
                    setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_FAILED)
                        .appTempName(appTempName)
                        .error(shortError, shortError + "\n\n" + installationResult.toString())
                        .build())

                    unlockInstallation()
                }
            }
        } catch (e: Exception) {
            //TODO this catches resources close exception causing a crash, same in rootless installer
            Log.w(tag(), e)

            if (androidSessionId != null) {
                getShell().exec(Shell.Command("pm", "install-abandon", androidSessionId.toString()))
            }

            setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.INSTALLATION_FAILED)
                .appTempName(appTempName)
                .error(getContext().getString(R.string.installer_error_shell, getInstallerName(), getSessionInfo(params.apkSource()) + "\n\n" + e.localizedMessage), getContext().getString(R.string.installer_error_shell, getInstallerName(), getSessionInfo(params.apkSource()) + "\n\n" + Utils.throwableToString(e)))
                .build())

            unlockInstallation()
        }
    }

    private fun lockInstallation(sessionId: String) {
        try {
            mSharedSemaphore.acquire()
        } catch (e: InterruptedException) {
            throw RuntimeException("wtf", e)
        }
        mCurrentSessionId = sessionId
    }

    private fun unlockInstallation() {
        mSharedSemaphore.release()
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
            Log.wtf(tag(), "Unable to get SAI version", e)
        }
        return String.format("%s: %s %s | %s | Android %s | Using %s ApkSource implementation | SAI %s", getContext().getString(R.string.installer_device), Build.BRAND, Build.MODEL, if (MiuiUtils.isMiui()) "MIUI" else "Not MIUI", Build.VERSION.RELEASE, apkSource.javaClass.simpleName, saiVersion)
    }

    private fun createSession(): Int {
        val installLocation = PreferencesHelper.getInstance(getContext()).getInstallLocation().toString()
        val commandsToAttempt = ArrayList<Shell.Command>()

        val customInstallCreateCommand = DbgPreferencesHelper.getInstance(getContext()).getCustomInstallCreateCommand()
        if (customInstallCreateCommand != null) {
            val args = ArrayList(customInstallCreateCommand.split(" "))
            val command = args.removeAt(0)
            commandsToAttempt.add(Shell.Command(command, *args.toTypedArray()))
            Logs.d(tag(), "Using custom install-create command: $customInstallCreateCommand")
        } else {
            commandsToAttempt.add(Shell.Command("pm", "install-create", "-r", "--install-location", installLocation, "-i", getShell().makeLiteral(BuildConfig.APPLICATION_ID)))
            commandsToAttempt.add(Shell.Command("pm", "install-create", "-r", "-i", getShell().makeLiteral(BuildConfig.APPLICATION_ID)))
        }


        val attemptedCommands = ArrayList<Pair<Shell.Command, String>>()

        for (commandToAttempt in commandsToAttempt) {
            val result = getShell().exec(commandToAttempt)
            attemptedCommands.add(Pair(commandToAttempt, result.toString()))

            if (!result.isSuccessful()) {
                Log.w(tag(), String.format("Command failed: %s > %s", commandToAttempt, result))
                continue
            }

            val sessionId = extractSessionId(result.out)
            if (sessionId != null)
                return sessionId
            else
                Log.w(tag(), String.format("Command failed: %s > %s", commandToAttempt, result))
        }

        val exceptionMessage = StringBuilder("Unable to create session, attempted commands: ")
        var i = 1
        for (attemptedCommand in attemptedCommands) {
            exceptionMessage.append("\n\n").append(i).append(") ==========================\n")
                .append(attemptedCommand.first)
                .append("\nVVVVVVVVVVVVVVVV\n")
                .append(attemptedCommand.second)
            i++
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
            Log.w(tag(), commandResult, e)
            return null
        }
    }

    private fun parseError(installCommitResult: Shell.Result): String {
        var matchedError = AndroidPackageInstallerError.UNKNOWN
        for (error in AndroidPackageInstallerError.entries) {
            if (installCommitResult.out.contains(error.getError())) {
                matchedError = error
                break
            }
        }

        return matchedError.getDescription(getContext())
    }

    protected abstract fun getShell(): Shell

    protected abstract fun getInstallerName(): String

    protected abstract fun getShellUnavailableMessage(): String

    companion object {
        private val mSharedSemaphore: Semaphore = Semaphore(1)
    }
}
