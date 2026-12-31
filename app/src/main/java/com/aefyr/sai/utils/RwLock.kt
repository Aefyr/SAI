package com.aefyr.sai.utils

import java.util.concurrent.Callable
import java.util.concurrent.locks.ReadWriteLock
import java.util.concurrent.locks.ReentrantReadWriteLock

class RwLock(private var mLock: ReadWriteLock) {

    constructor() : this(ReentrantReadWriteLock(true))

    fun withReadLock(action: Runnable) {
        mLock.readLock().lock()
        try {
            action.run()
        } finally {
            mLock.readLock().unlock()
        }
    }

    fun <T> withReadLockReturn(callable: Callable<T>): T {
        mLock.readLock().lock()
        try {
            return callable.call()
        } catch (e: Exception) {
            throw RuntimeException(e)
        } finally {
            mLock.readLock().unlock()
        }
    }

    fun withWriteLock(action: Runnable) {
        mLock.writeLock().lock()
        try {
            action.run()
        } finally {
            mLock.writeLock().unlock()
        }
    }

    fun <T> withWriteLockReturn(callable: Callable<T>): T {
        mLock.writeLock().lock()
        try {
            return callable.call()
        } catch (e: Exception) {
            throw RuntimeException(e)
        } finally {
            mLock.writeLock().unlock()
        }
    }

}
