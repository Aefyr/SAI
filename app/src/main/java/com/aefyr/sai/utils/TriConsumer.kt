package com.aefyr.sai.utils

@FunctionalInterface
fun interface TriConsumer<A, T, U> {
    fun accept(a: A, t: T, u: U)
}
