package com.aefyr.sai.installerx.postprocessing

import android.content.Context
import android.os.Build
import android.os.LocaleList
import android.text.TextUtils

import com.aefyr.sai.R
import com.aefyr.sai.installerx.common.Category
import com.aefyr.sai.installerx.common.MutableSplitCategory
import com.aefyr.sai.installerx.common.MutableSplitPart
import com.aefyr.sai.installerx.common.ParserContext
import com.aefyr.sai.installerx.resolver.meta.Notice
import com.aefyr.sai.installerx.splitmeta.config.AbiConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.ConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.LocaleConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.ScreenDestinyConfigSplitMeta
import com.aefyr.sai.utils.TriConsumer
import com.aefyr.sai.utils.Utils

import java.util.ArrayList
import java.util.HashMap

class DeviceInfoAwarePostprocessor(context: Context) : Postprocessor {
    private val mContext: Context = context.getApplicationContext()

    override fun process(parserContext: ParserContext) {
        processAbiCategory(parserContext, parserContext.getCategory(Category.CONFIG_ABI))
        processLocaleCategory(parserContext, parserContext.getCategory(Category.CONFIG_LOCALE))
        processScreenDensityCategory(parserContext, parserContext.getCategory(Category.CONFIG_DENSITY))
        processUnknownCategory(parserContext, parserContext.getCategory(Category.UNKNOWN))
    }

    private fun scopeToModuleAndProcess(parserContext: ParserContext, parts: List<MutableSplitPart>, processor: TriConsumer<ParserContext, String, List<MutableSplitPart>>) {
        val moduleToParts = HashMap<String, MutableList<MutableSplitPart>>()

        for (part in parts) {
            val module = (part.meta() as ConfigSplitMeta).module() ?: NO_MODULE

            val moduleParts = moduleToParts.getOrPut(module) { ArrayList() }
            moduleParts.add(part)
        }

        for ((module, moduleParts) in moduleToParts) {
            processor.accept(parserContext, module, moduleParts)
        }
    }

    private fun processAbiCategory(parserContext: ParserContext, abiCategory: MutableSplitCategory?) {
        if (abiCategory == null)
            return

        abiCategory.setDescription(mContext.getString(R.string.installerx_category_config_abi_desc, TextUtils.join(", ", Build.SUPPORTED_ABIS)))

        scopeToModuleAndProcess(parserContext, abiCategory.getPartsList(), object : TriConsumer<ParserContext, String, List<MutableSplitPart>> {
            override fun accept(a: ParserContext, t: String, u: List<MutableSplitPart>) {
                processAbiParts(a, t, u)
            }
        })
    }

    private fun processAbiParts(parserContext: ParserContext, module: String, parts: List<MutableSplitPart>) {

        val supportedAbisRanking = getSupportedAbisRanking()
        var bestMatchingPart: MutableSplitPart? = null
        var bestMatchingPartIndex = Int.MAX_VALUE

        for (part in parts) {
            val abiConfigSplitMeta = part.meta() as AbiConfigSplitMeta
            val rank = supportedAbisRanking[abiConfigSplitMeta.abi()]
            if (rank == null)
                continue

            if (rank < bestMatchingPartIndex) {
                bestMatchingPart = part
                bestMatchingPartIndex = rank
            }
        }

        if (bestMatchingPart != null) {
            if (module == NO_MODULE)
                bestMatchingPart.setRequired(true)
            else
                bestMatchingPart.setRecommended(true)
        } else {
            if (module == NO_MODULE)
                parserContext.addNotice(Notice(NOTICE_TYPE_NO_MATCHING_LIBS, null, mContext.getString(R.string.installerx_notice_no_code_for_base)))
            else
                parserContext.addNotice(Notice(NOTICE_TYPE_NO_MATCHING_LIBS, module, mContext.getString(R.string.installerx_notice_no_code_for_feature, module)))

        }
    }

    private fun getSupportedAbisRanking(): Map<String, Int> {
        val abisRanking = HashMap<String, Int>()
        for (i in Build.SUPPORTED_ABIS.indices) {
            //For some reason _'s are used instead of -'s in split apk abi config parts naming
            abisRanking[Build.SUPPORTED_ABIS[i].replace("-", "_")] = i
        }

        return abisRanking
    }

