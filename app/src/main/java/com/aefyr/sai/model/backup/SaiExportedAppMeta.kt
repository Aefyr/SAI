package com.aefyr.sai.model.backup

import com.aefyr.sai.model.common.PackageMeta
import com.google.gson.Gson
import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName

import java.nio.charset.StandardCharsets

class SaiExportedAppMeta private constructor() {

    @SerializedName("package")
    @Expose
    private var mPackage: String? = null

    @SerializedName("label")
    @Expose
    private var mLabel: String? = null

    @SerializedName("version_name")
    @Expose
    private var mVersionName: String? = null

    @SerializedName("version_code")
    @Expose
    private var mVersionCode: Long? = null

    @SerializedName("export_timestamp")
    @Expose
    private var mExportTimestamp: Long? = null

    fun packageName(): String? {
        return mPackage
    }

    fun label(): String? {
        return mLabel
    }

    fun versionName(): String? {
        return mVersionName
    }

    fun versionCode(): Long {
        return mVersionCode ?: 0L
    }

    fun exportTime(): Long {
        return mExportTimestamp ?: 0L
    }

    fun serialize(): ByteArray {
        return Gson().toJson(this).toByteArray(StandardCharsets.UTF_8)
    }

    companion object {

        const val META_FILE = "meta.sai_v1.json"
        const val ICON_FILE = "icon.png"

        @JvmStatic
        fun fromPackageMeta(packageMeta: PackageMeta, exportTimestamp: Long): SaiExportedAppMeta {
            val appMeta = SaiExportedAppMeta()
            appMeta.mPackage = packageMeta.packageName
            appMeta.mLabel = packageMeta.label
            appMeta.mVersionName = packageMeta.versionName
            appMeta.mVersionCode = packageMeta.versionCode
            appMeta.mExportTimestamp = exportTimestamp

            return appMeta
        }

        @JvmStatic
        fun deserialize(serializedMeta: ByteArray): SaiExportedAppMeta {
            return Gson().fromJson(String(serializedMeta, StandardCharsets.UTF_8), SaiExportedAppMeta::class.java)
        }

    }

}
