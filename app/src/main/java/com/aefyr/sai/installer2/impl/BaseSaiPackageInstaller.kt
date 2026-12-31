package com.aefyr.sai.installer2.impl

import android.annotation.SuppressLint
import android.content.Context
import com.aefyr.sai.installer2.base.SaiPackageInstaller
import com.aefyr.sai.installer2.base.SaiPiSessionObserver
import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.base.model.SaiPiSessionStatus
import com.aefyr.sai.utils.Logs
import com.aefyr.sai.utils.Utils
import java.util.ArrayList
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentSkipListMap

@SuppressLint("UseSparseArrays")
abstract class BaseSaiPackageInstaller protected constructor(c: Context) : SaiPackageInstaller {

    private var mContext: Context
    private var mLastSessionId: Long = 0

    private var mCreatedSessions: ConcurrentHashMap<String, SaiPiSessionParams> = ConcurrentHashMap()

    private var mSessionStates: ConcurrentSkipListMap<String, SaiPiSessionState> = ConcurrentSkipListMap()

    private var mObservers: MutableSet<SaiPiSessionObserver> = Collections.newSetFromMap(ConcurrentHashMap<SaiPiSessionObserver, Boolean>())

    init {
        mContext = c.getApplicationContext()
    }

    override fun createSession(params: SaiPiSessionParams): String {
        val sessionId = newSessionId()
        mCreatedSessions.put(sessionId, params)
        setSessionState(sessionId, SaiPiSessionState.Builder(sessionId, SaiPiSessionStatus.CREATED).build())
        return sessionId
    }

    override fun registerSessionObserver(observer: SaiPiSessionObserver) {
        mObservers.add(observer)
    }

    override fun unregisterSessionObserver(observer: SaiPiSessionObserver) {
        mObservers.remove(observer)
    }

    override fun getSessions(): List<SaiPiSessionState> {
        return Collections.unmodifiableList(ArrayList(mSessionStates.values))
    }

    protected fun setSessionState(sessionId: String, state: SaiPiSessionState) {
        Logs.d(tag(), String.format("%s->setSessionState(%s, %s)", javaClass.simpleName, sessionId, state))
        mSessionStates.put(sessionId, state)
        Utils.onMainThread {
            for (observer in mObservers)
                observer.onSessionStateChanged(state)
        }
    }

    protected fun takeCreatedSession(sessionId: String): SaiPiSessionParams? {
        return mCreatedSessions.remove(sessionId)
    }

    @SuppressLint("DefaultLocale")
    protected fun newSessionId(): String {
        val sessionId = mLastSessionId
        mLastSessionId++
        return String.format("%d@%s", sessionId, javaClass.name)
    }

    protected fun getContext(): Context {
        return mContext
    }

    protected abstract fun tag(): String
}
