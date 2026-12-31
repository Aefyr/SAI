package com.aefyr.sai.utils

import com.aefyr.sai.model.common.PackageMeta

class BackupNameFormat {

    companion object {

        const val ARG_NAME = "NAME"
        const val ARG_VERSION = "VERSION"
        const val ARG_VERSION_CODE = "CODE"
        const val ARG_PACKAGE = "PACKAGE"
        const val ARG_TIMESTAMP = "TIMESTAMP"

        @JvmStatic
        fun format(format: String, packageMeta: PackageMeta): String {
            return format.replace(ARG_NAME, packageMeta.label!!)
                    .replace(ARG_VERSION_CODE, packageMeta.versionCode.toString())
                    .replace(ARG_VERSION, packageMeta.versionName!!)
                    .replace(ARG_PACKAGE, packageMeta.packageName!!)
                    .replace(ARG_TIMESTAMP, (System.currentTimeMillis() / 1000).toString())
        }
    }

}
