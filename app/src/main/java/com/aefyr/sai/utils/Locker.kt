package com.aefyr.sai.utils

interface Locker<T> {

    fun getLockFor(t: T): Any

    fun clearLock(t: T)
}
