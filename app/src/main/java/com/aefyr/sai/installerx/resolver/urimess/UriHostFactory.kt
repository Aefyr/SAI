package com.aefyr.sai.installerx.resolver.urimess

import android.content.Context

/**
 * Factory that creates a uri host, implementations must have an empty constructor
 */
interface UriHostFactory {

    fun createUriHost(context: Context): UriHost

}
