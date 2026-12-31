package com.aefyr.sai.utils

class MathUtils {

    companion object {

        @JvmStatic
        fun clamp(a: Int, min: Int, max: Int): Int {
            if (a < min)
                return min

            if (a > max)
                return max

            return a
        }

        @JvmStatic
        fun closest(x: Int, a: Int, b: Int): Int {
            val distanceToA = Math.abs(x - a)
            val distanceToB = Math.abs(x - b)

            if (distanceToA > distanceToB)
                return b

            return a
        }
    }

}
