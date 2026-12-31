package com.aefyr.sai.utils

class Stopwatch {

    private var mStart: Long = System.currentTimeMillis()

    fun millisSinceStart(): Long {
        return System.currentTimeMillis() - mStart
    }
}
