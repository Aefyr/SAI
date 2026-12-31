package com.aefyr.sai.installerx.resolver.urimess

import android.net.Uri

interface UriMessResolver {

    /**
     * Parse a list of uris and try to make a list of split apks from them
     *
     * @param uris
     * @param uriHost
     * @return
     */
    fun resolve(uris: Collection<Uri>, uriHost: UriHost): List<UriMessResolutionResult>

}
