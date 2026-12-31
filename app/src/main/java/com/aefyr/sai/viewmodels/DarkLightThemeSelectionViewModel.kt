package com.aefyr.sai.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.utils.Theme

class DarkLightThemeSelectionViewModel(application: Application) : AndroidViewModel(application) {

    private val mThemeManager: Theme = Theme.getInstance(getApplication())

    private val mLightTheme: MutableLiveData<Theme.ThemeDescriptor> = MutableLiveData()
    private val mDarkTheme: MutableLiveData<Theme.ThemeDescriptor> = MutableLiveData()

    init {
        mLightTheme.setValue(mThemeManager.getLightTheme())
        mDarkTheme.setValue(mThemeManager.getDarkTheme())
    }

    fun getLightTheme(): LiveData<Theme.ThemeDescriptor> {
        return mLightTheme
    }

    fun setLightTheme(lightTheme: Theme.ThemeDescriptor) {
        mLightTheme.setValue(lightTheme)
    }

    fun getDarkTheme(): LiveData<Theme.ThemeDescriptor> {
        return mDarkTheme
    }

    fun setDarkTheme(darkTheme: Theme.ThemeDescriptor) {
        mDarkTheme.setValue(darkTheme)
    }
}
