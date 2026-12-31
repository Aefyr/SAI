package com.aefyr.sai.utils

class TextUtils {

    companion object {

        @JvmStatic
        fun requireNonEmpty(s: String?): String {
            if (android.text.TextUtils.isEmpty(s))
                throw RuntimeException("String is empty")

            return s!!
        }

        @JvmStatic
        fun isEmpty(s: String?): Boolean {
            return android.text.TextUtils.isEmpty(s)
        }

        @JvmStatic
        fun getNullIfEmpty(s: String?): String? {
            if (isEmpty(s))
                return null

            return s
        }
    }

}
