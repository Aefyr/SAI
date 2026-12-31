package com.aefyr.sai.utils

import android.annotation.TargetApi
import android.os.Build
import java.util.HashMap
import java.util.concurrent.ConcurrentHashMap

abstract class MapBackedLocker<T> : Locker<T> {

    private class HashMapLocker<T> : MapBackedLocker<T>() {

        private val mLocks: HashMap<T, Any> = HashMap()

        override fun getLockFor(t: T): Any {
            synchronized(mLocks) {
                val existing = mLocks[t]
                if (existing != null)
                    return existing

                val lock = Any()
                mLocks[t] = lock
                return lock
            }
        }

        override fun clearLock(t: T) {
            synchronized(mLocks) {
                mLocks.remove(t)
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.N)
    private class ConcurrentHashMapLocker<T> : MapBackedLocker<T>() {

        private val mLocks: ConcurrentHashMap<T, Any> = ConcurrentHashMap()

        override fun getLockFor(t: T): Any {
            return mLocks.computeIfAbsent(t) { Any() }
        }

        override fun clearLock(t: T) {
            mLocks.remove(t)
        }
    }

    companion object {

        @JvmStatic
        fun <T> create(): MapBackedLocker<T> {
            if (Utils.apiIsAtLeast(Build.VERSION_CODES.N))
                return ConcurrentHashMapLocker<T>()

            return HashMapLocker<T>()
        }
    }

}
