package com.aefyr.sai.installerx.resolver.meta.impl

import android.content.Context
import android.util.Log

import androidx.annotation.StringRes

import com.aefyr.sai.R
import com.aefyr.sai.installerx.common.Category
import com.aefyr.sai.installerx.common.MutableSplitPart
import com.aefyr.sai.installerx.common.ParserContext
import com.aefyr.sai.installerx.common.SplitApkSourceMeta
import com.aefyr.sai.installerx.postprocessing.Postprocessor
import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.installerx.resolver.meta.ApkSourceMetaResolutionError
import com.aefyr.sai.installerx.resolver.meta.ApkSourceMetaResolutionResult
import com.aefyr.sai.installerx.resolver.meta.Notice
import com.aefyr.sai.installerx.resolver.meta.SplitApkSourceMetaResolver
import com.aefyr.sai.installerx.splitmeta.BaseSplitMeta
import com.aefyr.sai.installerx.splitmeta.FeatureSplitMeta
import com.aefyr.sai.installerx.splitmeta.SplitMeta
import com.aefyr.sai.installerx.splitmeta.config.AbiConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.LocaleConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.ScreenDestinyConfigSplitMeta
import com.aefyr.sai.installerx.util.AndroidBinXmlParser
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Stopwatch
import com.aefyr.sai.utils.Utils

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.ArrayList
import java.util.HashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class DefaultSplitApkSourceMetaResolver(context: Context, appMetaExtractor: AppMetaExtractor) : SplitApkSourceMetaResolver {

    private val mContext: Context = context.applicationContext
    private val mAppMetaExtractor: AppMetaExtractor = appMetaExtractor
    private val mPostprocessors: MutableList<Postprocessor> = ArrayList()

    fun addPostprocessor(postprocessor: Postprocessor) {
        mPostprocessors.add(postprocessor)
    }

    @Throws(Exception::class)
    override fun resolveFor(apkSourceFile: ApkSourceFile): ApkSourceMetaResolutionResult {
        val sw = Stopwatch()

        try {
            val result = parseViaParsingManifests(apkSourceFile)
            Log.d(TAG, String.format("Resolved meta for %s via parsing manifests in %d ms.", apkSourceFile.getName(), sw.millisSinceStart()))
            return result
        } catch (e: Exception) {
            //TODO alt parse
            throw e
        }
    }

    private fun parseViaParsingManifests(aApkSourceFile: ApkSourceFile): ApkSourceMetaResolutionResult {
        return aApkSourceFile.use { apkSourceFile ->
            var packageName: String? = null
            var versionName: String? = null
            var versionCode: Long? = null
            var seenApk = false
            var seenBaseApk = false
            var seenObb = false

            val parserContext = ParserContext()

            var baseApkEntry: ApkSourceFile.Entry? = null
            for (entry in apkSourceFile.listEntries()) {
                if (!entry.getName().lowercase().endsWith(".apk")) {

                    if ("xapk" == Utils.getExtension(apkSourceFile.getName())
                            && entry.getName().lowercase().endsWith(".obb")
                            && !seenObb) {

                        seenObb = true

                        parserContext.addNotice(Notice(NOTICE_TYPE_NO_XAPK_OBB_SUPPORT, null, getString(R.string.installerx_notice_xapk)))
                    }

                    continue
                }


                seenApk = true
                var seenManifestElement = false

                val manifestAttrs = HashMap<String, String>()

                val manifestBytes = stealManifestFromApk(apkSourceFile.openEntryInputStream(entry))
                    ?: return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_no_manifest)

                val parser = AndroidBinXmlParser(manifestBytes)
                var eventType = parser.getEventType()
                while (eventType != AndroidBinXmlParser.EVENT_END_DOCUMENT) {

                    if (eventType == AndroidBinXmlParser.EVENT_START_ELEMENT) {
                        if (parser.getName() == "manifest" && parser.getDepth() == 1 && parser.getNamespace()?.isEmpty() == true) {
                            if (seenManifestElement)
                                return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_dup_manifest_entry)

                            seenManifestElement = true

                            for (i in 0 until parser.getAttributeCount()) {
                                if (parser.getAttributeName(i).isEmpty())
                                    continue

                                val namespace = "" + (if (parser.getAttributeNamespace(i).isEmpty()) "" else (parser.getAttributeNamespace(i) + ":"))

                                manifestAttrs[namespace + parser.getAttributeName(i)] = parser.getAttributeStringValue(i)
                            }
                        }
                    }


                    eventType = parser.next()
                }

                if (!seenManifestElement)
                    return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_no_manifest_entry)

                val splitMeta = SplitMeta.from(manifestAttrs)
                if (packageName == null) {
                    packageName = splitMeta.packageName()
                } else {
                    if (packageName != splitMeta.packageName())
                        return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_pkg_mismatch)
                }
                if (versionCode == null) {
                    versionCode = splitMeta.versionCode()
                } else {
                    if (versionCode != splitMeta.versionCode())
                        return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_version_mismatch)
                }

                if (splitMeta is BaseSplitMeta) {
                    if (seenBaseApk)
                        return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_multiple_base_apks)

                    seenBaseApk = true
                    baseApkEntry = entry

                    val baseSplitMeta: BaseSplitMeta = splitMeta
                    versionName = baseSplitMeta.versionName()
                    parserContext.getOrCreateCategory(Category.BASE_APK, getString(R.string.installerx_category_base_apk), null)
                            .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), baseSplitMeta.packageName(), entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                                required = true,
                                recommended = true
                            ))

                    continue
                }

                if (splitMeta is FeatureSplitMeta) {
                    val featureSplitMeta: FeatureSplitMeta = splitMeta

                    parserContext.getOrCreateCategory(Category.FEATURE, getString(R.string.installerx_category_dynamic_features), null)
                            .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), getString(R.string.installerx_dynamic_feature, featureSplitMeta.module()), entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                                required = false,
                                recommended = true
                            ))
                    continue
                }

                if (splitMeta is AbiConfigSplitMeta) {
                    val abiConfigSplitMeta: AbiConfigSplitMeta = splitMeta
                    val name: String = if (abiConfigSplitMeta.isForModule()) {
                        getString(R.string.installerx_split_config_abi_for_module, abiConfigSplitMeta.abi(), abiConfigSplitMeta.module())
                    } else {
                        getString(R.string.installerx_split_config_abi_for_base, abiConfigSplitMeta.abi())
                    }

                    parserContext.getOrCreateCategory(Category.CONFIG_ABI, getString(R.string.installerx_category_config_abi), null)
                            .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), name, entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                                required = false,
                                recommended = false
                            ))
                    continue
                }

                if (splitMeta is LocaleConfigSplitMeta) {
                    val localeConfigSplitMeta: LocaleConfigSplitMeta = splitMeta
                    val name: String = if (localeConfigSplitMeta.isForModule()) {
                        getString(R.string.installerx_split_config_locale_for_module, localeConfigSplitMeta.locale().displayName, localeConfigSplitMeta.module())
                    } else {
                        getString(R.string.installerx_split_config_locale_for_base, localeConfigSplitMeta.locale().displayName)
                    }

                    parserContext.getOrCreateCategory(Category.CONFIG_LOCALE, getString(R.string.installerx_category_config_locale), null)
                            .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), name, entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                                required = false,
                                recommended = false
                            ))
                    continue
                }

                if (splitMeta is ScreenDestinyConfigSplitMeta) {
                    val screenDestinyConfigSplitMeta: ScreenDestinyConfigSplitMeta = splitMeta
                    val name: String = if (screenDestinyConfigSplitMeta.isForModule()) {
                        getString(R.string.installerx_split_config_dpi_for_module, screenDestinyConfigSplitMeta.densityName(), screenDestinyConfigSplitMeta.density(), screenDestinyConfigSplitMeta.module())
                    } else {
                        getString(R.string.installerx_split_config_dpi_for_base, screenDestinyConfigSplitMeta.densityName(), screenDestinyConfigSplitMeta.density())
                    }

                    parserContext.getOrCreateCategory(Category.CONFIG_DENSITY, getString(R.string.installerx_category_config_dpi), null)
                            .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), name, entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                                required = false,
                                recommended = false
                            ))
                    continue
                }

                parserContext.getOrCreateCategory(Category.UNKNOWN, getString(R.string.installerx_category_unknown), null)
                        .addPart(MutableSplitPart(splitMeta, entry.getName(), entry.getLocalPath(), splitMeta.splitName()!!, entry.getSize(), Utils.formatSize(mContext, entry.getSize()),
                            required = false,
                            recommended = true
                        ))

            }

            if (!seenApk)
                return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_no_apks)

            if (!seenBaseApk)
                return@use createErrorResult(R.string.installerx_dsas_meta_resolver_error_no_base_apk)


            var appMeta: AppMeta? = mAppMetaExtractor.extract(apkSourceFile, baseApkEntry!!)
            if (appMeta == null)
                appMeta = AppMeta()

            appMeta.packageName = packageName!!
            appMeta.versionCode = versionCode!!
            if (versionName != null)
                appMeta.versionName = versionName

            parserContext.setAppMeta(appMeta)

            for (postprocessor in mPostprocessors)
                postprocessor.process(parserContext)


            ApkSourceMetaResolutionResult.success(SplitApkSourceMeta(parserContext.getAppMeta(), parserContext.sealCategories(), parserContext.getNotices()))
        }
    }

    private fun createErrorResult(@StringRes message: Int): ApkSourceMetaResolutionResult {
        return ApkSourceMetaResolutionResult.failure(ApkSourceMetaResolutionError(getString(message), true))
    }

    private fun getString(@StringRes id: Int): String {
        return mContext.getString(id)
    }

    private fun getString(@StringRes id: Int, vararg formatArgs: Any?): String {
        return mContext.getString(id, *formatArgs)
    }

    private fun stealManifestFromApk(apkInputSteam: InputStream): ByteBuffer? {
        ZipInputStream(apkInputSteam).use { zipInputStream ->
            while (true) {
                val zipEntry: ZipEntry = zipInputStream.getNextEntry() ?: break
                if (zipEntry.name != MANIFEST_FILE) {
                    zipInputStream.closeEntry()
                    continue
                }


                val buffer = ByteArrayOutputStream()
                IOUtils.copyStream(zipInputStream, buffer)
                return ByteBuffer.wrap(buffer.toByteArray())
            }
        }

        return null
    }

    companion object {
        private const val TAG = "DSASMetaResolver"

        private const val MANIFEST_FILE = "AndroidManifest.xml"

        const val NOTICE_TYPE_NO_XAPK_OBB_SUPPORT = "Notice.DefaultSplitApkSourceMetaResolver.NoXApkObbSupport"
    }

}
