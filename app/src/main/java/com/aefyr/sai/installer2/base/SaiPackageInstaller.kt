package com.aefyr.sai.installer2.base

import com.aefyr.sai.installer2.base.model.SaiPiSessionParams
import com.aefyr.sai.installer2.base.model.SaiPiSessionState

interface SaiPackageInstaller {

    fun createSession(params: SaiPiSessionParams): String

    fun enqueueSession(sessionId: String)

    fun registerSessionObserver(observer: SaiPiSessionObserver)

    fun unregisterSessionObserver(observer: SaiPiSessionObserver)

    fun getSessions(): List<SaiPiSessionState>

}