    private fun processLocaleCategory(parserContext: ParserContext, localeCategory: MutableSplitCategory?) {
        if (localeCategory == null)
            return

        localeCategory.setDescription(mContext.getString(R.string.installerx_category_config_locale_desc, mContext.getResources().getConfiguration().locale.getDisplayLanguage()))

        scopeToModuleAndProcess(parserContext, localeCategory.getPartsList(), object : TriConsumer<ParserContext, String, List<MutableSplitPart>> {
            override fun accept(a: ParserContext, t: String, u: List<MutableSplitPart>) {
                processLocaleParts(a, t, u)
            }
        })
    }

    private fun processLocaleParts(parserContext: ParserContext, module: String, parts: List<MutableSplitPart>) {
        val langRanking = getPreferredLanguagesRanking()

        var bestMatchingPart: MutableSplitPart? = null
        var bestMatchingPartRank = Int.MAX_VALUE
        for (part in parts) {
            val localeConfigSplitMeta = part.meta() as LocaleConfigSplitMeta

            val partLocale = localeConfigSplitMeta.locale()
            val rank = langRanking[partLocale.getLanguage()]
            if (rank != null && rank < bestMatchingPartRank) {
                bestMatchingPart = part
                bestMatchingPartRank = rank
            }
        }

        if (bestMatchingPart != null) {
            if (module == NO_MODULE)
                bestMatchingPart.setRequired(true)
            else
                bestMatchingPart.setRecommended(true)
        } else {
            if (module == NO_MODULE)
                parserContext.addNotice(Notice(NOTICE_TYPE_NO_MATCHING_LOCALES, null, mContext.getString(R.string.installerx_notice_no_locale_for_base)))
            else
                parserContext.addNotice(Notice(NOTICE_TYPE_NO_MATCHING_LOCALES, null, mContext.getString(R.string.installerx_notice_no_locale_for_feature, module)))
        }
    }

    private fun getPreferredLanguagesRanking(): Map<String, Int> {
        if (!Utils.apiIsAtLeast(Build.VERSION_CODES.N)) {
            val localeRanking = HashMap<String, Int>()
            localeRanking[mContext.getResources().getConfiguration().locale.getLanguage()] = 0
            return localeRanking
        } else {
            val localeRanking = HashMap<String, Int>()
            val localeList: LocaleList = mContext.getResources().getConfiguration().getLocales()
            for (i in 0 until localeList.size()) {
                localeRanking[localeList.get(i).getLanguage()] = i
            }

            return localeRanking
        }
    }

    private fun processScreenDensityCategory(parserContext: ParserContext, dpiCategory: MutableSplitCategory?) {
        if (dpiCategory == null)
            return

        dpiCategory.setDescription(mContext.getString(R.string.installerx_category_config_dpi_desc, mContext.getResources().getDisplayMetrics().densityDpi))

        scopeToModuleAndProcess(parserContext, dpiCategory.getPartsList(), object : TriConsumer<ParserContext, String, List<MutableSplitPart>> {
            override fun accept(a: ParserContext, t: String, u: List<MutableSplitPart>) {
                processScreenDensityParts(a, t, u)
            }
        })
    }

    private fun processScreenDensityParts(parserContext: ParserContext, module: String, parts: List<MutableSplitPart>) {

        val deviceDpi = mContext.getResources().getDisplayMetrics().densityDpi
        var bestPart: MutableSplitPart? = null
        var bestPartDelta = Int.MAX_VALUE

        for (part in parts) {
            val dpiConfigSplitMeta = part.meta() as ScreenDestinyConfigSplitMeta

            val delta = Math.abs(deviceDpi - dpiConfigSplitMeta.density())
            if (delta < bestPartDelta) {
                bestPart = part
                bestPartDelta = delta
            }
        }

        if (bestPart != null) {
            if (module == NO_MODULE)
                bestPart.setRequired(true)
            else
                bestPart.setRecommended(true)
        }
    }

    private fun processUnknownCategory(parserContext: ParserContext, unknownCategory: MutableSplitCategory?) {
        if (unknownCategory == null)
            return

        unknownCategory.setDescription(mContext.getString(R.string.installerx_category_unknown_desc))
    }

    companion object {
        private const val NO_MODULE = "DeviceInfoAwarePostprocessor.NO_MODULE"

        const val NOTICE_TYPE_NO_MATCHING_LIBS = "Notice.DeviceInfoAwarePostprocessor.NoMatchingLibs"
        const val NOTICE_TYPE_NO_MATCHING_LOCALES = "Notice.DeviceInfoAwarePostprocessor.NoMatchingLocales"
    }

}
