package com.aefyr.sai.installer2.impl

import android.content.Context
import com.aefyr.sai.installer2.base.SaiPackageInstaller
import com.aefyr.sai.installer2.base.SaiPiSessionObserver
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.impl.rootless.RootlessSaiPackageInstaller
import com.aefyr.sai.installer2.impl.shell.RootedSaiPackageInstaller
import com.aefyr.sai.installer2.impl.shell.ShizukuSaiPackageInstaller
import com.aefyr.sai.utils.PreferencesValues
import java.util.ArrayList
import java.util.Collections
import java.util.HashMap
import java.util.Objects
import java.util.concurrent.ConcurrentHashMap

class FlexSaiPackageInstaller private constructor(c: Context) : SaiPackageInstaller, SaiPiSessionObserver {

    private var mContext: Context

    private var mDefaultInstaller: SaiPackageInstaller? = null
    private var mInstallers: HashMap<Int, SaiPackageInstaller> = HashMap()
    private var mSessionIdToInstaller: ConcurrentHashMap<String, SaiPackageInstaller> = ConcurrentHashMap()

    private var mObservers: MutableSet<SaiPiSessionObserver> = Collections.newSetFromMap(ConcurrentHashMap<SaiPiSessionObserver, Boolean>())

    init {
        mContext = c.getApplicationContext()
        addInstaller(PreferencesValues.INSTALLER_ROOTLESS, RootlessSaiPackageInstaller.getInstance(mContext))
        addInstaller(PreferencesValues.INSTALLER_ROOTED, RootedSaiPackageInstaller.getInstance(mContext))
        addInstaller(PreferencesValues.INSTALLER_SHIZUKU, ShizukuSaiPackageInstaller.getInstance(mContext))
        sInstance = this
    }

    fun addInstaller(id: Int, installer: SaiPackageInstaller) {
        if (mInstallers.containsKey(id))
            throw IllegalStateException("Installer with this id already added")

        if (mDefaultInstaller == null)
            mDefaultInstaller = installer

        mInstallers.put(id, installer)
        installer.registerSessionObserver(this)
    }

    fun createSessionOnInstaller(installerId: Int, params: SaiPiSessionParams): String {
        return createSessionOnInstaller(Objects.requireNonNull(mInstallers.get(installerId))!!, params)
    }

    private fun createSessionOnInstaller(installer: SaiPackageInstaller, params: SaiPiSessionParams): String {
        val sessionId = installer.createSession(params)
        mSessionIdToInstaller.put(sessionId, installer)
        return sessionId
    }

    override fun createSession(params: SaiPiSessionParams): String {
        return createSessionOnInstaller(mDefaultInstaller!!, params)
    }

    override fun enqueueSession(sessionId: String) {
        val installer = mSessionIdToInstaller.remove(sessionId)
        if (installer == null)
            throw IllegalArgumentException("Unknown sessionId")

        installer.enqueueSession(sessionId)
    }

    override fun registerSessionObserver(observer: SaiPiSessionObserver) {
        mObservers.add(observer)
    }

    override fun unregisterSessionObserver(observer: SaiPiSessionObserver) {
        mObservers.remove(observer)
    }

    override fun getSessions(): List<SaiPiSessionState> {
        val sessions = ArrayList<SaiPiSessionState>()

        for (installer in mInstallers.values)
            sessions.addAll(installer.getSessions())

        Collections.sort(sessions)

        return sessions
    }

    override fun onSessionStateChanged(state: SaiPiSessionState) {
        for (observer in mObservers)
            observer.onSessionStateChanged(state)
    }

    companion object {
        private var sInstance: FlexSaiPackageInstaller? = null

        @JvmStatic
        fun getInstance(c: Context): FlexSaiPackageInstaller {
            synchronized(FlexSaiPackageInstaller::class.java) {
                return sInstance ?: FlexSaiPackageInstaller(c)
            }
        }
    }
}
