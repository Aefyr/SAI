/*
 * Copyright (C) 2006 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.aefyr.sai.utils.saf

import android.text.TextUtils

import java.nio.charset.StandardCharsets

class FileUtils {

    companion object {

        /**
         * Mutate the given filename to make it valid for a FAT filesystem,
         * replacing any invalid characters with "_".
         */
        @JvmStatic
        fun buildValidFatFilename(name: String?): String {
            if (name == null || TextUtils.isEmpty(name) || "." == name || ".." == name) {
                return "(invalid)"
            }
            val res = StringBuilder(name.length)
            for (i in 0 until name.length) {
                val c = name[i]
                if (isValidFatFilenameChar(c)) {
                    res.append(c)
                } else {
                    res.append('_')
                }
            }
            // Even though vfat allows 255 UCS-2 chars, we might eventually write to
            // ext4 through a FUSE layer, so use that limit.
            trimFilename(res, 255)
            return res.toString()
        }

        private fun isValidFatFilenameChar(c: Char): Boolean {
            if (c.code in 0x00..0x1f) {
                return false
            }
            return when (c) {
                '"',
                '*',
                '/',
                ':',
                '<',
                '>',
                '?',
                '\\',
                '|',
                '\u007F' -> false
                else -> true
            }
        }

        private fun trimFilename(res: StringBuilder, maxBytes: Int) {
            var limit = maxBytes
            var raw = res.toString().toByteArray(StandardCharsets.UTF_8)
            if (raw.size > limit) {
                limit -= 3
                while (raw.size > limit) {
                    res.deleteCharAt(res.length / 2)
                    raw = res.toString().toByteArray(StandardCharsets.UTF_8)
                }
                res.insert(res.length / 2, "...")
            }
        }

    }

}
