package com.aefyr.sai.utils

import android.annotation.SuppressLint

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.preference.PreferenceManager
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.R

class Theme private constructor(c: Context) {

    private val mContext: Context = c.applicationContext
    private val mPrefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext)
    private val mLiveTheme: MutableLiveData<ThemeDescriptor> = MutableLiveData()
    private var mMode: Mode
    private val mThemes: MutableList<ThemeDescriptor> = ArrayList()

    init {

        val defaultMode = if (Utils.apiIsAtLeast(Build.VERSION_CODES.Q)) Mode.AUTO_LIGHT_DARK.name else Mode.CONCRETE.name
        mMode = Mode.valueOf(mPrefs.getString(PreferencesKeys.THEME_MODE, defaultMode) ?: defaultMode)

        mThemes.add(ThemeDescriptor(0, R.style.AppTheme_Light, false, R.string.theme_sai, false))
        mThemes.add(ThemeDescriptor(1, R.style.AppTheme_Dark, true, R.string.theme_ruby, false))
        mThemes.add(ThemeDescriptor(2, R.style.AppTheme_Rena, true, R.string.theme_rena, false))
        mThemes.add(ThemeDescriptor(3, R.style.AppTheme_Rooter, false, R.string.theme_ukrrooter, false))
        mThemes.add(ThemeDescriptor(4, R.style.AppTheme_Omelette, true, R.string.theme_amoled, false))
        mThemes.add(ThemeDescriptor(5, R.style.AppTheme_Pixel, false, R.string.theme_pixel, false))
        mThemes.add(ThemeDescriptor(6, R.style.AppTheme_FDroid, false, R.string.theme_sai_fdroid, false))
        mThemes.add(ThemeDescriptor(7, R.style.AppTheme_Dark2, true, R.string.theme_dark, false))
        mThemes.add(ThemeDescriptor(8, R.style.AppTheme_Gold, true, R.string.theme_gold, true))
        mThemes.add(ThemeDescriptor(9, R.style.AppTheme_RenaLight, false, R.string.theme_rena_light, false))
        mThemes.add(ThemeDescriptor(10, R.style.AppTheme_Mint, true, R.string.theme_mint, false))
        mThemes.add(ThemeDescriptor(11, R.style.AppTheme_FDroidDark, true, R.string.theme_fdroid_dark, false))

        invalidateLiveTheme()

        sInstance = this
    }

    enum class Mode {
        /**
         * Use a single selected theme
         */
        CONCRETE,
        /**
         * Choose between two selected light and dark themes depending on system theme (Android Q+)
         */
        AUTO_LIGHT_DARK
    }

    fun getThemes(): List<ThemeDescriptor> {
        return mThemes
    }

    fun getCurrentTheme(): ThemeDescriptor {
        return when (mMode) {
            Mode.CONCRETE -> getConcreteTheme()
            Mode.AUTO_LIGHT_DARK ->
                if (shouldUseDarkThemeForAutoMode())
                    getDarkTheme()
                else
                    getLightTheme()
        }
    }

    fun getLiveTheme(): LiveData<ThemeDescriptor> {
        return mLiveTheme
    }

    fun getThemeMode(): Mode {
        return mMode
    }

    fun setMode(mode: Mode) {
        if (mode == mMode)
            return

        mPrefs.edit().putString(PreferencesKeys.THEME_MODE, mode.name).apply()
        mMode = mode

        invalidateLiveTheme()
    }

    fun getConcreteTheme(): ThemeDescriptor {
        return getThemeDescriptorById(getThemeId(THEME_TAG_CONCRETE, BuildConfig.DEFAULT_THEME))
    }

    fun setConcreteTheme(theme: ThemeDescriptor) {
        saveThemeId(THEME_TAG_CONCRETE, theme.getId())

        if (getThemeMode() == Mode.CONCRETE)
            invalidateLiveTheme()
    }

    fun getLightTheme(): ThemeDescriptor {
        return getThemeDescriptorById(getThemeId(THEME_TAG_LIGHT, DEFAULT_LIGHT_THEME_ID))
    }

    fun setLightTheme(theme: ThemeDescriptor) {
        saveThemeId(THEME_TAG_LIGHT, theme.getId())

        if (getThemeMode() == Mode.AUTO_LIGHT_DARK && !shouldUseDarkThemeForAutoMode())
            invalidateLiveTheme()
    }

    fun getDarkTheme(): ThemeDescriptor {
        return getThemeDescriptorById(getThemeId(THEME_TAG_DARK, DEFAULT_DARK_THEME_ID))
    }

    fun setDarkTheme(theme: ThemeDescriptor) {
        saveThemeId(THEME_TAG_DARK, theme.getId())

        if (getThemeMode() == Mode.AUTO_LIGHT_DARK && shouldUseDarkThemeForAutoMode())
            invalidateLiveTheme()
    }

    private fun shouldUseDarkThemeForAutoMode(): Boolean {
        return (mContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    private fun getThemeDescriptorById(themeId: Int): ThemeDescriptor {
        if (themeId >= mThemes.size)
            return mThemes[0]

        return mThemes[themeId]
    }

    private fun getThemeId(themeTag: String, defaultThemeId: Int): Int {
        return mPrefs.getInt(PreferencesKeys.CURRENT_THEME + "." + themeTag, defaultThemeId)
    }

    private fun saveThemeId(themeTag: String, themeId: Int) {
        mPrefs.edit().putInt(PreferencesKeys.CURRENT_THEME + "." + themeTag, themeId).apply()
    }

    private fun invalidateLiveTheme() {
        val currentTheme = getCurrentTheme()
        if (currentTheme != mLiveTheme.getValue())
            mLiveTheme.value = currentTheme
    }

    class ThemeDescriptor internal constructor(
        private val mId: Int,
        @StyleRes private val mTheme: Int,
        private val mIsDark: Boolean,
        @StringRes private val mNameStringRes: Int,
        private val mDonationRequired: Boolean
    ) {

        fun getId(): Int {
            return mId
        }

        @StyleRes
        fun getTheme(): Int {
            return mTheme
        }

        fun isDark(): Boolean {
            return mIsDark
        }

        fun getName(c: Context): String {
            return c.getString(mNameStringRes)
        }

        fun isDonationRequired(): Boolean {
            return mDonationRequired
        }

        override fun equals(other: Any?): Boolean {
            return other is ThemeDescriptor && other.getId() == getId()
        }

        override fun hashCode(): Int {
            return mId
        }
    }

    companion object {
        private const val THEME_TAG_CONCRETE = "concrete"
        private const val THEME_TAG_LIGHT = "light"
        private const val THEME_TAG_DARK = "dark"

        private const val DEFAULT_LIGHT_THEME_ID: Int = BuildConfig.DEFAULT_THEME
        private const val DEFAULT_DARK_THEME_ID: Int = BuildConfig.DEFAULT_DARK_THEME

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: Theme? = null

        @JvmStatic
        fun getInstance(c: Context): Theme {
            synchronized(Theme::class.java) {
                var instance = sInstance
                if (instance == null) {
                    instance = Theme(c)
                }
                return instance
            }
        }

        @JvmStatic
        fun apply(c: Context): ThemeDescriptor {
            val theme = getInstance(c)
            val currentTheme = theme.getCurrentTheme()
            c.setTheme(currentTheme.getTheme())

            //In case system dark mode changes
            //TODO handle dark mode change better
            theme.invalidateLiveTheme()

            return currentTheme
        }

        /**
         * Convenience method for [getInstance]. [getLiveTheme]. [LiveData.observe]
         */
        @JvmStatic
        fun observe(c: Context, owner: LifecycleOwner, observer: Observer<ThemeDescriptor>) {
            getInstance(c).getLiveTheme().observe(owner, observer)
        }
    }
}
