package com.aefyr.sai.installer2.base

import com.aefyr.sai.installer2.base.model.SaiPiSessionState

fun interface SaiPiSessionObserver {

    fun onSessionStateChanged(state: SaiPiSessionState)

}
