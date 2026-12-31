package com.aefyr.sai.model.backup

import android.content.Context

import com.aefyr.sai.R

class BackupNameFormatBuilder(parts: Collection<Part>?) {

    private val mParts: MutableList<Part> = ArrayList()

    init {
        if (parts != null) {
            mParts.addAll(parts)
            mParts.sort()
        }
    }

    fun addPart(part: Part) {
        mParts.add(part)
        mParts.sort()
    }

    fun removePart(part: Part) {
        mParts.remove(part)
        mParts.sort()
    }

    fun getParts(): MutableList<Part> {
        return mParts
    }

    fun build(): String {
        val sb = StringBuilder()
        for (i in mParts.indices) {
            if (i > 0)
                sb.append("_")

            val part = mParts[i]

            if (part == Part.CODE)
                sb.append("(").append(part.name).append(")")
            else
                sb.append(mParts[i].name)
        }

        return sb.toString()
    }

    enum class Part {

        NAME, VERSION, CODE, PACKAGE, TIMESTAMP;

        fun getDisplayName(context: Context): String {
            return context.getResources().getStringArray(R.array.name_format_parts)[ordinal]
        }

    }

    companion object {

        @JvmStatic
        fun fromFormatString(formatString: String): BackupNameFormatBuilder {
            val parts = ArrayList<Part>()

            for (part in Part.values()) {
                if (formatString.contains(part.name))
                    parts.add(part)
            }

            return BackupNameFormatBuilder(parts)
        }

    }
}
