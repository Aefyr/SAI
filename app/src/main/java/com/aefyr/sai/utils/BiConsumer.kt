package com.aefyr.sai.utils

@FunctionalInterface
fun interface BiConsumer<T, U> {
    fun accept(t: T, u: U)
}
