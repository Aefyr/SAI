package com.aefyr.sai.viewmodels.factory

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.aefyr.sai.installerx.resolver.urimess.UriHost
import com.aefyr.sai.installerx.resolver.urimess.UriHostFactory

class InstallerXDialogViewModelFactory(context: Context, uriHostFactory: UriHostFactory?) : ViewModelProvider.Factory {

    private var mAppContext: Context = context.applicationContext
    private var mUriHostFactory: UriHostFactory? = uriHostFactory

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        var uriHost: UriHost? = null
        val uriHostFactory = mUriHostFactory
        if (uriHostFactory != null)
            uriHost = uriHostFactory.createUriHost(mAppContext)

        try {
            return modelClass.getConstructor(Context::class.java, UriHost::class.java).newInstance(mAppContext, uriHost)
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }
}
