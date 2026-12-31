package com.aefyr.sai.utils

interface Locker<T> {

    fun getLockFor(t: T): Any

    fun withLock(t: T, action: Runnable) {
        synchronized(getLockFor(t)) {
            action.run()
        }
    }

    fun clearLock(t: T)
}
